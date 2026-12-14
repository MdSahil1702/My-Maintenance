package Maintainance.Util;

import java.util.Locale;

/** All input rules in one place, so they are easy to find and change. */
public class Validator {

    private static final String[] MONTHS = {
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    };

    public static boolean isPincode(String s) {
        return s.matches("[1-9]\\d{5}");
    }

    public static boolean isPhone(String s) {
        return s.matches("[6-9]\\d{9}");
    }

    public static boolean isPlace(String s) {
        return s.matches("[A-Za-z][A-Za-z .'-]{1,49}");
    }

    public static boolean isApartmentName(String s) {
        return s.matches("[A-Za-z0-9][A-Za-z0-9 .,&'()-]{1,99}");
    }

    public static boolean isPersonName(String s) {
        return s.matches("[A-Za-z][A-Za-z .'-]{0,49}");
    }

    /** Usernames are stored in lowercase: 4-20 characters of a-z, 0-9, underscore, dot. */
    public static boolean isUsername(String s) {
        return s.toLowerCase(Locale.ROOT).matches("[a-z0-9_.]{4,20}");
    }

    public static boolean isUniqueKey(String s) {
        return s.matches("[A-Za-z0-9]{3,20}") && !s.equalsIgnoreCase("exit");
    }

    public static boolean isAccountNumber(String s) {
        return s.matches("\\d{9,18}");
    }

    public static boolean isAccountName(String s) {
        return s.matches("[A-Za-z][A-Za-z0-9 .,&'()-]{1,99}");
    }

    public static boolean isUpiId(String s) {
        return s.matches("[A-Za-z0-9.\\-_]{2,60}@[A-Za-z]{2,30}");
    }

    /** @return null if the password is fine, otherwise a message saying what is wrong. */
    public static String passwordProblem(String p) {
        if (p.length() < 6 || p.length() > 50) return "Password must be 6 to 50 characters long.";
        if (!p.matches(".*[A-Za-z].*") || !p.matches(".*\\d.*"))
            return "Password must contain at least one letter and one digit.";
        return null;
    }

    /** Accepts 1-12, "apr", "April" ... and returns the proper name ("April"), or null if invalid. */
    public static String canonicalMonth(String s) {
        String t = s.trim().toLowerCase(Locale.ROOT);
        if (t.matches("\\d{1,2}")) {
            int m = Integer.parseInt(t);
            return (m >= 1 && m <= 12) ? MONTHS[m - 1] : null;
        }
        if (t.length() < 3) return null;
        for (String m : MONTHS) {
            if (m.toLowerCase(Locale.ROOT).startsWith(t)) return m;
        }
        return null;
    }

    /** 1 for January ... 12 for December, 0 if unknown. Used for sorting. */
    public static int monthNumber(String name) {
        for (int i = 0; i < 12; i++) {
            if (MONTHS[i].equalsIgnoreCase(name)) return i + 1;
        }
        return 0;
    }

    /**
     * Wing: "", "-", "0", "none", "no" mean "no wing" and give "-".
     * Otherwise returns the wing in UPPER CASE, or null if it is invalid.
     */
    public static String normalizeWing(String s) {
        String t = s.trim();
        if (t.isEmpty() || t.equals("-") || t.equals("0")
                || t.equalsIgnoreCase("none") || t.equalsIgnoreCase("no")) return "-";
        return t.matches("[A-Za-z0-9]{1,10}") ? t.toUpperCase(Locale.ROOT) : null;
    }
}
