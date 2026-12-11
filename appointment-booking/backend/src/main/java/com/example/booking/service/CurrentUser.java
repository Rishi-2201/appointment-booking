package com.example.booking.service;

import com.example.booking.entity.User;
import com.example.booking.exception.ApiException;
import com.example.booking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUser {
    private final UserRepository users;

    /** The identity always comes from the signed token, never from the request body. */
    public User get() {
        String id = SecurityContextHolder.getContext().getAuthentication().getName();
        return users.findById(Long.valueOf(id))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in again"));
    }
}
