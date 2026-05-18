package com.example.momosandbox.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Set<String> ALLOWED_ROLES = Set.of("customer", "staff", "admin");

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> userMetadata = asMap(jwt.getClaim("user_metadata"));
        Map<String, Object> appMetadata = asMap(jwt.getClaim("app_metadata"));

        String email = firstNonBlank(
                jwt.getClaimAsString("email"),
                asString(userMetadata.get("email"), ""),
                "");

        String fullName = firstNonBlank(
                asString(userMetadata.get("full_name"), ""),
                asString(userMetadata.get("name"), ""),
                email,
                "User");

        String role = normalizeRole(firstNonBlank(
                asString(appMetadata.get("role"), ""),
                asString(userMetadata.get("role"), ""),
                "customer"));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", jwt.getSubject());
        payload.put("email", email);
        payload.put("fullName", fullName);
        payload.put("avatarUrl", asString(userMetadata.get("avatar_url"), ""));
        payload.put("role", role);
        payload.put("branchId", firstNonBlank(
                asString(appMetadata.get("branch_id"), ""),
                asString(userMetadata.get("branch_id"), ""),
                null));
        payload.put("branchName", firstNonBlank(
                asString(appMetadata.get("branch_name"), ""),
                asString(userMetadata.get("branch_name"), ""),
                null));

        return ResponseEntity.ok(payload);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("status", "ok");
        payload.put("message", "Logout is managed by Supabase client on frontend.");
        return ResponseEntity.ok(payload);
    }

    private String normalizeRole(String rawRole) {
        String candidate = rawRole == null ? "customer" : rawRole.trim().toLowerCase(Locale.ROOT);
        return ALLOWED_ROLES.contains(candidate) ? candidate : "customer";
    }

    private Map<String, Object> asMap(Object claim) {
        if (claim instanceof Map<?, ?> mapValue) {
            Map<String, Object> result = new LinkedHashMap<>();
            mapValue.forEach((k, v) -> result.put(String.valueOf(k), v));
            return result;
        }
        return Collections.emptyMap();
    }

    private String asString(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String s = String.valueOf(value).trim();
        return s.isEmpty() ? fallback : s;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
