package com.thunderlock.pockethoneypot;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;

/**
 * =============================================================================
 * RULESACTIVITY.JAVA - Dynamic Polymorphic Detection Rules Inspector
 * =============================================================================
 *
 * CONCEPT:
 * Dynamically builds cards for all rules registered in AttackStore.getRules(),
 * demonstrating runtime polymorphism and dynamic UI generation.
 */
public class RulesActivity extends AppCompatActivity {

    // Called when the activity is first created
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Call parent onCreate method
        super.onCreate(savedInstanceState);
        // Load the activity_rules.xml layout
        setContentView(R.layout.activity_rules);

        // Find the top toolbar view
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        // Set back button click listener to close activity
        toolbar.setNavigationOnClickListener(v -> finish());

        // Find the vertical LinearLayout container for cards
        LinearLayout container = findViewById(R.id.rules_container);
        // Dynamically build and add rule cards to container
        addRuleCards(container);
        // Add educational card explaining scoring algorithm
        addScoringCard(container);
    }

    /**
     * Iterates over all detection rules polymorphically and renders a card for each.
     */
    private void addRuleCards(LinearLayout container) {
        // Retrieve abstract DetectionRule[] array from AttackStore (Polymorphic array)
        DetectionRule[] rules = AttackStore.getInstance().getRules();

        // Loop through each detection rule
        for (int i = 0; i < rules.length; i++) {
            // Get current rule object
            DetectionRule rule = rules[i];
            // Create a styled MaterialCardView
            MaterialCardView card = createCard();
            // Create vertical layout inside the card
            LinearLayout inner = createCardLayout();

            // 1. Create rule title TextView
            TextView nameText = new TextView(this);
            // Set title with rule name (polymorphically resolved via rule.getName())
            nameText.setText("🔥 " + rule.getName());
            // Set font size to 18sp
            nameText.setTextSize(18);
            // Make rule name bold
            nameText.setTypeface(null, android.graphics.Typeface.BOLD);
            // Set text color to primary theme color
            nameText.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            // Add name view to card inner layout
            inner.addView(nameText);

            // 2. Create threat severity badge TextView
            TextView badge = new TextView(this);
            // Set badge text to uppercase severity label
            badge.setText(rule.getSeverity().getLabel().toUpperCase(java.util.Locale.ROOT));
            // Set badge text size to 11sp
            badge.setTextSize(11);
            // Make badge text bold
            badge.setTypeface(null, android.graphics.Typeface.BOLD);
            // Set badge text color to dark background
            badge.setTextColor(ContextCompat.getColor(this, R.color.bg));
            // Apply rounded pill drawable background
            badge.setBackgroundResource(R.drawable.badge_background);
            // Tint pill background with matching severity color
            badge.setBackgroundTintList(ColorStateList.valueOf(getSeverityColor(rule.getSeverity())));
            // Set horizontal and vertical padding inside badge
            badge.setPadding(28, 8, 28, 8);

            // Create layout parameters for badge view
            LinearLayout.LayoutParams badgeParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            // Set top margin above badge
            badgeParams.topMargin = 12;
            // Set bottom margin below badge
            badgeParams.bottomMargin = 10;
            // Add badge to card inner layout with params
            inner.addView(badge, badgeParams);

            // 3. Create educational rule description TextView
            TextView descText = new TextView(this);
            // Set description text (polymorphically resolved via rule.getDescription())
            descText.setText(rule.getDescription());
            // Set font size to 14sp
            descText.setTextSize(14);
            // Set line spacing for readability
            descText.setLineSpacing(6, 1.0f);
            // Set secondary text color
            descText.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            // Add description to card inner layout
            inner.addView(descText);

            // Add inner layout inside the card
            card.addView(inner);
            // Add the completed card to the screen container
            container.addView(card);
        }
    }

    /**
     * Renders the educational card explaining the highest-severity-wins scoring model.
     */
    private void addScoringCard(LinearLayout container) {
        // Create styled card
        MaterialCardView card = createCard();
        // Create inner card layout
        LinearLayout inner = createCardLayout();

        // Create card title TextView
        TextView title = new TextView(this);
        // Set title text
        title.setText("ℹ️ How Scoring Works");
        // Set font size to 18sp
        title.setTextSize(18);
        // Make title bold
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        // Set primary text color
        title.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        // Add title to inner layout
        inner.addView(title);

        // Create explanation TextView
        TextView desc = new TextView(this);
        // Set explanation text
        desc.setText("Every incoming attack event is evaluated against all detection rules simultaneously. "
                + "Each matching rule proposes a severity level. The highest severity wins and is attached "
                + "to the event. If no rule matches, the event is marked as LOW severity by default.");
        // Set font size to 14sp
        desc.setTextSize(14);
        // Set line spacing
        desc.setLineSpacing(6, 1.0f);
        // Set secondary text color
        desc.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

        // Create layout parameters for description
        LinearLayout.LayoutParams descParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        // Set top margin
        descParams.topMargin = 12;
        // Add description with params
        inner.addView(desc, descParams);

        // Add inner layout to card
        card.addView(inner);
        // Add card to container
        container.addView(card);
    }

    /**
     * Helper to construct a styled MaterialCardView programmatically.
     */
    private MaterialCardView createCard() {
        // Instantiate MaterialCardView
        MaterialCardView card = new MaterialCardView(this);
        // Set match_parent width and wrap_content height
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        // Add 24px bottom margin between cards
        params.bottomMargin = 24;
        // Apply parameters to card
        card.setLayoutParams(params);
        // Set dark card surface background color
        card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card));
        // Set rounded corner radius (~14dp)
        card.setRadius(42);
        // Set elevation shadow
        card.setCardElevation(4);
        // Set border stroke color
        card.setStrokeColor(ContextCompat.getColor(this, R.color.stroke));
        // Set border stroke width (1dp)
        card.setStrokeWidth(3);
        // Return styled card
        return card;
    }

    /**
     * Helper to construct a padded vertical layout for inside each card.
     */
    private LinearLayout createCardLayout() {
        // Instantiate LinearLayout
        LinearLayout layout = new LinearLayout(this);
        // Set vertical orientation
        layout.setOrientation(LinearLayout.VERTICAL);
        // Set padding (~16dp on all sides)
        layout.setPadding(48, 48, 48, 48);
        // Return layout
        return layout;
    }

    /**
     * Resolves the theme color for each severity level.
     */
    private int getSeverityColor(Severity severity) {
        // Color resource variable
        int colorRes;
        // Select color based on severity
        switch (severity) {
            case MEDIUM:   colorRes = R.color.warning; break; // Amber
            case HIGH:     colorRes = R.color.high; break;    // Orange
            case CRITICAL: colorRes = R.color.danger; break;  // Red
            default:       colorRes = R.color.accent; break;  // Emerald
        }
        // Return resolved integer color
        return ContextCompat.getColor(this, colorRes);
    }
}
