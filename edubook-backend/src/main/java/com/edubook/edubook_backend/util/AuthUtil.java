package com.edubook.edubook_backend.util;

import com.edubook.edubook_backend.model.User;
import com.edubook.edubook_backend.exception.EduBookException;
import com.edubook.edubook_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AuthUtil {

    private final UserRepository userRepository;

    public User resolveUser(UserDetails userDetails) {
        if (userDetails == null) throw EduBookException.unauthorized("Authentication required");
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> EduBookException.unauthorized("User account not found"));
    }
}
