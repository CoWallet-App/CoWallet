package com.ptuddd.cowallet.transaction.data;

import android.graphics.Color;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class M2FormatUtils {
    private static final Locale VI_LOCALE = new Locale("vi", "VN");

    public static String formatVnd(double amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(VI_LOCALE);
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("#,##0", symbols);
        return df.format(Math.round(amount)) + " đ";
    }

    public static String formatSignedVnd(double amount, String type) {
        String prefix = "INCOME".equals(type) ? "+" : "-";
        return prefix + formatVnd(Math.abs(amount));
    }

    public static String formatCompactVnd(double amount) {
        double abs = Math.abs(amount);
        if (abs >= 1_000_000) {
            double tr = abs / 1_000_000.0;
            return tr == Math.floor(tr)
                    ? String.format(Locale.US, "%.0ftr", tr)
                    : String.format(Locale.US, "%.1ftr", tr);
        }
        if (abs >= 1_000) {
            double k = abs / 1_000.0;
            return k == Math.floor(k)
                    ? String.format(Locale.US, "%.0fk", k)
                    : String.format(Locale.US, "%.1fk", k);
        }
        return String.format(Locale.US, "%.0f", abs);
    }

    public static String toIsoUtc(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
        return sdf.format(date != null ? date : new Date());
    }

    public static Date parseIso(String raw) {
        if (raw == null || raw.isEmpty()) {
            return new Date();
        }
        String normalized = raw.trim().replaceFirst("\\.\\d+", "");
        if (normalized.endsWith("+00:00")) {
            normalized = normalized.substring(0, normalized.length() - 6) + "Z";
        }
        if (!normalized.endsWith("Z")) {
            try {
                SimpleDateFormat sdfOffset = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US);
                Date parsed = sdfOffset.parse(normalized);
                if (parsed != null) {
                    return parsed;
                }
            } catch (Exception ignored) {
            }
        }
        try {
            SimpleDateFormat sdfUtc = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
            sdfUtc.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date parsed = sdfUtc.parse(normalized);
            return parsed != null ? parsed : new Date();
        } catch (Exception e) {
            return new Date();
        }
    }

    public static String toDateKey(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return sdf.format(date != null ? date : new Date());
    }

    public static String formatDisplayDate(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", VI_LOCALE);
        return sdf.format(date != null ? date : new Date());
    }

    public static String formatDisplayTime(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", VI_LOCALE);
        return sdf.format(date != null ? date : new Date());
    }

    public static String formatDisplayDateTime(Date date) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM HH:mm", VI_LOCALE);
        return sdf.format(date != null ? date : new Date());
    }

    public static Date[] getTodayRange() {
        Calendar start = Calendar.getInstance();
        setStartOfDay(start);
        Calendar end = (Calendar) start.clone();
        setEndOfDay(end);
        return new Date[]{start.getTime(), end.getTime()};
    }

    public static Date[] getCurrentWeekRange() {
        Calendar start = Calendar.getInstance();
        int dayOfWeek = start.get(Calendar.DAY_OF_WEEK);
        int diffFromMonday = (dayOfWeek + 5) % 7;
        start.add(Calendar.DAY_OF_YEAR, -diffFromMonday);
        setStartOfDay(start);
        Calendar end = (Calendar) start.clone();
        end.add(Calendar.DAY_OF_YEAR, 6);
        setEndOfDay(end);
        return new Date[]{start.getTime(), end.getTime()};
    }

    public static Date[] getMonthRange(int year, int monthZeroBased) {
        Calendar start = Calendar.getInstance();
        start.clear();
        start.set(year, monthZeroBased, 1);
        setStartOfDay(start);
        Calendar end = (Calendar) start.clone();
        end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH));
        setEndOfDay(end);
        return new Date[]{start.getTime(), end.getTime()};
    }

    public static Date[] getDayRange(Date date) {
        Calendar start = Calendar.getInstance();
        start.setTime(date);
        setStartOfDay(start);
        Calendar end = (Calendar) start.clone();
        setEndOfDay(end);
        return new Date[]{start.getTime(), end.getTime()};
    }

    public static void setStartOfDay(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }

    public static void setEndOfDay(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
    }

    public static int safeParseColor(String hex, int fallback) {
        try {
            return Color.parseColor(hex);
        } catch (Exception e) {
            return fallback;
        }
    }
}
