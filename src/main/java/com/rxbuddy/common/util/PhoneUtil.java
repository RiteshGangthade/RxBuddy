package com.rxbuddy.common.util;

import java.util.regex.Pattern;

public final class PhoneUtil {

    private static final Pattern INDIA_PHONE = Pattern.compile("^[6-9]\\d{9}$");

    private PhoneUtil() {}

    public static boolean isValidIndianPhone(String phone) {
        if (phone == null) return false;
        String cleaned = phone.replaceAll("[\\s\\-+]", "");
        if (cleaned.startsWith("91") && cleaned.length() == 12) {
            cleaned = cleaned.substring(2);
        }
        return INDIA_PHONE.matcher(cleaned).matches();
    }

    public static String normalize(String phone) {
        if (phone == null) return null;
        String cleaned = phone.replaceAll("[\\s\\-+]", "");
        if (cleaned.startsWith("91") && cleaned.length() == 12) {
            cleaned = cleaned.substring(2);
        }
        return cleaned;
    }
}
