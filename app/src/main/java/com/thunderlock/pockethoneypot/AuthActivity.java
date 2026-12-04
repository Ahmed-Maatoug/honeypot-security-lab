package com.thunderlock.pockethoneypot;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/**
 * =============================================================================
 * AUTHACTIVITY.JAVA - Multi-User Login & Registration Gateway
 * =============================================================================
 *
 * CONCEPT:
 * Allows multiple analysts to register and authenticate via either gesture pattern
 * or master password fallback.
 */
public class AuthActivity extends AppCompatActivity {

    // Reference to the multi-user security vault
    private SecurityAuthManager authManager;

    // Tabs for switching between Sign In and Register
    private Button tabLogin;
    private Button tabRegister;

    // Layout containers for the two tabs
    private View layoutLogin;
    private View layoutRegister;

    // Login Elements
    private EditText inputLoginUsername;
    private View containerPatternLogin;
    private View containerPasswordLogin;
    private PatternLockView patternLockView;
    private TextView loginPatternPrompt;
    private EditText inputLoginPassword;
    private Button btnLoginPassword;
    private Button btnSwitchAuthMethod;
    private boolean isPasswordMode = false;

    // Registration Elements
    private EditText inputRegUsername;
    private EditText inputRegPassword;
    private PatternLockView regPatternLockView;
    private TextView regPatternStatus;
    private Button btnCompleteRegistration;
    private String capturedRegistrationPattern = "";

    // Called when the activity is first created
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Call superclass onCreate
        super.onCreate(savedInstanceState);
        // Load the activity_auth.xml layout
        setContentView(R.layout.activity_auth);

        // Get the singleton SecurityAuthManager instance
        authManager = SecurityAuthManager.getInstance(this);

        // Find view references for tabs and layouts
        initViews();
        // Configure click listeners and tab toggling
        setupListeners();

