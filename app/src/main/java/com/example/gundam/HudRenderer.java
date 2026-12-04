package com.example.gundam;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;

import com.example.gundam.game.Boss;
import com.example.gundam.game.GameBalance;
import com.example.gundam.game.GameEngine;
import com.example.gundam.game.Player;
import com.example.gundam.game.WaveDirector;

/**
 * Draws the heads-up display: score, level and wave, hull, power-up timers,
 * combo, the boss health bar and the large centre banners.
 * The HUD stays in a thin band at the top so it never covers the player.
 */
public class HudRenderer {

    /** Height of the HUD band in world units, not counting the camera cut-out. */
    public static final float HUD_HEIGHT = 104f;

    private final Context context;
    private final Sprites sprites;
    private final Paint display = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shape = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();

    public HudRenderer(Context context, Sprites sprites, Typeface displayFont) {
        this.context = context;
        this.sprites = sprites;
        display.setTypeface(displayFont);
        body.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    }

    /** top = space reserved for the camera cut-out, in world units. */
    public void draw(Canvas canvas, GameEngine engine, float width, float top, float time) {
        drawTopBar(canvas, engine, width, top);
        drawHull(canvas, engine.getPlayer(), top);
        drawPowerTimers(canvas, engine.getPlayer(), engine.getDifficulty(), width, top);
        if (engine.getCombo() >= 3) {
            drawCombo(canvas, engine, width, top);
        }
        Boss boss = engine.findBoss();
        if (boss != null && boss.hasArrived()) {
            drawBossBar(canvas, boss, width, top);
        }
        drawBanners(canvas, engine, width, time);
    }

    private void drawTopBar(Canvas canvas, GameEngine engine, float width, float top) {
        shape.setColor(0xB3070B1A);
        canvas.drawRect(0, 0, width, top + HUD_HEIGHT - 8f, shape);
        shape.setColor(0x6636BBF5);
        canvas.drawRect(0, top + HUD_HEIGHT - 10f, width, top + HUD_HEIGHT - 8f, shape);

        text(canvas, context.getString(R.string.hud_score), 18f, top + 26f, 12f, 0xFFA7B6D6, Paint.Align.LEFT);
        text(canvas, String.valueOf(engine.getScore()), 18f, top + 58f, 26f, 0xFFF2F6FF, Paint.Align.LEFT);

        WaveDirector director = engine.getDirector();
        float centre = width / 2f;
        text(canvas, context.getString(R.string.hud_level, engine.getLevel()), centre, top + 30f, 18f, 0xFFFFC23D, Paint.Align.CENTER);
        String wave = context.getString(R.string.hud_wave, director.getWaveNumber(), director.getWaveCount());
        bodyText(canvas, wave + " · " + GameBalance.difficultyName(engine.getDifficulty()), centre, top + 54f, 13f, 0xFFA7B6D6);
    }

    private void drawHull(Canvas canvas, Player player, float top) {
        float iconWidth = 24f;
        for (int i = 0; i < player.maxHealth; i++) {
            float x = 18f + i * (iconWidth + 6f);
            float height = Sprites.heightFor(sprites.life, iconWidth);
            rect.set(x, top + 70f, x + iconWidth, top + 70f + height);
            shape.setAlpha(i < player.health ? 255 : 55);
            canvas.drawBitmap(sprites.life, null, rect, shape);
        }
        shape.setAlpha(255);
    }

    /** Shield and rapid-fire bars under the pause button, so the player sees the time left. */
    private void drawPowerTimers(Canvas canvas, Player player, int difficulty, float width, float top) {
        float barWidth = 96f;
        float x = width - barWidth - 16f;
        float y = top + 70f;
        if (player.hasShield()) {
            float fraction = player.shieldTime / GameBalance.SHIELD_TIME[difficulty];
            drawTimer(canvas, context.getString(R.string.hud_shield), x, y, barWidth, fraction, 0xFF36BBF5);
            y += 16f;
        }
        if (player.isRapidFire()) {
            float fraction = player.rapidFireTime / GameBalance.RAPID_TIME[difficulty];
            drawTimer(canvas, context.getString(R.string.hud_rapid), x, y, barWidth, fraction, 0xFFFFC23D);
        }
    }

