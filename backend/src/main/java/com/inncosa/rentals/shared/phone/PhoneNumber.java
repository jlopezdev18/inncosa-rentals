package com.inncosa.rentals.shared.phone;

/** Honduran phone numbers (users and clients): stored as 8 digits, shown as 9999-9999. */
public final class PhoneNumber {
    private static final String COUNTRY_CODE = "504";

    /** Matches a stored phone: exactly 8 digits. */
    public static final String DIGITS_PATTERN = "\\d{8}";

    private PhoneNumber() { }

    /** Returns the 8 digits, or null when the value is not a Honduran number. Accepts "+504 9999-9999". */
    public static String normalize(String value) {
        if (value == null) return null;
        String digits = value.replaceAll("\\D", "");
        if (digits.length() == 11 && digits.startsWith(COUNTRY_CODE)) digits = digits.substring(3);
        return digits.length() == 8 ? digits : null;
    }

    /** Shows 8 digits as 9999-9999; anything else (an old record never corrected) is returned unchanged. */
    public static String format(String digits) {
        if (digits == null || !digits.matches(DIGITS_PATTERN)) return digits;
        return digits.substring(0, 4) + "-" + digits.substring(4);
    }
}
