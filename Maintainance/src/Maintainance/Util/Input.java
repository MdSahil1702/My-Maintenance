package Maintainance.Util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.function.Predicate;

/**
 * The ONLY place that reads from the keyboard (one shared reader - no more Scanner problems).
 * Wrong input never crashes the program: the user is simply asked again.
 */
public class Input {

    /** Thrown when the user types 'exit' to cancel the current form. */
    public static class CancelledException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public CancelledException() {
            super("cancelled", null, false, false);
        }
    }

    /** Thrown when the keyboard input is closed (Ctrl+D / end of piped input). */
    public static class InputEndedException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public InputEndedException() {
            super("input ended", null, false, false);
        }
    }

    private static final BufferedReader IN = new BufferedReader(new InputStreamReader(System.in));
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");

    private static String raw(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        try {
            String s = IN.readLine();
            if (s == null) throw new InputEndedException();
            return s.trim();
        } catch (IOException e) {
            throw new InputEndedException();
        }
    }

    /** Free text. Typing 'exit' cancels the current form. */
    public static String line(String prompt) {
        String s = raw(prompt);
        if (s.equalsIgnoreCase("exit")) throw new CancelledException();
        return s;
    }

    /** Asks again and again until the answer passes the check. */
    public static String ask(String prompt, Predicate<String> valid, String errorMessage) {
        while (true) {
            String s = line(prompt);
            if (valid.test(s)) return s;
            System.out.println("  x " + errorMessage);
        }
    }

    /** Whole number between min and max. Typing 'exit' cancels. */
    public static int askInt(String prompt, int min, int max) {
        while (true) {
            String s = line(prompt);
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) {
                // falls through to the message
            }
            System.out.println("  x Please enter a whole number between " + min + " and " + max + ".");
        }
    }

    /** Menu choice. ('exit' is not special here - menus have their own Back / Exit option.) */
    public static int choice(String prompt, int min, int max) {
        while (true) {
            String s = raw(prompt);
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException ignored) {
                // falls through to the message
            }
            System.out.println("  x Invalid choice. Enter a number from " + min + " to " + max + ".");
        }
    }

    public static BigDecimal askAmount(String prompt) {
        while (true) {
            String s = line(prompt);
            try {
                BigDecimal v = new BigDecimal(s);
                if (v.signum() > 0 && v.compareTo(MAX_AMOUNT) <= 0 && v.scale() <= 2) return v;
            } catch (NumberFormatException ignored) {
                // falls through to the message
            }
            System.out.println("  x Enter an amount above 0 (max 1000000, up to 2 decimals).");
        }
    }

    /** Returns the proper month name, e.g. "April", whether the user typed 4, apr or April. */
    public static String askMonth(String prompt) {
        while (true) {
            String m = Validator.canonicalMonth(line(prompt));
            if (m != null) return m;
            System.out.println("  x Enter a month like 3, Mar or March.");
        }
    }

    public static int askYear(String prompt) {
        return askInt(prompt, 2000, 2100);
    }

    /** Wing prompt. Empty / - / 0 / none means "no wing" and gives "-". */
    public static String askWing(String prompt) {
        while (true) {
            String w = Validator.normalizeWing(line(prompt));
            if (w != null) return w;
            System.out.println("  x Wing can have letters/digits only (max 10). Enter - if there is no wing.");
        }
    }

    public static boolean askYesNo(String prompt) {
        while (true) {
            String s = raw(prompt + " (yes/no): ").toLowerCase();
            if (s.equals("yes") || s.equals("y")) return true;
            if (s.equals("no") || s.equals("n")) return false;
            System.out.println("  x Please type yes or no.");
        }
    }

    /** Password prompt: hidden typing when a real console exists (some IDEs do not have one). */
    public static String secret(String prompt) {
        java.io.Console console = System.console();
        if (console != null) {
            char[] c = console.readPassword(prompt);
            if (c == null) throw new InputEndedException();
            String s = new String(c).trim();
            java.util.Arrays.fill(c, ' ');
            if (s.equalsIgnoreCase("exit")) throw new CancelledException();
            return s;
        }
        return line(prompt);
    }

    /** New password: strength check + confirmation. */
    public static String askNewPassword(String prompt) {
        while (true) {
            String p = secret(prompt);
            String problem = Validator.passwordProblem(p);
            if (problem != null) {
                System.out.println("  x " + problem);
                continue;
            }
            String again = secret("Confirm password: ");
            if (p.equals(again)) return p;
            System.out.println("  x Passwords do not match. Try again.");
        }
    }

    public static void pause() {
        raw("\nPress Enter to continue...");
    }
}
