package com.thunderlock.pockethoneypot;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * =============================================================================
 * HONEYPOTSERVER.JAVA - Embedded Non-Root Low-Interaction Network Decoy Server
 * =============================================================================
 *
 * CONCEPT:
 * Listens on port 2222, emulates a fake Ubuntu Linux login and restricted shell,
 * and passes trapped connections to AttackStore as REAL events.
 */
public class HoneypotServer {

    // Default unprivileged port (ports < 1024 require root; 2222 works without root)
    private static final int DEFAULT_PORT = 2222;

    // Safety limits to prevent Denial of Service (DoS) attacks on mobile memory
    private static final int MAX_COMMANDS = 3;          // Read at most 3 commands per session
    private static final int INITIAL_TIMEOUT_MS = 120000; // 2 minutes for human typing username & password
    private static final int SHELL_TIMEOUT_MS = 3000;    // 3 seconds between shell commands
    private static final int MAX_LINE_LENGTH = 200;     // Truncate long lines to 200 chars

    // Port to listen on (2222)
    private final int port;
    // Callback interface reference for UI status notifications
    private volatile StatusCallback callback;
    // Active ServerSocket object
    private ServerSocket serverSocket;

    // Volatile flag ensuring thread visibility for running state
    private volatile boolean running;

    /**
     * Callback interface to notify DashboardActivity when status changes.
     */
    public interface StatusCallback {
        // Called when server status changes (e.g. "Listening on port 2222")
        void onStatusChanged(String text);
    }

    /**
     * Constructor: Configures the listening port and status callback.
     */
    public HoneypotServer(int port, StatusCallback cb) {
        // Use requested port if >= 1024, otherwise fallback to DEFAULT_PORT 2222
        this.port = (port >= 1024) ? port : DEFAULT_PORT;
        // Save the callback reference
        this.callback = cb;
    }

    /**
     * Updates the status callback reference.
     */
    public void setCallback(StatusCallback cb) {
        // Re-assign callback reference
        this.callback = cb;
    }

    // Helper to notify the callback safely if not null
    private void notifyStatus(String text) {
        // Get local copy of callback
        StatusCallback cb = this.callback;
        // Check if callback is registered
        if (cb != null) {
            // Send status message to listener
            cb.onStatusChanged(text);
        }
    }

    /**
     * Starts the honeypot listener on a background Thread.
     */
    public synchronized void start() {
        // If already running and socket is valid, notify and return
        if (running && serverSocket != null && !serverSocket.isClosed()) {
            notifyStatus("Listening on port " + port);
            return;
        }
        // Set running flag to true
        running = true;

        // Spawn a background thread to manage ServerSocket lifecycle
        new Thread(() -> {
            try {
                // Close existing socket if still open
                if (serverSocket != null && !serverSocket.isClosed()) {
                    try { serverSocket.close(); } catch (Exception ignored) { }
                }
                // Instantiate new ServerSocket
                serverSocket = new ServerSocket();
                // Allow immediate port reuse on app restart
                serverSocket.setReuseAddress(true);
                // Bind socket to port 2222
                serverSocket.bind(new java.net.InetSocketAddress(port));
                // Notify UI that server is listening
                notifyStatus("Listening on port " + port);

                // Main connection accept loop while running is true
                while (running) {
                    try {
                        // Blocks until an external client connects via TCP
                        Socket client = serverSocket.accept();
                        // Dispatch client connection to a dedicated worker Thread
                        new Thread(() -> handleClient(client)).start();
                    } catch (Exception e) {
                        // If error occurred while running, report error message
                        if (running) {
                            notifyStatus("Error: " + e.getMessage());
                        }
                    }
                }
            } catch (Exception e) {
                // Set running flag to false on fatal socket error
                running = false;
                // Report error message
                notifyStatus("Error: " + e.getMessage());
            } finally {
                // Ensure running flag is false
                running = false;
                // Notify UI that server has stopped
                notifyStatus("Stopped");
            }
        }).start(); // Start background thread
    }

