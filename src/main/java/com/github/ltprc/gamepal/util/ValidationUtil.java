package com.github.ltprc.gamepal.util;

import org.apache.commons.lang3.StringUtils;

/**
 * Input validation utility for request parameters.
 */
public class ValidationUtil {

    private ValidationUtil() {}

    /** Minimum username length */
    private static final int USERNAME_MIN_LENGTH = 2;
    /** Maximum username length */
    private static final int USERNAME_MAX_LENGTH = 50;
    /** Minimum password length */
    private static final int PASSWORD_MIN_LENGTH = 6;
    /** Maximum password length */
    private static final int PASSWORD_MAX_LENGTH = 50;
    /** UUID string length */
    private static final int UUID_LENGTH = 36;

    /**
     * Validate username format.
     * @return true if valid, false otherwise
     */
    public static boolean isValidUsername(String username) {
        if (StringUtils.isBlank(username)) {
            return false;
        }
        int len = username.length();
        if (len < USERNAME_MIN_LENGTH || len > USERNAME_MAX_LENGTH) {
            return false;
        }
        // Only allow alphanumeric, underscore, hyphen
        return username.matches("^[a-zA-Z0-9_-]+$");
    }

    /**
     * Validate password format.
     * @return true if valid, false otherwise
     */
    public static boolean isValidPassword(String password) {
        if (StringUtils.isBlank(password)) {
            return false;
        }
        int len = password.length();
        return len >= PASSWORD_MIN_LENGTH && len <= PASSWORD_MAX_LENGTH;
    }

    /**
     * Validate userCode format (UUID).
     * @return true if valid, false otherwise
     */
    public static boolean isValidUserCode(String userCode) {
        if (StringUtils.isBlank(userCode)) {
            return false;
        }
        if (userCode.length() != UUID_LENGTH) {
            return false;
        }
        // Basic UUID v4 format check: 8-4-4-4-12
        return userCode.matches("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$");
    }

    /**
     * Validate a generic non-blank string field.
     * @return true if not blank and within max length
     */
    public static boolean isValidString(String value, int maxLength) {
        if (StringUtils.isBlank(value)) {
            return false;
        }
        return value.length() <= maxLength;
    }

    /**
     * Validate token format (UUID).
     * @return true if valid, false otherwise
     */
    public static boolean isValidToken(String token) {
        return isValidUserCode(token); // Token is also UUID format
    }
}
