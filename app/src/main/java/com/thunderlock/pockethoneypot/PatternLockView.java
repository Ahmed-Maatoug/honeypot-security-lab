package com.thunderlock.pockethoneypot;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * =============================================================================
 * PATTERNLOCKVIEW.JAVA - Custom 3x3 Cyber Security Gesture Pattern Lock
 * =============================================================================
 *
 * CONCEPT:
 * Custom interactive View rendering a 3x3 matrix of dots on a Canvas.
 * Connects dots with a laser line in real time as the user drags their finger,
 * pulses hit dots, and sends pattern string to the listener on finger release.
 */
public class PatternLockView extends View {

    // Number of dots per row and column (3x3 grid)
    private static final int GRID_SIZE = 3;
    // List holding all 9 Dot objects with their canvas coordinates
    private final List<Dot> dots = new ArrayList<>();
    // List storing the IDs of dots currently connected by the gesture
    private final List<Integer> selectedDots = new ArrayList<>();

    // Paint for drawing normal dot center circles
    private Paint dotPaint;
    // Paint for drawing outer glowing halo rings
    private Paint dotRingPaint;
    // Paint for connecting laser line between selected dots
    private Paint linePaint;
    // Paint for the active laser trail following the user's finger
    private Paint laserTracePaint;

    // Current finger X position on screen
    private float currentX = 0f;
    // Current finger Y position on screen
    private float currentY = 0f;
    // Flag indicating if a drag gesture is currently active
    private boolean isDrawing = false;
    // Flag indicating if the view is in an error state (flashing red)
    private boolean isError = false;

    // Cyber emerald accent color
    private int accentColor = Color.parseColor("#00E5A8");
    // Neon crimson error color
    private int errorColor = Color.parseColor("#FF4D4D");
    // Normal dark dot stroke color
    private int dotNormalColor = Color.parseColor("#30363D");
    // Emerald translucent halo ring color
    private int ringGlowColor = Color.parseColor("#3300E5A8");

    // Listener reference to notify when a pattern gesture is completed
    private OnPatternListener listener;

    /**
     * Interface callback for pattern lock interactions.
     */
    public interface OnPatternListener {
        // Called when user touches the first dot
        void onPatternStarted();
        // Called when user releases finger, delivering the pattern string (e.g. "0-1-2")
        void onPatternComplete(String pattern);
    }

    // Constructor for programmatic creation in Java
    public PatternLockView(Context context) {
        super(context);
        init();
    }

    // Constructor for XML inflation
    public PatternLockView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    // Constructor for XML inflation with style attribute
    public PatternLockView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    /**
     * Initializes all Paint drawing objects.
     */
    private void init() {
        // Configure center dot Paint
        dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotPaint.setStyle(Paint.Style.FILL);

        // Configure outer ring Paint
        dotRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dotRingPaint.setStyle(Paint.Style.STROKE);
        dotRingPaint.setStrokeWidth(6f);

        // Configure connecting laser line Paint
        linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeWidth(12f);

        // Configure leading laser trail Paint
        laserTracePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        laserTracePaint.setStyle(Paint.Style.STROKE);
        laserTracePaint.setStrokeCap(Paint.Cap.ROUND);
        laserTracePaint.setStrokeWidth(8f);
    }

    // Registers the gesture completion listener
    public void setOnPatternListener(OnPatternListener listener) {
        this.listener = listener;
    }

