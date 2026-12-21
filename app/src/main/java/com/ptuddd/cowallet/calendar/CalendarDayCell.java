package com.ptuddd.cowallet.calendar;

import java.util.Date;

public class CalendarDayCell {
    public final int day;
    public final String dateKey;
    public final Date date;
    public double income;
    public double expense;

    public CalendarDayCell(int day, String dateKey, Date date) {
        this.day = day;
        this.dateKey = dateKey;
        this.date = date;
    }
}
