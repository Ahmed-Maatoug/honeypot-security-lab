package com.thunderlock.pockethoneypot;

import java.util.List;

/**
 * =============================================================================
 * MALICIOUSCOMMANDRULE.JAVA - Payload & Signature-Based Exploit Detection
 * =============================================================================
 *
 * CONCEPT:
 * Attackers who gain shell access immediately attempt to drop malware, gain
 * root permissions, establish reverse shells, or destroy system logs.
 *
 * DETECTION LOGIC:
 * Scans the username, password, and shell commands typed by the attacker
 * for known malicious hacker keywords (e.g. wget, curl, chmod, rm -rf, bash -i).
 * If any keyword is found, this rule fires and flags the attack as CRITICAL.
 *
 * OOP CONCEPTS DEMONSTRATED:
 * 1. Inheritance: 'extends DetectionRule' inherits the base detection contract.
 * 2. super(): Passes "Malicious command" to base class constructor.
 * 3. Polymorphism (@Override): Overrides matches(), getSeverity(), and getDescription().
 * 4. Case-Insensitive String Analysis: Normalizes input to lowercase to prevent evasion.
 */
public class MaliciousCommandRule extends DetectionRule {

    // Signature database of high-threat commands and injection strings
    private static final String[] SUSPICIOUS_WORDS = {
            "wget",      // Downloading external malware scripts over HTTP
            "curl",      // Exfiltrating data or downloading payloads
            "/bin/sh",   // Spawning a root shell binary
            "bash -i",   // Spawning an interactive reverse shell
            "chmod",     // Modifying file permissions (e.g. chmod +x malware)
            "rm -rf",    // Deleting directories / wiping system files
            "nc -e",     // Netcat backdoor / reverse shell execution
            "python -c", // Python one-liner shell payload
            "perl -e",   // Perl one-liner shell payload
            "tftp"       // Legacy TFTP binary download
    };

    /**
     * Constructor: Invokes super("Malicious command") to name this rule.
     */
    public MaliciousCommandRule() {
        super("Malicious command");
    }

    /**
     * Scans the combined username, password, and input for any suspicious keywords.
     *
     * @param e The attack event being inspected
     * @param history Unused here, but required by the DetectionRule contract
     * @return true if any suspicious keyword was detected, false otherwise
     */
    @Override // Polymorphism: Overriding the abstract method from DetectionRule
    public boolean matches(AttackEvent e, List<AttackEvent> history) {
        // Concatenate all text fields and convert to lowercase for case-insensitive matching
        String combined = (e.getUsername() + " " + e.getPassword() + " " + e.getInput()).toLowerCase();

        // Check if any keyword appears inside the combined text
        for (int i = 0; i < SUSPICIOUS_WORDS.length; i++) {
            if (combined.contains(SUSPICIOUS_WORDS[i])) {
                return true; // Match found! Escalate to Critical
            }
        }

        return false;
    }

    /**
     * Returns CRITICAL severity level (red badge).
     */
    @Override
    public Severity getSeverity() {
        return Severity.CRITICAL;
    }

    /**
     * Explains the rule logic for the Detection Rules screen.
     */
    @Override
    public String getDescription() {
        return "Triggers when the username, password, or typed commands contain "
                + "known malicious keywords such as wget, curl, /bin/sh, chmod, "
                + "or rm -rf. These indicate the attacker is trying to download "
                + "malware or gain unauthorized shell access.";
    }
}