    private void drawTimer(Canvas canvas, String label, float x, float y, float width, float fraction, int color) {
        // Label on the left of the bar, bar fills from left to right.
        body.setTextSize(10f);
        body.setColor(color);
        body.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(label, x + 20f, y + 8f, body);
        rect.set(x + 28f, y + 1f, x + width, y + 9f);
        shape.setColor(0x66FFFFFF);
        canvas.drawRoundRect(rect, 4f, 4f, shape);
        rect.right = rect.left + (width - 28f) * fraction;
        shape.setColor(color);
        canvas.drawRoundRect(rect, 4f, 4f, shape);
    }

    private void drawCombo(Canvas canvas, GameEngine engine, float width, float top) {
        String combo = context.getString(R.string.hud_combo, engine.getComboMultiplier());
        text(canvas, combo, width / 2f, top + HUD_HEIGHT + 22f, 16f, 0xFFFFC23D, Paint.Align.CENTER);
    }

    private void drawBossBar(Canvas canvas, Boss boss, float width, float top) {
        float y = top + HUD_HEIGHT + 34f;
        float barWidth = Math.min(320f, width - 60f);
        float left = (width - barWidth) / 2f;
        bodyText(canvas, context.getString(R.string.hud_boss), width / 2f, y - 6f, 11f, 0xFFEF5A47);
        rect.set(left, y, left + barWidth, y + 9f);
        shape.setColor(0x99050914);
        canvas.drawRoundRect(rect, 4f, 4f, shape);
        rect.right = left + barWidth * Math.max(0, boss.health) / (float) boss.maxHealth;
        shape.setColor(0xFFEF5A47);
        canvas.drawRoundRect(rect, 4f, 4f, shape);
    }

    // ------------------------------------------------------------- banners

    private void drawBanners(Canvas canvas, GameEngine engine, float width, float time) {
        float centreX = width / 2f;
        float centreY = engine.getWorldHeight() * 0.38f;
        if (engine.getDirector().isBossWarningActive()) {
            boolean on = ((int) (time * 4f)) % 2 == 0;
            drawBanner(canvas, centreX, centreY, context.getString(R.string.banner_boss),
                    context.getString(R.string.banner_boss_sub), on ? 0xFFEF5A47 : 0x99EF5A47);
        } else if (engine.getState() == GameEngine.State.LEVEL_BREAK) {
            int bonus = GameBalance.LEVEL_CLEAR_BONUS * engine.getLevel();
            drawBanner(canvas, centreX, centreY, context.getString(R.string.banner_clear),
                    context.getString(R.string.banner_clear_sub, bonus), 0xFF6DDC8C);
        } else if (engine.getLevelBannerTime() > 0 && engine.getState() == GameEngine.State.PLAYING) {
            String sub = engine.getLevel() == 1 ? context.getString(R.string.banner_level_tip_1)
                    : GameBalance.isBossLevel(engine.getLevel()) ? context.getString(R.string.banner_boss_level)
                    : context.getString(R.string.banner_level_tip);
            drawBanner(canvas, centreX, centreY, context.getString(R.string.banner_level, engine.getLevel()), sub, 0xFFFFC23D);
        }
    }

    private void drawBanner(Canvas canvas, float x, float y, String title, String subtitle, int color) {
        float panelWidth = Math.min(440f, x * 2f - 24f);
        rect.set(x - panelWidth / 2f, y - 46f, x + panelWidth / 2f, y + 40f);
        shape.setColor(0xCC070B1A);
        canvas.drawRoundRect(rect, 14f, 14f, shape);
        text(canvas, title, x, y, 34f, color, Paint.Align.CENTER);
        bodyText(canvas, subtitle, x, y + 26f, 14f, 0xFFF2F6FF);
    }

    // -------------------------------------------------------------- helpers

    private void text(Canvas canvas, String value, float x, float y, float size, int color, Paint.Align align) {
        display.setTextSize(size);
        display.setColor(color);
        display.setTextAlign(align);
        canvas.drawText(value, x, y, display);
    }

    private void bodyText(Canvas canvas, String value, float x, float y, float size, int color) {
        body.setTextSize(size);
        body.setColor(color);
        body.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(value, x, y, body);
    }

}