        // Check if no users are registered yet
        if (!authManager.hasRegisteredUsers()) {
            // First time use: automatically open the Register tab
            showRegisterTab();
        } else {
            // Existing users found: open the Sign In tab by default
            showLoginTab();
            // Pre-fill last logged-in username for convenience
            inputLoginUsername.setText(authManager.getLastUsername());
        }
    }

    /**
     * Initializes all view references by finding their IDs in XML.
     */
    private void initViews() {
        // Tab buttons
        tabLogin = findViewById(R.id.tab_login);
        tabRegister = findViewById(R.id.tab_register);

        // Main containers
        layoutLogin = findViewById(R.id.layout_login);
        layoutRegister = findViewById(R.id.layout_register);

        // Login inputs and pattern view
        inputLoginUsername = findViewById(R.id.input_login_username);
        containerPatternLogin = findViewById(R.id.container_pattern_login);
        containerPasswordLogin = findViewById(R.id.container_password_login);
        patternLockView = findViewById(R.id.pattern_lock_view);
        loginPatternPrompt = findViewById(R.id.login_pattern_prompt);
        inputLoginPassword = findViewById(R.id.input_login_password);
        btnLoginPassword = findViewById(R.id.btn_login_password);
        btnSwitchAuthMethod = findViewById(R.id.btn_switch_auth_method);

        // Registration inputs and pattern view
        inputRegUsername = findViewById(R.id.input_reg_username);
        inputRegPassword = findViewById(R.id.input_reg_password);
        regPatternLockView = findViewById(R.id.reg_pattern_lock_view);
        regPatternStatus = findViewById(R.id.reg_pattern_status);
        btnCompleteRegistration = findViewById(R.id.btn_complete_registration);
    }

    /**
     * Configures button clicks, tab switches, and pattern listeners.
     */
    private void setupListeners() {
        // Tab click: Switch to Sign In
        tabLogin.setOnClickListener(v -> showLoginTab());
        // Tab click: Switch to Register
        tabRegister.setOnClickListener(v -> showRegisterTab());

        // 1. Gesture Pattern Login Listener
        patternLockView.setOnPatternListener(new PatternLockView.OnPatternListener() {
            @Override
            public void onPatternStarted() {
                // Update prompt text when user begins drawing
                loginPatternPrompt.setText("Verifying pattern signature...");
                // Reset text color to default cyan/emerald
                loginPatternPrompt.setTextColor(getResources().getColor(R.color.accent, null));
            }

            @Override
            public void onPatternComplete(String pattern) {
                // Retrieve entered username
                String username = inputLoginUsername.getText().toString().trim();
                // Check if username was left empty
                if (username.isEmpty()) {
                    // Show error on username input
                    inputLoginUsername.setError("Enter username first");
                    // Flash pattern in red error state
                    patternLockView.showError();
                    // Reset prompt
                    loginPatternPrompt.setText("Enter username first!");
                    // Color prompt red
                    loginPatternPrompt.setTextColor(Color.parseColor("#FF4D4D"));
                    return;
                }

                // Verify username and pattern with the auth vault
                if (authManager.loginWithPattern(username, pattern)) {
                    // Successful authentication: grant access to dashboard
                    grantAccess();
                } else {
                    // Wrong pattern: trigger visual error feedback on pattern view
                    patternLockView.showError();
                    // Display error message on prompt text
                    loginPatternPrompt.setText("❌ Pattern invalid for " + username);
                    // Color prompt red
                    loginPatternPrompt.setTextColor(Color.parseColor("#FF4D4D"));
                    // Show toast notification
                    Toast.makeText(AuthActivity.this, "Access Denied: Invalid Pattern", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // 2. Toggle between Pattern unlock and Password fallback
        btnSwitchAuthMethod.setOnClickListener(v -> {
            // Toggle boolean mode flag
            isPasswordMode = !isPasswordMode;
            // If in password mode
            if (isPasswordMode) {
                // Hide pattern view container
                containerPatternLogin.setVisibility(View.GONE);
                // Show password input container
                containerPasswordLogin.setVisibility(View.VISIBLE);
                // Change toggle button text
                btnSwitchAuthMethod.setText("Use Gesture Pattern instead");
            } else {
                // Hide password input container
                containerPasswordLogin.setVisibility(View.GONE);
                // Show pattern view container
                containerPatternLogin.setVisibility(View.VISIBLE);
                // Change toggle button text
                btnSwitchAuthMethod.setText("Use Password instead of Pattern");
            }
        });

        // 3. Password Fallback Unlock Button
        btnLoginPassword.setOnClickListener(v -> {
            // Get username input
            String username = inputLoginUsername.getText().toString().trim();
            // Get password input
            String password = inputLoginPassword.getText().toString();

            // Validate username
            if (username.isEmpty()) {
                inputLoginUsername.setError("Username required");
                return;
            }

            // Verify username and password with auth vault
            if (authManager.loginWithPassword(username, password)) {
                // Access granted!
                grantAccess();
            } else {
                // Invalid credentials toast
                Toast.makeText(this, "❌ Invalid Username or Password", Toast.LENGTH_SHORT).show();
            }
        });

        // 4. Registration Pattern Capture
        regPatternLockView.setOnPatternListener(new PatternLockView.OnPatternListener() {
            @Override
            public void onPatternStarted() {
                // Notify user that pattern gesture is being recorded
                regPatternStatus.setText("Recording pattern gesture...");
                regPatternStatus.setTextColor(getResources().getColor(R.color.accent, null));
            }

            @Override
            public void onPatternComplete(String pattern) {
                // Save the captured pattern string (e.g. "0-1-2")
                capturedRegistrationPattern = pattern;
                // Count how many dots were connected
                int points = pattern.split("-").length;
                // Display confirmation message with point count
                regPatternStatus.setText("✓ Pattern recorded! (" + points + " points connected)");
                regPatternStatus.setTextColor(getResources().getColor(R.color.accent, null));
            }
        });

        // 5. Complete Registration Button
        btnCompleteRegistration.setOnClickListener(v -> {
            // Get registration username
            String username = inputRegUsername.getText().toString().trim();
            // Get registration password
            String password = inputRegPassword.getText().toString();

            // Check username required
            if (username.isEmpty()) {
                inputRegUsername.setError("Username required");
                return;
            }

            // Check if username already exists
            if (authManager.userExists(username)) {
                inputRegUsername.setError("Username already taken! Choose another.");
                return;
            }

            // Check password length minimum 4 characters
            if (password.length() < 4) {
                inputRegPassword.setError("Password must be at least 4 characters");
                return;
            }

            // Check that a pattern with at least 3 connected dots was drawn
            if (capturedRegistrationPattern.isEmpty() || capturedRegistrationPattern.split("-").length < 3) {
                Toast.makeText(this, "Please draw a pattern connecting at least 3 dots", Toast.LENGTH_LONG).show();
                return;
            }

            // Register user in SecurityAuthManager vault
            boolean success = authManager.registerUser(username, password, capturedRegistrationPattern);
            // Check if registration succeeded
            if (success) {
                Toast.makeText(this, "Welcome " + username + "! Enrolled successfully.", Toast.LENGTH_SHORT).show();
                // Grant access to dashboard
                grantAccess();
            } else {
                Toast.makeText(this, "Registration failed, please retry", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Shows the Sign In tab and highlights its button.
     */
    private void showLoginTab() {
        // Show login layout
        layoutLogin.setVisibility(View.VISIBLE);
        // Hide register layout
        layoutRegister.setVisibility(View.GONE);
        // Highlight Sign In tab with accent color
        tabLogin.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.accent, null)));
        tabLogin.setTextColor(getResources().getColor(R.color.bg, null));
        // Reset Register tab to secondary color
        tabRegister.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#21262D")));
        tabRegister.setTextColor(getResources().getColor(R.color.text_secondary, null));
    }

    /**
     * Shows the Register tab and highlights its button.
     */
    private void showRegisterTab() {
        // Hide login layout
        layoutLogin.setVisibility(View.GONE);
        // Show register layout
        layoutRegister.setVisibility(View.VISIBLE);
        // Highlight Register tab with accent color
        tabRegister.setBackgroundTintList(ColorStateList.valueOf(getResources().getColor(R.color.accent, null)));
        tabRegister.setTextColor(getResources().getColor(R.color.bg, null));
        // Reset Sign In tab to secondary color
        tabLogin.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#21262D")));
        tabLogin.setTextColor(getResources().getColor(R.color.text_secondary, null));
    }

    /**
     * Launches DashboardActivity and finishes AuthActivity.
     */
    private void grantAccess() {
        // Create intent for DashboardActivity
        Intent intent = new Intent(this, DashboardActivity.class);
        // Start DashboardActivity
        startActivity(intent);
        // Close AuthActivity so user cannot navigate back without logging out
        finish();
    }
}