    /**
     * Handles an individual client connection session:
     * Emulates Ubuntu login banner, shell prompt, and records credentials.
     */
    private void handleClient(Socket client) {
        // Default username placeholder
        String username = "(none)";
        // Default password placeholder
        String password = "(none)";
        // Buffer to accumulate commands entered
        StringBuilder commands = new StringBuilder();
        // Default IP placeholder
        String ip = "127.0.0.1";
        // Flag tracking if any interaction occurred
        boolean hasInteracted = false;

        try {
            // Extract remote IP address from client socket
            if (client.getInetAddress() != null) {
                ip = client.getInetAddress().getHostAddress();
            }
            // Set 2-minute socket timeout so human typing during demos has plenty of time
            client.setSoTimeout(INITIAL_TIMEOUT_MS);

            // Create PrintWriter to send text back to the attacker
            PrintWriter out = new PrintWriter(client.getOutputStream(), true);
            // Create BufferedReader to read text sent by the attacker
            BufferedReader in = new BufferedReader(new InputStreamReader(client.getInputStream()));

            // Step 1: Send fake Ubuntu banner and prompt for username
            out.print("Ubuntu 22.04.3 LTS\r\nlogin: ");
            // Flush output buffer immediately
            out.flush();
            // Read username line from attacker
            String user = readLine(in);
            // Check if attacker sent username
            if (user != null) {
                // Save sanitized username
                username = user.trim().isEmpty() ? "(empty)" : user.trim();
                // Mark interaction as true
                hasInteracted = true;

                // Step 2: Prompt for password
                out.print("Password: ");
                // Flush prompt immediately
                out.flush();
                // Read password line from attacker
                String pass = readLine(in);
                // Check if attacker sent password
                if (pass != null) {
                    // Save sanitized password
                    password = pass.trim().isEmpty() ? "(empty)" : pass.trim();

                    // Step 3: Present fake bash root shell prompt
                    out.print("Welcome to Ubuntu 22.04.3 LTS\r\nroot@server:~# ");
                    // Flush shell prompt immediately
                    out.flush();

                    // Loop to accept up to MAX_COMMANDS (3)
                    for (int i = 0; i < MAX_COMMANDS; i++) {
                        // After first command, reduce timeout to 3 seconds
                        if (i > 0) {
                            client.setSoTimeout(SHELL_TIMEOUT_MS);
                        }
                        // Read command line from attacker
                        String cmd = readLine(in);
                        // Break loop if connection closed
                        if (cmd == null) break;
                        // Trim whitespace
                        cmd = cmd.trim();
                        // Skip empty lines
                        if (cmd.isEmpty()) continue;
                        // Append semicolon separator if multiple commands
                        if (commands.length() > 0) commands.append(" ; ");
                        // Append command to string
                        commands.append(cmd);

                        // Fake response: pretend command is unrecognized
                        out.print("bash: " + cmd + ": command not found\r\nroot@server:~# ");
                        // Flush fake command response
                        out.flush();
                    }
                }
            } else {
                // Attacker opened connection (port scan probe) but disconnected before typing
                hasInteracted = true;
                // Tag username as port scan probe
                username = "(scan/probe)";
            }
        } catch (Exception ignored) {
            // Expected on disconnects or socket timeouts
        } finally {
            // If any interaction occurred, log the forensic event
            if (hasInteracted) {
                // Step 4: Bundle into an AttackEvent tagged 'REAL'
                AttackEvent event = new AttackEvent(ip, username, password, commands.toString(), "REAL");
                // Hand event to AttackStore detection pipeline
                AttackStore.getInstance().addEvent(event);
            }
            // Always close client socket to prevent resource leaks
            try { client.close(); } catch (Exception ignored) { }
        }
    }

    /**
     * Reads a line safely with length capping to prevent buffer overflow attacks.
     */
    private String readLine(BufferedReader in) {
        try {
            // Read one line from input stream
            String line = in.readLine();
            // Return null if end of stream reached
            if (line == null) return null;
            // Trim to MAX_LINE_LENGTH (200 characters) if too long
            if (line.length() > MAX_LINE_LENGTH) {
                line = line.substring(0, MAX_LINE_LENGTH);
            }
            // Return safe line
            return line;
        } catch (Exception e) {
            // Return null on I/O exception
            return null;
        }
    }

    /**
     * Stops the server and closes the ServerSocket.
     */
    public synchronized void stop() {
        // Set running flag to false
        running = false;
        try {
            // Close ServerSocket if initialized
            if (serverSocket != null) {
                serverSocket.close();
                serverSocket = null;
            }
        } catch (Exception ignored) { }
        // Notify UI that server is stopped
        notifyStatus("Stopped");
    }

    /**
     * Checks if the server is currently running and the socket is bound.
     */
    public boolean isRunning() {
        // Return true only if running flag is true and socket is valid and not closed
        return running && serverSocket != null && !serverSocket.isClosed();
    }
}
