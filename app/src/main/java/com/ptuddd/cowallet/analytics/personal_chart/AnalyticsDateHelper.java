
package com.ptuddd.cowallet.analytics.personal_chart;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class AnalyticsDateHelper {

    private static final TimeZone VIETNAM_TIME_ZONE =
            TimeZone.getTimeZone("Asia/Ho_Chi_Minh");

    private static final String ISO_FORMAT =
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX";

    private AnalyticsDateHelper() {
    }

    /**
     * Trả về khoảng thời gian:
     * week  -> 7 ngày gần nhất, tính cả hôm nay
     * month -> tháng hiện tại
     * year  -> năm hiện tại
     */
    public static String[] getDateRange(String period) {

        Calendar start = Calendar.getInstance(VIETNAM_TIME_ZONE);
        Calendar end = Calendar.getInstance(VIETNAM_TIME_ZONE);

        if (period == null) {
            period = "month";
        }

        switch (period.toLowerCase(Locale.ROOT)) {

            case "week":
                start.add(Calendar.DAY_OF_MONTH, -6);
                break;

            case "year":
                start.set(Calendar.MONTH, Calendar.JANUARY);
                start.set(Calendar.DAY_OF_MONTH, 1);
                break;

            case "month":
            default:
                start.set(Calendar.DAY_OF_MONTH, 1);
                break;
        }

        // Đầu ngày
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);

        // Cuối ngày hiện tại
        end.set(Calendar.HOUR_OF_DAY, 23);
        end.set(Calendar.MINUTE, 59);
        end.set(Calendar.SECOND, 59);
        end.set(Calendar.MILLISECOND, 999);

        return new String[]{
                formatIso(start.getTime()),
                formatIso(end.getTime())
        };
    }

    private static String formatIso(Date date) {

        SimpleDateFormat formatter =
                new SimpleDateFormat(ISO_FORMAT, Locale.US);

        formatter.setTimeZone(VIETNAM_TIME_ZONE);

        return formatter.format(date);
    }

    public static String getPeriodLabel(String period) {

        if (period == null) {
            return "Tháng này";
        }

        switch (period.toLowerCase(Locale.ROOT)) {

            case "week":
                return "7 ngày gần nhất";

            case "year":
                return "Năm nay";

            case "month":
            default:
                return "Tháng này";
        }
    }
}
