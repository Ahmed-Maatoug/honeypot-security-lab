package com.thunderlock.pockethoneypot;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.os.Bundle;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * =============================================================================
 * DASHBOARDACTIVITY.JAVA - Modern Cybersecurity SOC Dashboard Controller
 * =============================================================================
 *
 * CONCEPT:
 * Central Security Operations Center (SOC) dashboard. Displays live decoy server
 * status, rolling metric counters, severity distribution spectrum, top attacker IP,
 * and controls for attack simulations and session logout.
 */
public class DashboardActivity extends AppCompatActivity {

    // Status beacon and subtext views
    private TextView statusText;
    private TextView statusSubtext;
    // Server start/stop toggle button
    private Button btnToggle;

    // Counter TextViews for rolling numeric animations
    private TextView countTotal;
    private TextView countHigh;
    private TextView countCritical;
    // Top threat origin intelligence TextView
    private TextView topAttackerText;

    // Proportional colored views for the threat severity spectrum bar
    private View barLow;
    private View barMedium;
    private View barHigh;
    private View barCritical;

    // Active honeypot server reference
    private HoneypotServer server;
    // Radar pulse animator for the status beacon
    private ObjectAnimator statusPulseAnimator;

    // Cached previous values for smooth rolling counter animations
    private int lastTotal = 0;
    private int lastHigh = 0;
    private int lastCritical = 0;

    // Called when the activity is first created
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Call superclass onCreate
        super.onCreate(savedInstanceState);
        // Load activity_dashboard.xml layout
        setContentView(R.layout.activity_dashboard);

        // Find and bind all UI component references
        initViews();
        // Configure click listeners and touch-scale animations
        setupButtons();
        // Configure navigation cards (Live Feed & Detection Rules)
        setupNavigation();
        // Start or connect to the HoneypotServer instance
        initServer();
        // Refresh dashboard metrics
        refreshDashboard();

        // Display the currently authenticated analyst's callsign
        TextView analystNameView = findViewById(R.id.dashboard_analyst_name);
        if (analystNameView != null) {
            String currentUser = SecurityAuthManager.getInstance(this).getCurrentUser();
            analystNameView.setText("Analyst: " + currentUser);
        }

