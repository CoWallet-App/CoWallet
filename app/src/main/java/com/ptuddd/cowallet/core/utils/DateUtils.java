package com.ptuddd.cowallet.core.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Chuyển đổi định dạng ngày giờ giữa chuẩn ISO-8601 (PostgreSQL) và hiển thị tiếng Việt.
 */
public final class DateUtils {

    private static final Locale VI_LOCALE = Locale.forLanguageTag("vi-VN");

    private DateUtils() {
    }

    public static String todayIsoDate() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(new Date());
    }

    public static String nowIsoTimestamp() {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(new Date());
    }

    public static String formatDisplayDate(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", VI_LOCALE);
        return sdf.format(date);
    }
}
