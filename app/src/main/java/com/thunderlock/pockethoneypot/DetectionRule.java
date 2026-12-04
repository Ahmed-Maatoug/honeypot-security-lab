package com.thunderlock.pockethoneypot;

import java.util.List;

/**
 * =============================================================================
 * DETECTIONRULE.JAVA - Abstract Contract for Intrusion Detection
 * =============================================================================
 *
 * CONCEPT:
 * In cybersecurity intrusion detection systems (IDS), different rules look
 * for different malicious patterns (e.g., brute-force login attempts vs
 * malicious payload injections).
 *
 * OOP CONCEPTS DEMONSTRATED:
 * 1. Abstract Class: Serves as a base blueprint. You cannot instantiate
 *    DetectionRule directly with 'new DetectionRule()'. Instead, subclasses
 *    (BruteForceRule, MaliciousCommandRule) must extend it.
 * 2. Abstract Methods: Forces every subclass to define its own:
 *    - matches(event, history): Logic to decide if an attack matched.
 *    - getSeverity(): Threat level if matched (HIGH, CRITICAL).
 *    - getDescription(): Human explanation of what this rule does.
 * 3. Inheritance & 'super': Common field 'name' is initialized by subclasses
 *    calling 'super(name)'.
 * 4. Polymorphism Foundation: AttackStore can evaluate a collection of
 *    DetectionRule objects without caring which specific subclass it is running!
 */
public abstract class DetectionRule {

    // Protected field so concrete subclasses can access it (Inheritance)
    protected String name;

    /**
     * Constructor called by subclasses using super(name).
     * @param name The descriptive name of the rule (e.g. "Brute-force")
     */
    protected DetectionRule(String name) {
        this.name = name;
    }

    /**
     * Abstract evaluation method: Checks if the incoming event matches this rule.
     *
     * @param e The newly captured attack event to analyze
     * @param history The historical list of all past attacks (used for rate/time analysis)
     * @return true if the attack matches the malicious pattern, false otherwise
     */
    public abstract boolean matches(AttackEvent e, List<AttackEvent> history);

    /**
     * Return the severity level this rule assigns when matched.
     * @return Severity enum constant (e.g. Severity.HIGH or Severity.CRITICAL)
     */
    public abstract Severity getSeverity();

    /**
     * Return a clear, plain-English explanation of what this rule detects.
     * @return Description text shown on the Detection Rules screen
     */
    public abstract String getDescription();

    /**
     * Public getter to read the rule name.
     * @return Rule name string
     */
    public String getName() {
        return name;
    }
}
