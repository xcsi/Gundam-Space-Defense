package com.example.gundam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * Slowly drifting stars behind the menus. Three layers move at different
 * speeds, which gives a simple parallax "flying through space" effect.
 */
public class StarfieldView extends View {

    private static final int STAR_COUNT = 90;

    private final float[] starX = new float[STAR_COUNT];
    private final float[] starY = new float[STAR_COUNT];
    private final int[] starLayer = new int[STAR_COUNT];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random(7);
    private final float density;
    private long lastFrameNanos;
    private boolean running;

    public StarfieldView(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        for (int i = 0; i < STAR_COUNT; i++) {
            starX[i] = random.nextFloat() * w;
            starY[i] = random.nextFloat() * h;
            starLayer[i] = i % 3;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        running = true;
        lastFrameNanos = 0;
        postInvalidateOnAnimation();
    }

    @Override
    protected void onDetachedFromWindow() {
        running = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0 : Math.min(0.05f, (now - lastFrameNanos) / 1e9f);
        lastFrameNanos = now;
        int height = getHeight();
        for (int i = 0; i < STAR_COUNT; i++) {
            int layer = starLayer[i];
            starY[i] += (12 + layer * 22) * density * dt;
            if (starY[i] > height) {
                starY[i] = 0;
                starX[i] = random.nextFloat() * getWidth();
            }
            paint.setColor(layer == 2 ? 0xFFE8F1FF : layer == 1 ? 0xAA9FC4FF : 0x667A8FC0);
            canvas.drawCircle(starX[i], starY[i], (0.7f + layer * 0.6f) * density, paint);
        }
        if (running && isShown()) {
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        if (visibility == VISIBLE && running) {
            lastFrameNanos = 0;
            postInvalidateOnAnimation();
        }
    }
}
