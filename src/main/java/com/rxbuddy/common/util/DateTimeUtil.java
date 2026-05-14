package com.rxbuddy.common.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class DateTimeUtil {

    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    public static final DateTimeFormatter DATETIME_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

    private DateTimeUtil() {}

    public static LocalDateTime nowIST() {
        return LocalDateTime.now(IST);
    }

    public static LocalDate todayIST() {
        return LocalDate.now(IST);
    }

    public static String getCurrentFinancialYear() {
        LocalDate today = todayIST();
        int year = today.getYear();
        int month = today.getMonthValue();
        if (month < 4) {
            return (year - 1) + "-" + String.valueOf(year).substring(2);
        }
        return year + "-" + String.valueOf(year + 1).substring(2);
    }
}
