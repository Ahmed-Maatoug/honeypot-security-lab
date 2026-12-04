package com.thunderlock.pockethoneypot;

import android.content.Context;
import android.content.SharedPreferences;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.Set;

/**
 * =============================================================================
 * SECURITYAUTHMANAGER.JAVA - Multi-User Cryptographic Vault & Session Manager
 * =============================================================================
 *
 * CONCEPT:
 * Central vault managing user registration, credential hashing with SHA-256,
 * login verification via pattern or password, and session tracking.
 */
public class SecurityAuthManager {

    // SharedPreferences file name for the user credential vault
    private static final String PREF_NAME = "pockethoneypot_multiuser_vault";
    // Key storing the set of all registered username identifiers
    private static final String KEY_USER_LIST = "registered_usernames";
    // Key storing the currently logged-in username session
    private static final String KEY_CURRENT_USER = "current_session_user";

    // Singleton instance reference
    private static SecurityAuthManager instance;
    // Android SharedPreferences instance for persistent storage
    private final SharedPreferences prefs;

    // Private constructor (Singleton pattern)
    private SecurityAuthManager(Context context) {
        // Open or create the private SharedPreferences file in MODE_PRIVATE
        prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Returns the thread-safe singleton instance.
     */
    public static synchronized SecurityAuthManager getInstance(Context context) {
        // Create instance if not already initialized
        if (instance == null) {
            instance = new SecurityAuthManager(context);
        }
        // Return existing or newly created instance
        return instance;
    }

    /**
     * Checks if at least one user is registered in the system.
     */
    public boolean hasRegisteredUsers() {
        // Retrieve the stored set of registered usernames
        Set<String> users = prefs.getStringSet(KEY_USER_LIST, null);
        // Return true if the set exists and is not empty
        return users != null && !users.isEmpty();
    }

    /**
     * Checks if a specific username already exists.
     */
    public boolean userExists(String username) {
        // Check for null or empty input
        if (username == null || username.trim().isEmpty()) return false;
        // Retrieve current registered users set
        Set<String> users = prefs.getStringSet(KEY_USER_LIST, new HashSet<>());
        // Check if lowercase normalized username is already registered
        return users.contains(username.trim().toLowerCase());
    }

    /**
     * Registers a new user with their unique username, password, and pattern.
     */
    public boolean registerUser(String username, String password, String pattern) {
        // Validate required inputs
        if (username == null || username.trim().isEmpty() ||
                password == null || password.isEmpty() ||
                pattern == null || pattern.isEmpty()) {
            return false; // Invalid registration parameters
        }

        // Normalize username to lowercase for case-insensitive lookup
        String normalizedUser = username.trim().toLowerCase();
        // Clone the existing username set (SharedPreferences returns an unmodifiable set)
        Set<String> users = new HashSet<>(prefs.getStringSet(KEY_USER_LIST, new HashSet<>()));
        // Add new normalized username to set
        users.add(normalizedUser);

        // Compute SHA-256 cryptographic hash of the password
        String passHash = hashSha256(password);
        // Compute SHA-256 cryptographic hash of the unlock pattern string
        String patternHash = hashSha256(pattern);

        // Save new user data atomically into SharedPreferences
        return prefs.edit()
                .putStringSet(KEY_USER_LIST, users) // Save updated user set
                .putString("user_" + normalizedUser + "_display", username.trim()) // Save display name
                .putString("user_" + normalizedUser + "_pass", passHash) // Save password hash
                .putString("user_" + normalizedUser + "_pattern", patternHash) // Save pattern hash
                .putString(KEY_CURRENT_USER, username.trim()) // Auto-login the new user
                .commit(); // Write to disk synchronously
    }

    /**
     * Verifies user credentials via Username and Password.
     */
    public boolean loginWithPassword(String username, String password) {
        // Check for null inputs
        if (username == null || password == null) return false;
        // Normalize username to lowercase
        String normalizedUser = username.trim().toLowerCase();
        // Verify user exists
        if (!userExists(normalizedUser)) return false;

        // Retrieve stored SHA-256 password hash
        String storedPassHash = prefs.getString("user_" + normalizedUser + "_pass", "");
        // Compare stored hash against hash of the typed password
        if (storedPassHash.equals(hashSha256(password))) {
            // Retrieve user's original display name
            String displayName = prefs.getString("user_" + normalizedUser + "_display", username.trim());
            // Set current active session user
            prefs.edit().putString(KEY_CURRENT_USER, displayName).commit();
            return true; // Password matched!
        }
        return false; // Password incorrect
    }

    /**
     * Verifies user credentials via Username and Gesture Pattern.
     */
    public boolean loginWithPattern(String username, String pattern) {
        // Check for null inputs
        if (username == null || pattern == null) return false;
        // Normalize username to lowercase
        String normalizedUser = username.trim().toLowerCase();
        // Verify user exists
        if (!userExists(normalizedUser)) return false;

        // Retrieve stored SHA-256 pattern hash
        String storedPatternHash = prefs.getString("user_" + normalizedUser + "_pattern", "");
        // Compare stored hash against hash of drawn pattern
        if (storedPatternHash.equals(hashSha256(pattern))) {
            // Retrieve user's original display name
            String displayName = prefs.getString("user_" + normalizedUser + "_display", username.trim());
            // Set current active session user
            prefs.edit().putString(KEY_CURRENT_USER, displayName).commit();
            return true; // Pattern matched!
        }
        return false; // Pattern incorrect
    }

    /**
     * Returns the currently authenticated user's name.
     */
    public String getCurrentUser() {
        // Return stored current user or default to "Analyst"
        return prefs.getString(KEY_CURRENT_USER, "Analyst");
    }

    /**
     * Gets the last active username to pre-fill the login field.
     */
    public String getLastUsername() {
        // Return stored username or empty string
        return prefs.getString(KEY_CURRENT_USER, "");
    }

    /**
     * Logs out the current user by clearing the active session.
     */
    public void logout() {
        // Remove active session key from SharedPreferences
        prefs.edit().remove(KEY_CURRENT_USER).commit();
    }

    /**
     * Computes SHA-256 cryptographic hash of a string.
     */
    private String hashSha256(String input) {
        try {
            // Get SHA-256 MessageDigest instance
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            // Compute byte array hash of UTF-8 input string
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            // StringBuilder to convert bytes to hexadecimal string
            StringBuilder hexString = new StringBuilder();
            // Loop through each byte
            for (byte b : hash) {
                // Convert byte to hex format
                String hex = Integer.toHexString(0xff & b);
                // Pad single digit with leading zero
                if (hex.length() == 1) hexString.append('0');
                // Append hex characters
                hexString.append(hex);
            }
            // Return 64-character hexadecimal digest string
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            // Fallback to basic string hashcode if algorithm unavailable
            return String.valueOf(input.hashCode());
        }
    }
}
