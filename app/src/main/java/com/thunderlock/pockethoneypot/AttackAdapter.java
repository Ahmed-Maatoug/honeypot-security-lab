package com.thunderlock.pockethoneypot;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * =============================================================================
 * ATTACKADAPTER.JAVA - High-Performance Live Feed RecyclerView Adapter
 * =============================================================================
 *
 * CONCEPT:
 * Adapter that connects our in-memory list of AttackEvent objects to the
 * visual scrolling list on the screen (RecyclerView).
 */
public class AttackAdapter extends RecyclerView.Adapter<AttackAdapter.ViewHolder> {

    // Dynamic list holding the attack events to display
    private List<AttackEvent> events = new ArrayList<>();

    // Listener reference to send click events back to FeedActivity
    private OnItemClickListener clickListener;

    // Formatter to turn epoch milliseconds into "HH:mm:ss" clock time
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

    /**
     * Interface callback so FeedActivity can react when a card is clicked.
     */
    public interface OnItemClickListener {
        // Called when user taps a card at the given position
        void onItemClick(int position);
    }

    /**
     * Sets the click listener instance.
     */
    public void setOnItemClickListener(OnItemClickListener listener) {
        // Save the listener reference
        this.clickListener = listener;
    }

    /**
     * Replaces current list with new events and reverses order (newest first).
     */
    public void setEvents(List<AttackEvent> newEvents) {
        // Copy the incoming list to prevent modifying original
        this.events = new ArrayList<>(newEvents);
        // Reverse so the newest attacks appear at the very top (index 0)
        java.util.Collections.reverse(this.events);
        // Notify the RecyclerView to redraw all rows
        notifyDataSetChanged();
    }

    /**
     * Inflates item_attack.xml into a real View object and creates a ViewHolder.
     */
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the XML layout file (item_attack.xml) into a View object
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_attack, parent, false);
        // Wrap the inflated view in our ViewHolder and return it
        return new ViewHolder(view);
    }

    /**
     * Binds data from an AttackEvent object into the UI views of the ViewHolder.
     */
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        // Get the specific AttackEvent object for this row position
        AttackEvent event = events.get(position);

        // Set the severity badge label (LOW, MEDIUM, HIGH, CRITICAL)
        holder.badgeText.setText(event.getSeverity().getLabel().toUpperCase(Locale.ROOT));
        // Retrieve the theme color (green, orange, red) matching this severity
        int color = getSeverityColor(holder.itemView, event.getSeverity());
        // Tint the rounded pill background with the severity color
        holder.badgeText.setBackgroundTintList(ColorStateList.valueOf(color));

        // Display the attacker's IP address
        holder.ipText.setText(event.getIp());
        // Display credentials in "username / password" format
        holder.credentialsText.setText(event.getUsername() + " / " + event.getPassword());
        // Format timestamp milliseconds into human-readable HH:mm:ss clock time
        holder.timeText.setText(timeFormat.format(new Date(event.getTimestamp())));
        // Display which detection rule matched this attack
        holder.ruleText.setText(event.getRuleName());

        // Prepare entrance animation: start fully transparent (invisible)
        holder.itemView.setAlpha(0f);
        // Push card down by 40 pixels initially
        holder.itemView.setTranslationY(40f);
        // Animate card smoothly sliding up to position 0 and fading in to alpha 1
        holder.itemView.animate()
                .alpha(1f) // Fade in
                .translationY(0f) // Slide up to resting position
                .setDuration(280) // 280 millisecond duration
                .setInterpolator(new DecelerateInterpolator()) // Smooth deceleration
                .start(); // Launch animation

        // Set click listener on the card view
        holder.itemView.setOnClickListener(v -> {
            // Check if listener was provided
            if (clickListener != null) {
                // Forward the clicked row position to the listener
                clickListener.onItemClick(position);
            }
        });
    }

    /**
     * Returns the total count of items in the list.
     */
    @Override
    public int getItemCount() {
        // Return number of elements in the events list
        return events.size();
    }

    /**
     * Maps each Severity enum constant to its corresponding XML color resource.
     */
    private int getSeverityColor(View view, Severity severity) {
        // Variable to hold the chosen color resource ID
        int colorRes;
        // Switch on the threat severity
        switch (severity) {
            case MEDIUM:   // Amber warning for medium threat
                colorRes = R.color.warning;
                break;
            case HIGH:     // Orange for high threat
                colorRes = R.color.high;
                break;
            case CRITICAL: // Crimson red for critical attacks
                colorRes = R.color.danger;
                break;
            default:       // Cyber emerald for low/normal
                colorRes = R.color.accent;
                break;
        }
        // Resolve the color ID into an actual integer ARGB color value
        return ContextCompat.getColor(view.getContext(), colorRes);
    }

    /**
     * ViewHolder caches direct view references to eliminate repetitive findViewById calls.
     */
    public static class ViewHolder extends RecyclerView.ViewHolder {
        // TextView for the colored severity badge
        final TextView badgeText;
        // TextView for the attacker IP address
        final TextView ipText;
        // TextView for the attempted username and password
        final TextView credentialsText;
        // TextView for the attack time
        final TextView timeText;
        // TextView for the detection rule name
        final TextView ruleText;

        public ViewHolder(@NonNull View itemView) {
            // Pass the root item view to the parent ViewHolder constructor
            super(itemView);
            // Cache reference to badge TextView
            badgeText = itemView.findViewById(R.id.badge_text);
            // Cache reference to IP TextView
            ipText = itemView.findViewById(R.id.ip_text);
            // Cache reference to credentials TextView
            credentialsText = itemView.findViewById(R.id.credentials_text);
            // Cache reference to time TextView
            timeText = itemView.findViewById(R.id.time_text);
            // Cache reference to rule name TextView
            ruleText = itemView.findViewById(R.id.rule_text);
        }
    }
}