        // Apply cyber gradient shader to title
        setupBrandTitle();
    }

    /**
     * Applies a cyber metallic gradient shader and glow to the 'HONEYPOT' title text.
     */
    private void setupBrandTitle() {
        TextView honeypotTitle = findViewById(R.id.app_title_honeypot);
        if (honeypotTitle != null) {
            honeypotTitle.post(() -> {
                TextPaint paint = honeypotTitle.getPaint();
                float width = paint.measureText(honeypotTitle.getText().toString());
                if (width > 0) {
                    // Linear gradient shader from neon mint to electric cyan
                    Shader textShader = new LinearGradient(
                            0, 0, width, 0,
                            new int[]{
                                    Color.parseColor("#00F5A0"), // Neon mint
                                    Color.parseColor("#00E5A8"), // Cyber emerald
                                    Color.parseColor("#00D9F5")  // Electric cyan
                            },
                            null,
                            Shader.TileMode.CLAMP);
                    paint.setShader(textShader);
                    honeypotTitle.invalidate(); // Request redraw
                }
            });
        }
    }

    /**
     * Sets up click listeners and adds tactile touch-scale animations.
     */
    private void setupButtons() {
        // Toggle server running state
        btnToggle.setOnClickListener(v -> toggleServer());
        attachTouchScale(btnToggle);

        // Simulate single attack button
        View btnSimulate = findViewById(R.id.btn_simulate);
        btnSimulate.setOnClickListener(v -> AttackSimulator.simulateOne());
        attachTouchScale(btnSimulate);

        // Simulate brute-force burst button (6x wave)
        View btnBurst = findViewById(R.id.btn_burst);
        btnBurst.setOnClickListener(v -> AttackSimulator.simulateBurst());
        attachTouchScale(btnBurst);

        // Clear all recorded data button
        View btnClear = findViewById(R.id.btn_clear);
        btnClear.setOnClickListener(v -> {
            AttackStore.getInstance().clear();
            lastTotal = 0;
            lastHigh = 0;
            lastCritical = 0;
            refreshDashboard();
        });
        attachTouchScale(btnClear);
    }

    /**
     * Sets up navigation cards to open Live Feed and Detection Rules.
     */
    private void setupNavigation() {
        // Live Feed card
        View cardFeed = findViewById(R.id.card_feed);
        cardFeed.setOnClickListener(v -> startActivity(new Intent(this, FeedActivity.class)));
        attachTouchScale(cardFeed);

        // Rules Engine card
        View cardRules = findViewById(R.id.card_rules);
        cardRules.setOnClickListener(v -> startActivity(new Intent(this, RulesActivity.class)));
        attachTouchScale(cardRules);

        // Session Logout button
        View btnLogout = findViewById(R.id.btn_logout);
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                // Clear active user session
                SecurityAuthManager.getInstance(this).logout();
                // Redirect back to AuthActivity
                Intent intent = new Intent(this, AuthActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish(); // Close dashboard
            });
            attachTouchScale(btnLogout);
        }
    }

    /**
     * Adds tactile spring scale animation on press.
     */
    @SuppressLint("ClickableViewAccessibility")
    private void attachTouchScale(View view) {
        view.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN: // Pressed down: scale down slightly
                    v.animate()
                            .scaleX(0.96f)
                            .scaleY(0.96f)
                            .setDuration(100)
                            .setInterpolator(new AccelerateDecelerateInterpolator())
                            .start();
                    break;
                case MotionEvent.ACTION_UP: // Released: spring back with overshoot
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1.0f)
                            .scaleY(1.0f)
                            .setDuration(160)
                            .setInterpolator(new OvershootInterpolator(2.0f))
                            .start();
                    break;
            }
            return false; // Allow standard onClick to execute
        });
    }

    /**
     * Initializes the background HoneypotServer instance.
     */
    private void initServer() {
        // Check if server is already registered in AttackStore
        HoneypotServer existing = AttackStore.getInstance().getServer();
        if (existing != null) {
            server = existing;
            server.setCallback(text -> runOnUiThread(() -> updateServerStatusUi(text)));
            if (server.isRunning()) {
                updateServerStatusUi("Listening on port 2222");
            } else {
                updateServerStatusUi("Stopped");
            }
            return;
        }

        // Create new server instance with UI callback
        server = new HoneypotServer(2222, text -> {
            runOnUiThread(() -> updateServerStatusUi(text));
        });

        AttackStore.getInstance().setServer(server);
        server.start(); // Start listening
    }

    /**
     * Updates server status text and toggle button label.
     */
    private void updateServerStatusUi(String text) {
        if (text.startsWith("Listening")) {
            statusText.setText("● " + text);
            statusText.setTextColor(getResources().getColor(R.color.accent, null));
            btnToggle.setText("Stop");
            startStatusPulse(); // Start radar pulse animation
        } else {
            statusText.setText("○ " + text);
            statusText.setTextColor(getResources().getColor(R.color.text_secondary, null));
            btnToggle.setText("Start");
            stopStatusPulse(); // Stop pulse animation
        }
    }

    /**
     * Animates the status text with a gentle breathing pulse effect (radar beacon).
     */
    private void startStatusPulse() {
        if (statusPulseAnimator == null) {
            statusPulseAnimator = ObjectAnimator.ofFloat(statusText, "alpha", 1.0f, 0.45f);
            statusPulseAnimator.setDuration(900);
            statusPulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
            statusPulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
            statusPulseAnimator.setInterpolator(new AccelerateDecelerateInterpolator());
        }
        if (!statusPulseAnimator.isRunning()) {
            statusPulseAnimator.start();
        }
    }

    /**
     * Stops the pulse animation when the honeypot server is stopped.
     */
    private void stopStatusPulse() {
        if (statusPulseAnimator != null && statusPulseAnimator.isRunning()) {
            statusPulseAnimator.cancel();
            statusText.setAlpha(1.0f);
        }
    }

    /**
     * Toggles server state between started and stopped.
     */
    private void toggleServer() {
        if (server.isRunning()) {
            server.stop();
        } else {
            server.start();
        }
    }

    /**
     * Refreshes all dashboard statistics and triggers rolling counters.
     */
    private void refreshDashboard() {
        AttackStore store = AttackStore.getInstance();

        // 1. Fetch current attack counts
        int total = store.getTotalAttacks();
        int high = store.getCountBySeverity(Severity.HIGH);
        int critical = store.getCountBySeverity(Severity.CRITICAL);

        // 2. Animate rolling number counters
        animateCounter(countTotal, lastTotal, total);
        animateCounter(countHigh, lastHigh, high);
        animateCounter(countCritical, lastCritical, critical);

        lastTotal = total;
        lastHigh = high;
        lastCritical = critical;

        // 3. Update top attacker IP card
        String topIp = store.getTopAttackerIp();
        if (topIp == null) {
            topAttackerText.setText("No attacks yet");
        } else {
            int ipCount = store.getCountForIp(topIp);
            topAttackerText.setText(String.format(Locale.getDefault(), "%s (%d attacks)", topIp, ipCount));
        }

        // 4. Update the threat severity spectrum bar
        updateSeverityBar(store, total);
    }

    /**
     * Animates a TextView rolling smoothly from startVal to endVal.
     */
    private void animateCounter(TextView targetView, int startVal, int endVal) {
        if (startVal == endVal) {
            targetView.setText(String.valueOf(endVal));
            return;
        }

        ValueAnimator animator = ValueAnimator.ofInt(startVal, endVal);
        animator.setDuration(400); // 400ms duration
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation ->
                targetView.setText(String.valueOf(animation.getAnimatedValue())));
        animator.start();
    }

    /**
     * Adjusts the proportional weights of the threat severity spectrum bar.
     */
    private void updateSeverityBar(AttackStore store, int total) {
        if (total == 0) {
            // Evenly split placeholder weights
            setBarWeight(barLow, 1f);
            setBarWeight(barMedium, 1f);
            setBarWeight(barHigh, 1f);
            setBarWeight(barCritical, 1f);
            return;
        }

        // Calculate counts for each severity level
        int low = store.getCountBySeverity(Severity.LOW);
        int medium = store.getCountBySeverity(Severity.MEDIUM);
        int high = store.getCountBySeverity(Severity.HIGH);
        int critical = store.getCountBySeverity(Severity.CRITICAL);

        // Apply proportional weights
        setBarWeight(barLow, low);
        setBarWeight(barMedium, medium);
        setBarWeight(barHigh, high);
        setBarWeight(barCritical, critical);
    }

    /**
     * Sets layout weight on a spectrum view.
     */
    private void setBarWeight(View view, float weight) {
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) view.getLayoutParams();
        params.weight = Math.max(weight, 0);
        view.setLayoutParams(params);
    }

    /**
     * Finds and caches view references from activity_dashboard.xml.
     */
    private void initViews() {
        statusText = findViewById(R.id.status_text);
        statusSubtext = findViewById(R.id.status_subtext);
        btnToggle = findViewById(R.id.btn_toggle);

        countTotal = findViewById(R.id.count_total);
        countHigh = findViewById(R.id.count_high);
        countCritical = findViewById(R.id.count_critical);
        topAttackerText = findViewById(R.id.top_attacker_text);

        barLow = findViewById(R.id.bar_low);
        barMedium = findViewById(R.id.bar_medium);
        barHigh = findViewById(R.id.bar_high);
        barCritical = findViewById(R.id.bar_critical);
    }

    // =========================================================================
    // LIFECYCLE METHODS
    // =========================================================================

    @Override
    protected void onStart() {
        super.onStart();
        // Subscribe to live attack updates from AttackStore (Observer Pattern)
        AttackStore.getInstance().setListener(e -> {
            runOnUiThread(this::refreshDashboard);
        });
        if (server != null) {
            if (server.isRunning()) {
                updateServerStatusUi("Listening on port 2222");
            } else {
                updateServerStatusUi("Stopped");
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Catch any state changes while paused
        refreshDashboard();
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Unregister listener to avoid memory leaks
        AttackStore.getInstance().setListener(null);
        stopStatusPulse();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Stop server only if activity is finishing permanently
        if (isFinishing() && server != null) {
            server.stop();
        }
    }
}
