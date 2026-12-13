/*
 * ====================================================================
 *  FILE     : Validator.java   (package util)
 *  PURPOSE  : Checks user input and hashes passwords.
 *
 *  CONCEPTS USED
 *    1. static utility methods  - used as Validator.isValidEmail(...)
 *    2. Regular expressions     - pattern checking with matches()
 *    3. Hashing (SHA-256)       - password security
 *    4. Exception handling      - NumberFormatException is turned into a
 *                                 friendly message
 *
 *  WHY ONE CLASS FOR ALL CHECKS?
 *    The same rules (for example a valid phone number) are needed on many
 *    screens. Writing them once means they are always consistent.
 * ====================================================================
 */
package credence.util;

import java.security.MessageDigest;

public class Validator {

    // ===== NAME : at least 3 characters =====
    public static boolean isValidName(String name) {
        return name != null && name.trim().length() >= 3;
    }

    // ===== EMAIL : text@domain.extension =====
    // matches() checks the whole text against a regular expression (pattern).
    public static boolean isValidEmail(String email) {
        return email != null && email.matches("^[A-Za-z0-9._]+@[A-Za-z0-9.]+\\.[a-z]{2,}$");
    }

    // ===== PHONE : exactly 10 digits, first digit 6 to 9 (Indian mobile number) =====
    public static boolean isValidPhone(String phone) {
        return phone != null && phone.matches("[6-9][0-9]{9}");
    }

    // ===== PASSWORD : minimum 6 characters =====
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    // ===== AMOUNT : text from the text box -> positive number =====
    // WHY: text boxes give us a String. If the user types "abc" then
    // Double.parseDouble throws NumberFormatException. We catch it and throw a
    // clear message instead, so the user sees a popup and not a crash.
    public static double parseAmount(String text) {
        try {
            double value = Double.parseDouble(text.trim());
            if (value <= 0) {
                throw new IllegalArgumentException("Amount must be greater than zero");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid number");
        }
    }

    // ===== PASSWORD HASHING (SHA-256) =====
    // WHY: if someone steals the database, they should NOT see real passwords.
    // A hash is a one-way scramble: the same password always gives the same hash,
    // but the password cannot be recovered from the hash.
    // At login we hash what the user typed and compare the two hashes.
    public static String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(password.getBytes("UTF-8"));

            // convert the bytes into readable hexadecimal text (like 240be518...)
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Could not hash password");
        }
    }
}