    // Ensures the view maintains a square 1:1 aspect ratio
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // Get available width
        int width = MeasureSpec.getSize(widthMeasureSpec);
        // Get available height
        int height = MeasureSpec.getSize(heightMeasureSpec);
        // Use minimum of width and height to form a perfect square
        int size = Math.min(width, height);
        // Set measured dimensions
        setMeasuredDimension(size, size);
    }

    // Called when the view size changes or on initial layout
    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // Calculate dot matrix coordinates based on new size
        calculateDotPositions(w, h);
    }

    /**
     * Calculates the coordinate positions of all 9 dots inside the square canvas.
     */
    private void calculateDotPositions(int width, int height) {
        // Clear old coordinates
        dots.clear();
        // Cell width is 1/3 of total width
        float cellWidth = (float) width / GRID_SIZE;
        // Cell height is 1/3 of total height
        float cellHeight = (float) height / GRID_SIZE;
        // Dot base radius is proportional to cell size
        float radius = Math.min(cellWidth, cellHeight) * 0.12f;

        // Loop over rows (0, 1, 2)
        for (int row = 0; row < GRID_SIZE; row++) {
            // Loop over columns (0, 1, 2)
            for (int col = 0; col < GRID_SIZE; col++) {
                // Calculate center X of this cell
                float cx = col * cellWidth + cellWidth / 2f;
                // Calculate center Y of this cell
                float cy = row * cellHeight + cellHeight / 2f;
                // Add dot object (ID 0 to 8) to list
                dots.add(new Dot(row * GRID_SIZE + col, cx, cy, radius));
            }
        }
    }

    // Renders the dots and laser lines on the Canvas
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // Pick color: crimson if error, emerald if normal
        int activeColor = isError ? errorColor : accentColor;
        linePaint.setColor(activeColor);
        laserTracePaint.setColor(isError ? errorColor : Color.parseColor("#8000E5A8"));

        // 1. Draw connecting laser lines between already-selected dots
        for (int i = 0; i < selectedDots.size() - 1; i++) {
            // Start dot
            Dot d1 = dots.get(selectedDots.get(i));
            // End dot
            Dot d2 = dots.get(selectedDots.get(i + 1));
            // Draw line connecting the two dots
            canvas.drawLine(d1.x, d1.y, d2.x, d2.y, linePaint);
        }

        // 2. Draw live laser line from last touched dot to finger position
        if (isDrawing && !selectedDots.isEmpty()) {
            // Get last connected dot
            Dot last = dots.get(selectedDots.get(selectedDots.size() - 1));
            // Draw line to current touch coordinates
            canvas.drawLine(last.x, last.y, currentX, currentY, laserTracePaint);
        }

        // 3. Draw all 9 dots
        for (int i = 0; i < dots.size(); i++) {
            // Get dot object
            Dot dot = dots.get(i);
            // Check if this dot is part of the pattern
            boolean isSelected = selectedDots.contains(dot.id);

            if (isSelected) {
                // Draw outer glowing halo
                dotRingPaint.setColor(isError ? Color.parseColor("#44FF4D4D") : ringGlowColor);
                canvas.drawCircle(dot.x, dot.y, dot.radius * 2.2f, dotRingPaint);

                // Draw outer border ring
                dotRingPaint.setColor(activeColor);
                canvas.drawCircle(dot.x, dot.y, dot.radius * 1.5f, dotRingPaint);

                // Draw solid center node
                dotPaint.setColor(activeColor);
                canvas.drawCircle(dot.x, dot.y, dot.radius, dotPaint);
            } else {
                // Inactive normal dot: small dark node
                dotPaint.setColor(dotNormalColor);
                canvas.drawCircle(dot.x, dot.y, dot.radius * 0.7f, dotPaint);
            }
        }
    }

    // Handles user touch events (drag, move, release)
    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Ignore touches if view is disabled
        if (!isEnabled()) return false;

        // Update touch X and Y coordinates
        currentX = event.getX();
        currentY = event.getY();

        // Handle specific touch action
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN: // Finger touched down
                resetPattern(); // Clear previous pattern
                isDrawing = true; // Set drawing flag
                if (listener != null) listener.onPatternStarted(); // Notify listener
                checkHit(currentX, currentY); // Check if touched a dot
                invalidate(); // Request redraw
                return true;

            case MotionEvent.ACTION_MOVE: // Finger dragging across screen
                if (isDrawing) {
                    checkHit(currentX, currentY); // Check if hit any dots along drag path
                    invalidate(); // Request redraw to update laser trail
                }
                return true;

            case MotionEvent.ACTION_UP: // Finger lifted
            case MotionEvent.ACTION_CANCEL:
                isDrawing = false; // Stop drawing
                invalidate(); // Redraw
                // Check if user connected at least 2 dots
                if (selectedDots.size() >= 2) {
                    if (listener != null) {
                        // Pass completed pattern string to listener
                        listener.onPatternComplete(buildPatternString());
                    }
                } else {
                    // Pattern too short: reset
                    resetPattern();
                }
                return true;
        }

        return super.onTouchEvent(event);
    }

    /**
     * Checks if current touch position collides with any dot hitbox using Euclidean distance.
     */
    private void checkHit(float x, float y) {
        // Loop through all 9 dots
        for (Dot dot : dots) {
            // Check only unselected dots
            if (!selectedDots.contains(dot.id)) {
                // Calculate horizontal delta
                float dx = x - dot.x;
                // Calculate vertical delta
                float dy = y - dot.y;
                // Euclidean distance formula: sqrt(dx^2 + dy^2)
                float distance = (float) Math.sqrt(dx * dx + dy * dy);
                // Hit threshold: 2.5 times dot radius for fluid gesturing
                if (distance < dot.radius * 2.5f) {
                    // Add dot ID to selected dots list
                    selectedDots.add(dot.id);
                    // Animate pulsing hit effect
                    animateDotHit(dot);
                    break;
                }
            }
        }
    }

    /**
     * Animates expanding pulse halo when a dot is touched.
     */
    private void animateDotHit(Dot dot) {
        // Base radius
        float original = dot.baseRadius;
        // Create value animator expanding from 1.0x to 1.6x and back to 1.0x
        ValueAnimator anim = ValueAnimator.ofFloat(original, original * 1.6f, original);
        // 200 millisecond duration
        anim.setDuration(200);
        // Update radius on each animation frame
        anim.addUpdateListener(a -> {
            dot.radius = (float) a.getAnimatedValue();
            invalidate(); // Redraw view
        });
        // Start animation
        anim.start();
    }

    /**
     * Converts the list of selected dot IDs into a hyphen-separated string (e.g. "0-1-2-5").
     */
    private String buildPatternString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < selectedDots.size(); i++) {
            if (i > 0) sb.append("-");
            sb.append(selectedDots.get(i));
        }
        return sb.toString();
    }

    /**
     * Triggers crimson error flash when invalid pattern is entered.
     */
    public void showError() {
        isError = true;
        invalidate(); // Redraw in red
        // Reset back to normal after 800 milliseconds
        postDelayed(this::resetPattern, 800);
    }

    /**
     * Clears all selected dots and resets to resting state.
     */
    public void resetPattern() {
        isError = false;
        isDrawing = false;
        selectedDots.clear();
        invalidate();
    }

    /**
     * Dot model holding position coordinates and radius.
     */
    private static class Dot {
        final int id; // Dot ID (0 to 8)
        final float x; // Center X coordinate
        final float y; // Center Y coordinate
        final float baseRadius; // Resting radius
        float radius; // Current animated radius

        Dot(int id, float x, float y, float radius) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.baseRadius = radius;
            this.radius = radius;
        }
    }
}
