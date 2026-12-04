package com.thunderlock.pockethoneypot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * =============================================================================
 * ATTACKSTORE.JAVA - Central State Manager & Polymorphic Rule Evaluator
 * =============================================================================
 *
 * CONCEPT:
 * Central database in memory: holds all attack logs, tracks IP frequencies,
 * evaluates detection rules, and broadcasts updates to UI listeners.
 */
public class AttackStore {

    // Maximum number of events stored in RAM before oldest entries are pruned
    private static final int MAX_EVENTS = 500;

    // The single shared instance (Singleton Pattern)
    private static AttackStore instance;

    // Chronological log list of all attack events
    private final ArrayList<AttackEvent> events;
    // Hash table counting attack attempts per IP address
    private final HashMap<String, Integer> attacksPerIp;

    // Polymorphic array of detection rules (extensible by simply adding more rules here)
    private final DetectionRule[] rules;

    // Registered listener for live event notifications (Observer pattern)
    private OnNewAttackListener listener;

    // Reference to the active honeypot server instance
    private HoneypotServer server;

    /**
     * Callback interface to notify activities when a new attack is captured.
     */
    public interface OnNewAttackListener {
        // Called when a new attack event is added
        void onNewAttack(AttackEvent e);
    }

    /**
     * Private constructor enforces the Singleton Pattern.
     */
    private AttackStore() {
        // Initialize dynamic list for events
        events = new ArrayList<>();
        // Initialize hash map for per-IP counts
        attacksPerIp = new HashMap<>();
        // Instantiate the polymorphic detection rules array (Tableau)
        rules = new DetectionRule[]{
                new BruteForceRule(),
                new MaliciousCommandRule()
        };
    }

    /**
     * Public static accessor for the singleton instance.
     */
    public static synchronized AttackStore getInstance() {
        // Instantiate if null
        if (instance == null) {
            instance = new AttackStore();
        }
        // Return singleton instance
        return instance;
    }

    /**
     * Core intrusion detection pipeline:
     * 1. Evaluates incoming event against all detection rules polymorphically.
     * 2. Selects the highest severity among all matching rules.
     * 3. Updates IP counters and logs the event.
     * 4. Enforces 500-event memory limit.
     * 5. Dispatches real-time notification to registered UI listener.
     */
    public synchronized void addEvent(AttackEvent e) {
        // Start with default baseline severity LOW
        Severity highest = Severity.LOW;
        // Default rule name
        String matchedRule = "None";

        // POLYMORPHISM IN ACTION: Loop through abstract DetectionRule[] array
        for (int i = 0; i < rules.length; i++) {
            // Get current rule object (could be BruteForceRule or MaliciousCommandRule)
            DetectionRule r = rules[i];
            // Call matches() method - dynamically dispatches to subclass method at runtime
            if (r.matches(e, events)) {
                // If matched severity has higher ordinal value than current highest
                if (r.getSeverity().ordinal() > highest.ordinal()) {
                    // Update highest severity
                    highest = r.getSeverity();
                    // Save the name of the matched rule
                    matchedRule = r.getName();
                }
            }
        }

        // Apply final evaluated severity to event
        e.setSeverity(highest);
        // Apply matched rule name to event
        e.setRuleName(matchedRule);

        // Update attack counter for this IP in the HashMap
        int currentCount = attacksPerIp.getOrDefault(e.getIp(), 0);
        // Increment count and store back in map
        attacksPerIp.put(e.getIp(), currentCount + 1);

        // Add the event to our chronological list
        events.add(e);

        // Enforce memory limit: drop oldest event if exceeding MAX_EVENTS (500)
        if (events.size() > MAX_EVENTS) {
            // Remove event at index 0 (oldest)
            events.remove(0);
        }

        // Notify registered listener (Observer Pattern)
        if (listener != null) {
            // Send event callback to UI
            listener.onNewAttack(e);
        }
    }

    /**
     * Returns total number of recorded attacks.
     */
    public synchronized int getTotalAttacks() {
        // Return list size
        return events.size();
    }

    /**
     * Returns count of attacks matching a specific severity level.
     */
    public synchronized int getCountBySeverity(Severity s) {
        // Counter variable
        int count = 0;
        // Loop through all events
        for (int i = 0; i < events.size(); i++) {
            // Check if severity matches
            if (events.get(i).getSeverity() == s) {
                // Increment counter
                count++;
            }
        }
        // Return matching count
        return count;
    }

    /**
     * Finds the IP address with the highest number of attack attempts.
     */
    public synchronized String getTopAttackerIp() {
        // If map is empty, return null
        if (attacksPerIp.isEmpty()) return null;
        // Placeholder for top IP
        String topIp = null;
        // Highest count seen so far
        int max = 0;

        // Iterate through all key-value entries in the HashMap
        for (HashMap.Entry<String, Integer> entry : attacksPerIp.entrySet()) {
            // If current entry count exceeds max
            if (entry.getValue() > max) {
                // Update max count
                max = entry.getValue();
                // Update top IP address
                topIp = entry.getKey();
            }
        }
        // Return top IP found
        return topIp;
    }

    /**
     * Returns the number of attacks from a specific IP.
     */
    public synchronized int getCountForIp(String ip) {
        // Return count from HashMap or 0 if not present
        return attacksPerIp.getOrDefault(ip, 0);
    }

    /**
     * Returns a thread-safe copy of the events list.
     */
    public synchronized List<AttackEvent> getEventsCopy() {
        // Return fresh ArrayList copy to prevent ConcurrentModificationException
        return new ArrayList<>(events);
    }

    /**
     * Clears all recorded attacks and resets IP counters.
     */
    public synchronized void clear() {
        // Empty events list
        events.clear();
        // Empty IP counters map
        attacksPerIp.clear();
    }

    /**
     * Registers a listener for live attack notifications.
     */
    public synchronized void setListener(OnNewAttackListener l) {
        // Save listener reference
        this.listener = l;
    }

    /**
     * Returns the array of active detection rules.
     */
    public DetectionRule[] getRules() {
        // Return rules array
        return rules;
    }

    /**
     * Stores the active HoneypotServer instance.
     */
    public void setServer(HoneypotServer server) {
        // Save server reference
        this.server = server;
    }

    /**
     * Retrieves the active HoneypotServer instance.
     */
    public HoneypotServer getServer() {
        // Return server reference
        return server;
    }
}
