package com.thunderlock.pockethoneypot;

/**
 * =============================================================================
 * SEVERITY.JAVA - Threat Level Enumeration
 * =============================================================================
 *
 * CONCEPT:
 * In cybersecurity, threat scoring ranks security events from harmless scans
 * to catastrophic compromise. This enum models the 4 standard threat levels.
 *
 * OOP CONCEPTS DEMONSTRATED:
 * 1. Enum: Represents a fixed set of predefined constants.
 * 2. Encapsulation: Each constant holds a private 'label' string accessed via getLabel().
 * 3. Natural Ordering: In Java, enum constants have a built-in ordinal() value
 *    (LOW=0, MEDIUM=1, HIGH=2, CRITICAL=3). AttackStore uses this ordinal
 *    so the HIGHEST severity always wins when multiple rules match.
 */
public enum Severity {

    // Constant 0: Low threat (standard reconnaissance, harmless commands)
    LOW("Low"),

    // Constant 1: Medium threat (suspicious probing or abnormal requests)
    MEDIUM("Medium"),

    // Constant 2: High threat (brute-force bursts, rapid credential guessing)
    HIGH("High"),

    // Constant 3: Critical threat (shell injections, malware download commands)
    CRITICAL("Critical");

    // Private field for human-readable label shown in the UI badge (Encapsulation)
    private final String label;

    /**
     * Enum constructor called when each constant is initialized.
     * @param label The friendly text to display on screen (e.g., "Critical")
     */
    Severity(String label) {
        this.label = label;
    }

    /**
     * Public getter to safely access the private label field.
     * @return The friendly label string
     */
    public String getLabel() {
        return label;
    }
}
