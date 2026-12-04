package com.thunderlock.pockethoneypot;

import java.util.List;

/**
 * =============================================================================
 * BRUTEFORCERULE.JAVA - Automated Credential Stuffing & Rate-Based Detection
 * =============================================================================
 *
 * CONCEPT:
 * A brute-force attack happens when an automated script or bot rapidly tries
 * many username and password combinations against a server to break in.
 *
 * DETECTION LOGIC:
 * If the SAME IP address makes 5 or more login attempts within 60 seconds
 * (1 minute), this rule fires and flags the attack as HIGH severity.
 *
 * OOP CONCEPTS DEMONSTRATED:
 * 1. Inheritance: 'extends DetectionRule' inherits the common contract and name field.
 * 2. super(): Constructor calls 'super("Brute-force")' to pass the rule name up to base class.
 * 3. Polymorphism (@Override): Overrides matches(), getSeverity(), and getDescription()
 *    with concrete behavior specific to brute-force detection.
 */
public class BruteForceRule extends DetectionRule {

    // Threshold: How many attempts from the same IP trigger the rule
    private static final int THRESHOLD = 5;

    // Time window: 60 seconds expressed in milliseconds (60,000 ms)
    private static final long WINDOW_MS = 60_000;

    /**
     * Constructor: Invokes super("Brute-force") to name this rule.
     */
    public BruteForceRule() {
        super("Brute-force");
    }

    /**
     * Checks if the attacker IP has accumulated 5+ attempts in the last 60 seconds.
     *
     * @param e The current attack event being evaluated
     * @param history The historical list of all past attacks stored in AttackStore
     * @return true if 5 or more attempts occurred from this IP within 60s, false otherwise
     */
    @Override // Polymorphism: Overriding the abstract method from DetectionRule
    public boolean matches(AttackEvent e, List<AttackEvent> history) {
        long now = e.getTimestamp();
        int count = 1; // Count the current event

        // Iterate through past attacks to check for the same IP within the time window
        for (int i = 0; i < history.size(); i++) {
            AttackEvent past = history.get(i);
            boolean sameIp = past.getIp().equals(e.getIp());
            boolean withinWindow = (now - past.getTimestamp()) <= WINDOW_MS;

            if (sameIp && withinWindow) {
                count++;
            }
        }

        // Returns true if the count reached or exceeded our threshold of 5
        return count >= THRESHOLD;
    }

    /**
     * Returns HIGH severity level (orange badge).
     */
    @Override
    public Severity getSeverity() {
        return Severity.HIGH;
    }

    /**
     * Explains the rule logic for the Detection Rules screen.
     */
    @Override
    public String getDescription() {
        return "Triggers when the same IP address sends 5 or more login attempts "
                + "within 60 seconds. This pattern indicates an automated brute-force "
                + "bot trying many username/password combinations.";
    }
}
