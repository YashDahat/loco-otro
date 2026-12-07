package com.webappfoundation.site.common;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.regex.Pattern;

/** Small shared input checks for the site's own endpoints (messages are shown to customers as toasts). */
public final class SiteValidation {

    private static final Pattern MOBILE = Pattern.compile("^[6-9]\\d{9}$");

    private SiteValidation() {
    }

    public static Integer requireUser(Integer userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to continue");
        }
        return userId;
    }

    public static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    public static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    public static String requireText(String value, String field, int max) {
        String t = value == null ? "" : value.trim();
        if (t.isEmpty()) {
            throw bad(field + " is required");
        }
        if (t.length() > max) {
            throw bad(field + " must be at most " + max + " characters");
        }
        return t;
    }

    public static String optionalText(String value, String field, int max) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String t = value.trim();
        if (t.length() > max) {
            throw bad(field + " must be at most " + max + " characters");
        }
        return t;
    }

    /** Accepts 10 digits, +91XXXXXXXXXX, 91XXXXXXXXXX or 0XXXXXXXXXX; returns +91XXXXXXXXXX. */
    public static String normalizeMobile(String raw) {
        if (raw == null || raw.isBlank()) {
            throw bad("Phone is required");
        }
        String digits = raw.replaceAll("[\\s()-]", "");
        if (digits.startsWith("+91")) {
            digits = digits.substring(3);
        } else if (digits.startsWith("91") && digits.length() == 12) {
            digits = digits.substring(2);
        } else if (digits.startsWith("0") && digits.length() == 11) {
            digits = digits.substring(1);
        }
        if (!MOBILE.matcher(digits).matches()) {
            throw bad("Enter a valid 10-digit Indian mobile number");
        }
        return "+91" + digits;
    }
}
