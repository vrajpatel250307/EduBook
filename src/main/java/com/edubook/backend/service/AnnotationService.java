package com.edubook.backend.service;

import com.edubook.backend.dto.request.AnnotationRequest;
import com.edubook.backend.dto.response.AnnotationResponse;
import com.edubook.backend.entity.Annotation;
import com.edubook.backend.exception.EduBookException;
import com.edubook.backend.repository.AnnotationRepository;
import com.edubook.backend.repository.BookRepository;
import com.edubook.backend.repository.UserRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnnotationService {

    private final AnnotationRepository annotationRepository;
    private final BookRepository bookRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper; // Spring auto-configures this bean

    @Transactional(readOnly = true)
    public List<AnnotationResponse> getAnnotations(Long userId, Long bookId, Integer pageNumber) {
        assertBookExists(bookId);
        return annotationRepository
                .findByUserIdAndBookIdAndPageNumber(userId, bookId, pageNumber).stream()
                .map(AnnotationResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public AnnotationResponse saveAnnotation(Long userId, Long bookId, AnnotationRequest request) {
        assertBookExists(bookId);

        String dataJson = serializeData(request);

        Annotation annotation = new Annotation();
        annotation.setUser(userRepository.getReferenceById(userId));
        annotation.setBook(bookRepository.getReferenceById(bookId));
        annotation.setPageNumber(request.getPageNumber());
        annotation.setAnnotationType(request.getAnnotationType());
        annotation.setAnnotationData(dataJson);

        return AnnotationResponse.from(annotationRepository.save(annotation));
    }

    @Transactional
    public void deleteAnnotation(Long annotationId, Long userId) {
        if (!annotationRepository.existsByIdAndUserId(annotationId, userId)) {
            boolean exists = annotationRepository.existsById(annotationId);
            throw exists
                    ? EduBookException.forbidden("You don't have permission to delete this annotation")
                    : EduBookException.notFound("Annotation not found");
        }
        annotationRepository.deleteById(annotationId);
    }

    // -----------------------------------------------------------------------

    private String serializeData(AnnotationRequest request) {
        try {
            return objectMapper.writeValueAsString(request.getAnnotationData());
        } catch (JsonProcessingException e) {
            throw EduBookException.badRequest("Invalid annotationData: " + e.getOriginalMessage());
        }
    }

    private void assertBookExists(Long bookId) {
        if (bookRepository.findByIdAndIsActiveTrue(bookId).isEmpty()) {
            throw EduBookException.notFound("Book not found");
        }
    }
}
