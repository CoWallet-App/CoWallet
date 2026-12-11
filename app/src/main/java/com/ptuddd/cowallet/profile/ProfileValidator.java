package com.ptuddd.cowallet.profile;

/**
 * Kiểm tra và chuẩn hóa dữ liệu hồ sơ cá nhân & tài khoản ngân hàng (Module 1).
 */
public final class ProfileValidator {

    private static final String PHONE_VN_REGEX = "^(\\+?84|0)\\d{8,10}$";
    private static final String PHONE_INTL_REGEX = "^\\+?\\d{9,13}$";
    private static final String BANK_ACCOUNT_REGEX = "^[A-Za-z0-9]{6,20}$";

    private ProfileValidator() {
    }

    public static String normalizePhone(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replaceAll("[\\s\\-.]", "");
    }

    public static boolean isValidPhone(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return true;
        }
        String normalized = normalizePhone(raw);
        return normalized.matches(PHONE_VN_REGEX) || normalized.matches(PHONE_INTL_REGEX);
    }

    public static String normalizeBankAccount(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().replaceAll("\\s+", "");
    }

    public static boolean isValidBankAccount(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return true;
        }
        return normalizeBankAccount(raw).matches(BANK_ACCOUNT_REGEX);
    }

    public static String formatBankSummary(String bankName, String bankAccountNo) {
        String account = normalizeBankAccount(bankAccountNo);
        if (account.isEmpty()) {
            return "";
        }
        String bank = bankName != null ? bankName.trim() : "";
        if (bank.isEmpty()) {
            return account;
        }
        return bank + " • " + account;
    }
}
