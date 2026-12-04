package com.thunderlock.pockethoneypot;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;

/**
 * =============================================================================
 * FEEDACTIVITY.JAVA - Real-Time Live Attack Stream Screen
 * =============================================================================
 *
 * CONCEPT:
 * Displays incoming attack events in a scrolling list (newest first).
 * Tapping any event opens DetailActivity to inspect forensics.
 */
public class FeedActivity extends AppCompatActivity {

    // Reference to the RecyclerView that displays the list of cards
    private RecyclerView recyclerView;
    // Reference to the placeholder layout shown when there are 0 attacks
    private View emptyLayout;
    // Reference to the custom AttackAdapter connecting data to the views
    private AttackAdapter adapter;

    // Called when the activity is first created
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Call superclass onCreate to restore any previous activity state
        super.onCreate(savedInstanceState);
        // Set the layout resource to activity_feed.xml
        setContentView(R.layout.activity_feed);

        // Find the top toolbar view by its ID
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        // Set back button click listener to close this activity and return
        toolbar.setNavigationOnClickListener(v -> finish());

        // Find the RecyclerView component by its ID
        recyclerView = findViewById(R.id.recycler_view);
        // Find the empty radar placeholder component by its ID
        emptyLayout = findViewById(R.id.empty_layout);

        // Instantiate a new AttackAdapter
        adapter = new AttackAdapter();
        // Configure RecyclerView to display items vertically in a linear column
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        // Attach the adapter to the RecyclerView
        recyclerView.setAdapter(adapter);

        // Set callback for when the user taps on any attack card
        adapter.setOnItemClickListener(position -> {
            // Get a copy of the current attack events list
            List<AttackEvent> events = AttackStore.getInstance().getEventsCopy();
            // Calculate original store index because adapter reverses list order (newest first)
            int storeIndex = events.size() - 1 - position;
            // Create an Intent to navigate to DetailActivity
            Intent intent = new Intent(this, DetailActivity.class);
            // Pass the selected event index as an Intent extra
            intent.putExtra("event_index", storeIndex);
            // Start DetailActivity
            startActivity(intent);
        });
    }

    /**
     * Refreshes the feed dataset from AttackStore and updates visibility.
     */
    private void refreshFeed() {
        // Fetch current snapshot of all attacks from AttackStore
        List<AttackEvent> events = AttackStore.getInstance().getEventsCopy();
        // Supply the new events list to the adapter
        adapter.setEvents(events);

        // Check if there are no recorded attacks
        if (events.isEmpty()) {
            // Show the empty radar state placeholder
            if (emptyLayout != null) emptyLayout.setVisibility(View.VISIBLE);
            // Hide the RecyclerView
            recyclerView.setVisibility(View.GONE);
        } else {
            // Hide the empty placeholder
            if (emptyLayout != null) emptyLayout.setVisibility(View.GONE);
            // Show the populated RecyclerView
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    // Called when the activity becomes visible to the user
    @Override
    protected void onStart() {
        // Call superclass onStart
        super.onStart();
        // Register this screen as a listener for new incoming attacks (Observer pattern)
        AttackStore.getInstance().setListener(e -> {
            // Forward update to UI thread because socket callbacks run on background threads
            runOnUiThread(this::refreshFeed);
        });
    }

    // Called when the activity starts interacting with the user
    @Override
    protected void onResume() {
        // Call superclass onResume
        super.onResume();
        // Refresh the feed in case new attacks were added while paused
        refreshFeed();
    }

    // Called when the activity is no longer visible
    @Override
    protected void onStop() {
        // Call superclass onStop
        super.onStop();
        // Unregister listener to prevent memory leaks
        AttackStore.getInstance().setListener(null);
    }
}
