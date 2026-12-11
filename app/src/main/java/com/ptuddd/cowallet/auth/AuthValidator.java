package com.ptuddd.cowallet.auth;

import java.util.regex.Pattern;

public final class AuthValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MIN_LOGIN_PASSWORD_LENGTH = 6;

    private AuthValidator() {
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= MIN_PASSWORD_LENGTH;
    }

    public static boolean isValidLoginPassword(String password) {
        return password != null && password.length() >= MIN_LOGIN_PASSWORD_LENGTH;
    }

    public static boolean isValidOtpCode(String code) {
        return code != null && code.trim().matches("^\\d{6}$");
    }

    public static boolean passwordsMatch(String password, String confirmPassword) {
        return password != null && password.equals(confirmPassword);
    }

    public static boolean isNonBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public static long parseAmount(String raw) {
        if (raw == null) {
            return -1L;
        }
        String digits = raw.replaceAll("[.,\\s]", "");
        if (digits.isEmpty() || !digits.matches("^\\d+$")) {
            return -1L;
        }
        try {
            return Long.parseLong(digits);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }
}
