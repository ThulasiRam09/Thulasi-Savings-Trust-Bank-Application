package com.bank.util;

/**
 * Same validation rules as your original Verification class.
 */
public final class Verification {

    private Verification() {
    }

    public static boolean validName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return false;
        }
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            if (!Character.isLetter(ch) && ch != ' ') {
                return false;
            }
        }
        return true;
    }

    public static boolean validMobile(String mobile) {
        if (mobile == null || mobile.length() != 10) {
            return false;
        }
        for (int i = 0; i < mobile.length(); i++) {
            if (!Character.isDigit(mobile.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static boolean validEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        int at = email.indexOf('@');
        int dot = email.lastIndexOf('.');
        if (at <= 0) {
            return false;
        }
        if (dot <= at + 1) {
            return false;
        }
        if (dot == email.length() - 1) {
            return false;
        }
        return true;
    }

    public static boolean validPin(String pin) {
        if (pin == null || pin.length() != 4) {
            return false;
        }
        for (int i = 0; i < pin.length(); i++) {
            if (!Character.isDigit(pin.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static boolean validAmount(double amount) {
        return amount > 0;
    }

    public static boolean validAccountType(String type) {
        return type != null
                && (type.equalsIgnoreCase("SAVINGS")
                || type.equalsIgnoreCase("CURRENT")
                || type.equalsIgnoreCase("SALARY"));
    }
}
