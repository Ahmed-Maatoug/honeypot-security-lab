package com.thunderlock.pockethoneypot;

/**
 * =============================================================================
 * ATTACKEVENT.JAVA - The Core Attack Data Model
 * =============================================================================
 *
 * CONCEPT:
 * Represents a single captured intrusion attempt against the honeypot.
 * Encapsulates all forensic attributes: IP, credentials, commands, timestamp,
 * source, severity, and matched rule.
 */
public class AttackEvent {

    // Attacker's IP address (e.g., "192.168.1.50" or "127.0.0.1")
    private final String ip;
    // Username typed at login prompt (e.g., "admin")
    private final String username;
    // Password typed at password prompt (e.g., "123456")
    private final String password;
    // Raw commands typed into the decoy shell (e.g., "wget malware.sh")
    private final String input;
    // Epoch millisecond timestamp when attack happened
    private final long timestamp;
    // Origin source: "REAL" (live socket) or "SIMULATED" (demo button)
    private final String source;

    // Threat severity level assigned by detection rules
    private Severity severity;
    // Name of the highest-severity detection rule that matched
    private String ruleName;

    /**
     * Primary constructor: Builds a fresh attack event.
     */
    public AttackEvent(String ip, String username, String password, String input, String source) {
        // Save the attacker's IP address
        this.ip = ip;
        // Save the attempted username
        this.username = username;
        // Save the attempted password
        this.password = password;
        // Save the entered shell commands
        this.input = input;
        // Record the current system timestamp in milliseconds
        this.timestamp = System.currentTimeMillis();
        // Tag whether this came from a real network socket or simulation
        this.source = source;
        // Default severity to LOW until evaluated by detection rules
        this.severity = Severity.LOW;
        // Default rule name to "None"
        this.ruleName = "None";
    }

    // =========================================================================
    // GETTERS (Encapsulation: Read-only access to private fields)
    // =========================================================================

    // Returns the attacker's IP address
    public String getIp() { return ip; }

    // Returns the username attempted
    public String getUsername() { return username; }

    // Returns the password attempted
    public String getPassword() { return password; }

    // Returns the shell commands entered
    public String getInput() { return input; }

    // Returns the attack timestamp
    public long getTimestamp() { return timestamp; }

    // Returns the source ("REAL" or "SIMULATED")
    public String getSource() { return source; }

    // Returns the assigned severity level
    public Severity getSeverity() { return severity; }

    // Returns the name of the rule that matched
    public String getRuleName() { return ruleName; }

    // =========================================================================
    // SETTERS (Controlled mutation by AttackStore only)
    // =========================================================================

    // Updates the severity level
    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    // Updates the matched rule name
    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }
}
