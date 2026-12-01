package com.ptuddd.cowallet.core.utils;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Định dạng tiền tệ VNĐ thống nhất cho toàn app (dùng kiểu long để tránh sai số số thực).
 */
public final class CurrencyUtils {

    private static final DecimalFormat VND_FORMAT;

    static {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("vi-VN"));
        symbols.setGroupingSeparator('.');
        VND_FORMAT = new DecimalFormat("#,###", symbols);
    }

    private CurrencyUtils() {
    }

    public static String formatVnd(long amount) {
        return VND_FORMAT.format(amount) + " đ";
    }

    public static String formatSignedVnd(long amount, boolean isIncome) {
        String prefix = isIncome ? "+" : "-";
        return prefix + VND_FORMAT.format(Math.abs(amount)) + " đ";
    }
}
