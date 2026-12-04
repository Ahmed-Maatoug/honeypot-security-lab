package com.thunderlock.pockethoneypot;

import android.app.Application;

/**
 * =============================================================================
 * POCKETHONEYPOTAPP.JAVA - Global Application Lifecycle & Decoy Daemon Initiator
 * =============================================================================
 *
 * CONCEPT:
 * Starts the HoneypotServer on port 2222 in the background as soon as the app process starts.
 */
public class PocketHoneypotApp extends Application {

    // Called once when the Android application process is first created
    @Override
    public void onCreate() {
        // Always invoke the parent Application onCreate method
        super.onCreate();

        // Create the decoy server instance listening on port 2222
        HoneypotServer server = new HoneypotServer(2222, null);
        // Start listening for TCP connections on a background thread
        server.start();
        // Register the server instance in AttackStore so all screens can access it
        AttackStore.getInstance().setServer(server);
    }
}
