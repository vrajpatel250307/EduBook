package com.edubook.backend.service;

import com.edubook.backend.dto.request.AiRequest;
import com.edubook.backend.dto.response.AiResponse;
import com.edubook.backend.entity.Book;
import com.edubook.backend.entity.ChatHistory;
import com.edubook.backend.entity.User;
import com.edubook.backend.exception.AiRateLimitException;
import com.edubook.backend.exception.AiUnavailableException;
import com.edubook.backend.exception.EduBookException;
import com.edubook.backend.repository.BookRepository;
import com.edubook.backend.repository.ChatHistoryRepository;
import com.edubook.backend.repository.UserRepository;
import com.edubook.backend.service.ai.GeminiAiService;
import com.edubook.backend.service.ai.GroqAiService;
import com.edubook.backend.service.ai.OpenRouterAiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiProviderService {

    private static final String SYSTEM_PROMPT_TEMPLATE =
            "You are an educational AI assistant for EduBook, helping medical and engineering " +
            "students understand their textbooks. The student is currently reading \"%s\" on " +
            "page %d. Answer questions clearly and concisely using simple language suitable " +
            "for students. Focus on helping them understand the topic they are studying.";

    private final GeminiAiService gemini;
    private final GroqAiService groq;
    private final OpenRouterAiService openRouter;

    private final ChatHistoryRepository chatHistoryRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;

    @Value("${ai.user.daily.limit:30}")
    private int dailyLimit;

    @Transactional
    public AiResponse ask(User caller, AiRequest request) {
        enforceUserDailyLimit(caller.getId());

        Book book = null;
        String bookTitle = "your textbook";
        int pageContext = request.getPageContext() != null ? request.getPageContext() : 1;

        if (request.getBookId() != null) {
            book = bookRepository.findByIdAndIsActiveTrue(request.getBookId())
                    .orElseThrow(() -> EduBookException.notFound("Book not found"));
            bookTitle = book.getTitle();
        }

        String systemPrompt = String.format(SYSTEM_PROMPT_TEMPLATE, bookTitle, pageContext);
        String answer = callWithFallback(request.getQuestion(), systemPrompt,
                request.getConversationHistory());

        // provider name is embedded in AiUnavailableException path; extract from answer tag
        String provider = resolveProvider(answer);
        String cleanAnswer = stripProviderTag(answer);

        persistTurn(caller, book, request, cleanAnswer, provider);

        return AiResponse.builder()
                .answer(cleanAnswer)
                .bookId(request.getBookId())
                .pageContext(pageContext)
                .provider(provider)
                .build();
    }

    public String activeProvider() {
        return "gemini → groq → openrouter (auto-fallback)";
    }

    // -----------------------------------------------------------------------
    // Fallback chain
    // -----------------------------------------------------------------------

    private String callWithFallback(String question, String systemPrompt,
                                    List<AiRequest.MessageDto> history) {
        // Gemini → Groq → OpenRouter
        try {
            return tag(gemini.ask(question, systemPrompt, history), "gemini");
        } catch (AiRateLimitException | AiUnavailableException e) {
            log.warn("Gemini unavailable ({}), trying Groq", e.getMessage());
        }

        try {
            return tag(groq.ask(question, systemPrompt, history), "groq");
        } catch (AiRateLimitException | AiUnavailableException e) {
            log.warn("Groq unavailable ({}), trying OpenRouter", e.getMessage());
        }

        try {
            return tag(openRouter.ask(question, systemPrompt, history), "openrouter");
        } catch (AiRateLimitException | AiUnavailableException e) {
            log.error("All AI providers exhausted");
            throw new AiUnavailableException("All providers unavailable");
        }
    }

    // -----------------------------------------------------------------------
    // Per-user daily rate limit
    // -----------------------------------------------------------------------

    private void enforceUserDailyLimit(Long userId) {
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        long count = chatHistoryRepository.countQuestionsToday(userId, dayStart);
        if (count >= dailyLimit) {
            throw EduBookException.conflict(
                    "Daily AI limit reached (" + dailyLimit + " questions). Resets at midnight.");
        }
    }

    // -----------------------------------------------------------------------
    // Persistence
    // -----------------------------------------------------------------------

    private void persistTurn(User caller, Book book, AiRequest request,
                              String answer, String provider) {
        User userRef = userRepository.getReferenceById(caller.getId());

        // User turn
        ChatHistory userTurn = new ChatHistory();
        userTurn.setUser(userRef);
        userTurn.setBook(book);
        userTurn.setRole("user");
        userTurn.setContent(request.getQuestion()); // not logged to console (privacy)
        userTurn.setPageContext(request.getPageContext());
        chatHistoryRepository.save(userTurn);

        // Assistant turn
        ChatHistory assistantTurn = new ChatHistory();
        assistantTurn.setUser(userRef);
        assistantTurn.setBook(book);
        assistantTurn.setRole("assistant");
        assistantTurn.setContent(answer);
        assistantTurn.setPageContext(request.getPageContext());
        assistantTurn.setProvider(provider);
        chatHistoryRepository.save(assistantTurn);
    }

    // -----------------------------------------------------------------------
    // Helpers — internal provider tagging (invisible to external API)
    // -----------------------------------------------------------------------

    /** Embeds provider name as a stripped prefix so we can extract it after the call. */
    private static String tag(String text, String provider) {
        return "[[" + provider + "]]" + text;
    }

    private static String resolveProvider(String tagged) {
        if (tagged.startsWith("[[")) {
            int end = tagged.indexOf("]]");
            if (end > 0) return tagged.substring(2, end);
        }
        return "unknown";
    }

    private static String stripProviderTag(String tagged) {
        if (tagged.startsWith("[[")) {
            int end = tagged.indexOf("]]");
            if (end > 0) return tagged.substring(end + 2);
        }
        return tagged;
    }
}
