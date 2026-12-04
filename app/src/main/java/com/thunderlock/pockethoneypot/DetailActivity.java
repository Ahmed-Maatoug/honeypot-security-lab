package com.thunderlock.pockethoneypot;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * =============================================================================
 * DETAILACTIVITY.JAVA - Digital Forensics & Incident Response Analysis
 * =============================================================================
 *
 * CONCEPT:
 * Deep-dive forensic breakdown of a selected attack: shows IP, credentials,
 * commands, rule matched, plain-English explanation, and firewall recommendation.
 */
public class DetailActivity extends AppCompatActivity {

    // Called when the activity is first created
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Call superclass onCreate method
        super.onCreate(savedInstanceState);
        // Load the activity_detail.xml layout
        setContentView(R.layout.activity_detail);

        // Find the top MaterialToolbar view
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        // Set toolbar back button to close this activity
        toolbar.setNavigationOnClickListener(v -> finish());

        // Extract the event index passed through the Intent extras (-1 default)
        int index = getIntent().getIntExtra("event_index", -1);
        // Retrieve the list of attack events from AttackStore
        List<AttackEvent> events = AttackStore.getInstance().getEventsCopy();

        // Validate that index is within valid list bounds
        if (index < 0 || index >= events.size()) {
            // Invalid index: exit activity safely
            finish();
            return;
        }

        // Display the forensic details for the chosen attack event
        displayEvent(events.get(index));
    }

    /**
     * Binds forensic data to all TextView fields.
     */
    private void displayEvent(AttackEvent event) {
        // 1. Find the severity badge TextView
        TextView badge = findViewById(R.id.detail_badge);
        // Set badge text to uppercase severity label (e.g. "CRITICAL")
        badge.setText(event.getSeverity().getLabel().toUpperCase(Locale.ROOT));
        // Retrieve the color code matching this severity
        int color = getSeverityColor(event.getSeverity());
        // Tint badge background with the severity color
        badge.setBackgroundTintList(ColorStateList.valueOf(color));

        // 2. Display attacker IP address
        ((TextView) findViewById(R.id.detail_ip)).setText(event.getIp());
        // Display total attack count recorded for this IP address
        ((TextView) findViewById(R.id.detail_ip_count)).setText(
                String.valueOf(AttackStore.getInstance().getCountForIp(event.getIp())));

        // 3. Create date formatter for "day/month/year hour:minute:second"
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());
        // Display the formatted timestamp
        ((TextView) findViewById(R.id.detail_time)).setText(fmt.format(new Date(event.getTimestamp())));

        // 4. Display the event source ("REAL" or "SIMULATED")
        ((TextView) findViewById(R.id.detail_source)).setText(event.getSource());

        // 5. Display the username and password attempted by the attacker
        ((TextView) findViewById(R.id.detail_username)).setText(event.getUsername());
        ((TextView) findViewById(R.id.detail_password)).setText(event.getPassword());

        // 6. Retrieve commands typed into the decoy shell
        String cmds = event.getInput();
        // Display commands or "none" if empty
        ((TextView) findViewById(R.id.detail_commands)).setText(
                (cmds == null || cmds.isEmpty()) ? "none" : cmds);

        // 7. Display the name of the detection rule triggered
        ((TextView) findViewById(R.id.detail_rule)).setText(event.getRuleName());

        // 8. Display educational explanation of what the attack means
        ((TextView) findViewById(R.id.detail_explanation)).setText(getExplanation(event));
        // Display actionable security recommendation for network administrators
        ((TextView) findViewById(R.id.detail_action)).setText(getRecommendedAction(event.getSeverity()));
    }

    /**
     * Translates technical attack data into a plain-English explanation.
     */
    private String getExplanation(AttackEvent event) {
        // Check the threat severity level
        switch (event.getSeverity()) {
            case CRITICAL: // Malware or exploit command detected
                return "This attacker attempted to execute dangerous commands such as downloading "
                        + "malware, modifying permissions, or gaining interactive shell access. "
                        + "This is an active exploit attempt that would compromise an unhardened server.";
            case HIGH:     // Rate limit / brute-force detected
                return "This IP address has made multiple rapid login attempts in a short timeframe, "
                        + "matching an automated brute-force credential stuffing attack. The attacker is "
                        + "using automated wordlists to crack common passwords.";
            case MEDIUM:   // Suspicious activity
                return "This event represents suspicious probing activity that warrants monitoring. "
                        + "The attacker may be scanning for open ports or running automated reconnaissance.";
            default:       // Single low threat scan
                return "This is a single reconnaissance login attempt. While no dangerous commands were "
                        + "typed, it confirms that automated bots are scanning the network for exposed services. "
                        + "The credentials have been logged for threat intelligence.";
        }
    }

    /**
     * Returns actionable incident response advice based on severity.
     */
    private String getRecommendedAction(Severity severity) {
        // Choose mitigation based on severity
        switch (severity) {
            case CRITICAL: // Immediate block
                return "Immediately blacklist this IP at the network perimeter firewall. "
                        + "Inspect all local servers for signs of compromise. Review authentication "
                        + "logs for any successful logins from this IP.";
            case HIGH:     // Rate limiting block
                return "Add this IP to an automated rate-limiting blocklist (e.g. Fail2ban). "
                        + "Enforce multi-factor authentication (MFA) and lock accounts with excessive failed attempts.";
            case MEDIUM:   // Watchlist
                return "Add this IP to a high-priority watchlist. Monitor ingress traffic logs "
                        + "for follow-up scans or secondary reconnaissance.";
            default:       // Passive monitoring
                return "No emergency action required. Continue passive monitoring. Ensure SSH "
                        + "keys and strong passwords are required on all production systems.";
        }
    }

    /**
     * Resolves the theme color for each severity level.
     */
    private int getSeverityColor(Severity severity) {
        // Variable for color resource ID
        int colorRes;
        // Select color based on severity
        switch (severity) {
            case MEDIUM:   colorRes = R.color.warning; break; // Amber warning
            case HIGH:     colorRes = R.color.high; break;    // Orange high
            case CRITICAL: colorRes = R.color.danger; break;  // Crimson danger
            default:       colorRes = R.color.accent; break;  // Emerald accent
        }
        // Return resolved color integer
        return ContextCompat.getColor(this, colorRes);
    }
}
