package com.enterprise.cms.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Spring Security throws AccessDeniedException when a JWT-authenticated user
     * tries to access a role they don't have. We rethrow it so Spring Security's
     * own AccessDeniedHandler (configured in SecurityConfig) handles the redirect —
     * that way the 403 goes to /auth/login?error=access cleanly.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public void rethrowAccessDenied(AccessDeniedException e) throws AccessDeniedException {
        throw e; // let Spring Security handle it
    }

    // NOTE: We intentionally do NOT catch generic Exception here.
    // Catching everything masks real errors and causes confusing redirects.
    // Let Spring's default error handling show proper error pages instead.
}
