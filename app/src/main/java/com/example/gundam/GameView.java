package com.example.gundam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.core.content.res.ResourcesCompat;

import com.example.gundam.game.GameBalance;
import com.example.gundam.game.GameEngine;

import java.util.Random;

/**
 * The Canvas that shows the game and receives touches.
 *
 * Screen fitting: one uniform scale maps world units to pixels, chosen so the
 * visible world is at least 480 x 800 units. The world then grows in
 * whichever direction the screen has extra room, so the game fills the whole
 * display with no black bars and no stretched sprites. On very wide screens
 * (tablets in landscape) play happens in a centred column at most 720 units wide.
 */
public class GameView extends View {

    /** Lets GameActivity react to the end of a round. */
    public interface Callback {
        void onRoundFinished(GameEngine engine);
    }

    private final Sprites sprites;
    private final GameRenderer renderer;
    private final HudRenderer hud;
    private final Random shakeRandom = new Random();

    private GameEngine engine;
    private Callback callback;
    private boolean running;
    private boolean finishReported;
    private long lastFrameNanos;
    private float time;

    // Screen fitting
    private float scale = 1f;
    private float columnOffsetPx;
    private float columnWidth = GameBalance.DESIGN_WIDTH;
    private float worldHeight = GameBalance.DESIGN_HEIGHT;
    private int topInsetPx;

    // Touch: relative dragging with one finger
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;
    private float lastTouchX;
    private float lastTouchY;
    private float sensitivity = 1f;

    // Feedback
    private float shakeTime;
    private float damageFlash;
    private boolean reducedEffects;

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        sprites = new Sprites(context);
        Typeface font = ResourcesCompat.getFont(context, R.font.kenvector_future);
        Paint scorePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scorePaint.setTypeface(font);
        renderer = new GameRenderer(sprites, scorePaint);
        hud = new HudRenderer(context, sprites, font);
        setFocusable(true);
    }

    public void setEngine(GameEngine engine, Callback callback) {
        this.engine = engine;
        this.callback = callback;
        finishReported = false;
        layoutWorld();
    }

    public void applySettings(GameSettings settings) {
        sensitivity = settings.getSensitivity();
        reducedEffects = settings.isReducedEffects();
        renderer.setReducedEffects(reducedEffects);
    }

    /** Space taken by a camera cut-out at the top, in pixels. */
    public void setTopInset(int pixels) {
        if (topInsetPx != pixels) {
            topInsetPx = pixels;
            layoutWorld();
        }
    }

    // ------------------------------------------------------------ the loop

    public void resume() {
        running = true;
        lastFrameNanos = 0;
        postInvalidateOnAnimation();
    }

    public void pause() {
        running = false;
        activePointerId = MotionEvent.INVALID_POINTER_ID;
        if (engine != null) {
            engine.setKeyboardDirection(0, 0);
        }
        invalidate();
    }

    public boolean isRunning() {
        return running;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float dt = frameTime();
        if (engine == null) {
            return;
        }
        if (running) {
            engine.update(dt);
            time += dt;
            shakeTime = Math.max(0, shakeTime - dt);
            damageFlash = Math.max(0, damageFlash - dt);
        }
        drawFrame(canvas, running ? dt : 0);
        if (running && engine.isGameOverFinished() && !finishReported) {
            finishReported = true;
            running = false;
            callback.onRoundFinished(engine);
            return;
        }
        if (running) {
            postInvalidateOnAnimation();
        }
    }

    private float frameTime() {
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0 ? 0 : (now - lastFrameNanos) / 1_000_000_000f;
        lastFrameNanos = now;
        return dt;
    }

    private void drawFrame(Canvas canvas, float dt) {
        canvas.save();
        canvas.scale(scale, scale);
        renderer.drawBackground(canvas, getWidth() / scale, getHeight() / scale, dt);
        canvas.restore();

        canvas.save();
        canvas.translate(columnOffsetPx, 0);
        canvas.scale(scale, scale);
        if (shakeTime > 0 && !reducedEffects) {
            canvas.translate((shakeRandom.nextFloat() - 0.5f) * 10f, (shakeRandom.nextFloat() - 0.5f) * 10f);
        }
        if (columnOffsetPx > 0) {
            renderer.drawColumnEdges(canvas, columnWidth, worldHeight);
        }
        renderer.drawWorld(canvas, engine, time);
        hud.draw(canvas, engine, columnWidth, topInsetPx / scale, time);
        canvas.restore();

        if (damageFlash > 0 && !reducedEffects) {
            canvas.drawColor((int) (damageFlash / 0.25f * 90) << 24 | 0xD83A2E);
        }
    }

    // ------------------------------------------------------- screen fitting

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        layoutWorld();
    }

    private void layoutWorld() {
        int width = getWidth();
        int height = getHeight();
        if (width == 0 || height == 0) {
            return;
        }
        scale = Math.min(width / GameBalance.DESIGN_WIDTH, height / GameBalance.DESIGN_HEIGHT);
        float worldWidth = width / scale;
        worldHeight = height / scale;
        columnWidth = Math.min(worldWidth, GameBalance.MAX_PLAY_WIDTH);
        columnOffsetPx = (worldWidth - columnWidth) / 2f * scale;
        sprites.prepareShips(scale);
        if (engine != null) {
            float hudBottom = topInsetPx / scale + HudRenderer.HUD_HEIGHT;
            engine.setWorldSize(columnWidth, worldHeight, hudBottom);
        }
        invalidate();
    }

    // --------------------------------------------------------------- input

    /**
     * Relative touch control: wherever the finger lands, the ship moves by the
     * same distance as the finger. The finger never has to cover the ship and
     * the ship never jumps to the touch point.
     */
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (engine == null || !running) {
            return true;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startTracking(event, 0);
                return true;
            case MotionEvent.ACTION_MOVE:
                trackMove(event);
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                int liftedIndex = event.getActionIndex();
                if (event.getPointerId(liftedIndex) == activePointerId) {
                    startTracking(event, liftedIndex == 0 ? 1 : 0);
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                performClick();
                return true;
            default:
                return true;
        }
    }

    private void startTracking(MotionEvent event, int pointerIndex) {
        activePointerId = event.getPointerId(pointerIndex);
        lastTouchX = event.getX(pointerIndex);
        lastTouchY = event.getY(pointerIndex);
    }

    private void trackMove(MotionEvent event) {
        int index = event.findPointerIndex(activePointerId);
        if (index < 0) {
            return;
        }
        float x = event.getX(index);
        float y = event.getY(index);
        engine.movePlayerBy((x - lastTouchX) / scale * sensitivity, (y - lastTouchY) / scale * sensitivity);
        lastTouchX = x;
        lastTouchY = y;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    // ------------------------------------------------------------ feedback

    public void showDamage() {
        shakeTime = 0.25f;
        damageFlash = 0.25f;
    }
}
