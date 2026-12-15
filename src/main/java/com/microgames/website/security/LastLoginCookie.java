package com.microgames.website.security;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;

import com.microgames.website.util.EmailNormalizer;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Cookie con el último correo que inició sesión, para rellenar el formulario de login. */
public final class LastLoginCookie {

    public static final String NAME = "MG_LAST_EMAIL";
    private static final Duration MAX_AGE = Duration.ofDays(90);
    private static final int MAX_EMAIL_LENGTH = 100;

    private LastLoginCookie() {
    }

    public static void write(String email, HttpServletRequest request, HttpServletResponse response) {
        addCookie(URLEncoder.encode(email, StandardCharsets.UTF_8), MAX_AGE, request, response);
    }

    public static void clear(HttpServletRequest request, HttpServletResponse response) {
        addCookie("", Duration.ZERO, request, response);
    }

    /** Decodifica el valor de la cookie; null si no hay o no parece un correo. */
    public static String decode(String cookieValue) {
        if (cookieValue == null || cookieValue.isBlank()) {
            return null;
        }
        try {
            String email = EmailNormalizer.normalize(URLDecoder.decode(cookieValue, StandardCharsets.UTF_8));
            return email.length() <= MAX_EMAIL_LENGTH && email.contains("@") ? email : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static void addCookie(String value, Duration maxAge, HttpServletRequest request,
                                  HttpServletResponse response) {
        String path = request.getContextPath().isEmpty() ? "/" : request.getContextPath();
        ResponseCookie cookie = ResponseCookie.from(NAME, value)
                .path(path)
                .maxAge(maxAge)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
