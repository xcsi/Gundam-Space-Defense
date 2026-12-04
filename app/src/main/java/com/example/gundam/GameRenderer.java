package com.example.gundam;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;

import com.example.gundam.game.Bullet;
import com.example.gundam.game.Effect;
import com.example.gundam.game.Enemy;
import com.example.gundam.game.GameEngine;
import com.example.gundam.game.Player;
import com.example.gundam.game.PowerUp;
import com.example.gundam.game.WaveDirector;

import java.util.Random;

/**
 * Draws the play area: space background, enemies, bullets, pickups, the
 * player's ship and short effects. All coordinates are world units; GameView
 * has already scaled the Canvas, so nothing here knows about pixels.
 */
public class GameRenderer {

    private static final int STAR_COUNT = 70;

    private final Sprites sprites;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint tilePaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF rect = new RectF();
    private final Matrix tileMatrix = new Matrix();
    private final float[] starX = new float[STAR_COUNT];
    private final float[] starY = new float[STAR_COUNT];
    private final Random random = new Random(3);
    private final Paint textPaint;

    private boolean reducedEffects;
    private float scroll;

    public GameRenderer(Sprites sprites, Paint textPaint) {
        this.sprites = sprites;
        this.textPaint = textPaint;
        BitmapShader shader = new BitmapShader(sprites.spaceTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        tilePaint.setShader(shader);
        for (int i = 0; i < STAR_COUNT; i++) {
            starX[i] = random.nextFloat();
            starY[i] = random.nextFloat();
        }
    }

    public void setReducedEffects(boolean reduced) {
        reducedEffects = reduced;
    }

    // ----------------------------------------------------------- background

    /** Fills the whole view (including side margins) with the scrolling space texture. */
    public void drawBackground(Canvas canvas, float width, float height, float dt) {
        scroll = (scroll + dt * 22f) % sprites.spaceTile.getHeight();
        tileMatrix.setTranslate(0, scroll);
        tilePaint.getShader().setLocalMatrix(tileMatrix);
        canvas.drawRect(0, 0, width, height, tilePaint);
        for (int i = 0; i < STAR_COUNT; i++) {
            int layer = i % 3;
            float speed = 0.015f + layer * 0.03f;
            starY[i] = (starY[i] + dt * speed) % 1f;
            paint.setColor(layer == 2 ? 0xFFE8F1FF : layer == 1 ? 0xAA9FC4FF : 0x557A8FC0);
            canvas.drawCircle(starX[i] * width, starY[i] * height, 0.8f + layer * 0.7f, paint);
        }
    }

    /** On wide screens the play column gets subtle edges so its limits are clear. */
    public void drawColumnEdges(Canvas canvas, float columnWidth, float height) {
        paint.setColor(0x3336BBF5);
        canvas.drawRect(-2f, 0, 0, height, paint);
        canvas.drawRect(columnWidth, 0, columnWidth + 2f, height, paint);
    }

    // --------------------------------------------------------------- world

    public void drawWorld(Canvas canvas, GameEngine engine, float time) {
        drawSideWarning(canvas, engine, time);
        for (PowerUp powerUp : engine.getPowerUps()) {
            drawPowerUp(canvas, powerUp);
        }
        for (Enemy enemy : engine.getEnemies()) {
            drawEnemy(canvas, enemy, time);
        }
        for (Bullet bullet : engine.getPlayerBullets()) {
            drawSprite(canvas, sprites.playerBullet, bullet.x, bullet.y, 8f, 255);
        }
        if (engine.getState() != GameEngine.State.GAME_OVER) {
            drawPlayer(canvas, engine.getPlayer(), time);
        }
        for (Bullet bullet : engine.getEnemyBullets()) {
            drawEnemyBullet(canvas, bullet, time);
        }
        for (Effect effect : engine.getEffects()) {
            drawEffect(canvas, effect);
        }
    }

    private void drawEnemy(Canvas canvas, Enemy enemy, float time) {
        Bitmap bitmap = spriteFor(enemy);
        float width = widthFor(enemy.type);
        if (enemy.isChargingShot()) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 30f);
            paint.setColor(0xFFEF5A47);
            paint.setAlpha((int) (90 + 120 * pulse));
            canvas.drawCircle(enemy.x, enemy.y + enemy.radius * 0.6f, enemy.radius * 0.45f, paint);
        }
        int alpha = enemy.hitFlash > 0 ? 140 : 255;
        drawSprite(canvas, bitmap, enemy.x, enemy.y, width, alpha);
        if (enemy.type == Enemy.Type.GUNSHIP && enemy.health < enemy.maxHealth) {
            drawSmallHealthBar(canvas, enemy);
        }
    }

    private static float widthFor(Enemy.Type type) {
        if (type == Enemy.Type.GUNSHIP) {
            return Sprites.GUNSHIP_WIDTH;
        }
        return type == Enemy.Type.BOSS ? Sprites.BOSS_WIDTH : Sprites.DRONE_WIDTH;
    }

    private Bitmap spriteFor(Enemy enemy) {
        switch (enemy.type) {
            case HUNTER:
                return sprites.hunter;
            case GUNSHIP:
                return sprites.gunship;
            case BOSS:
                return sprites.boss;
            default:
                return sprites.drone;
        }
    }

    private void drawSmallHealthBar(Canvas canvas, Enemy enemy) {
        float width = 44f;
        float top = enemy.y - enemy.radius - 12f;
        paint.setColor(0xAA050914);
        rect.set(enemy.x - width / 2f, top, enemy.x + width / 2f, top + 6f);
        canvas.drawRoundRect(rect, 3f, 3f, paint);
        paint.setColor(0xFFEF5A47);
        rect.right = rect.left + width * enemy.health / (float) enemy.maxHealth;
        canvas.drawRoundRect(rect, 3f, 3f, paint);
    }

    private void drawEnemyBullet(Canvas canvas, Bullet bullet, float time) {
        canvas.save();
        canvas.rotate(time * 360f, bullet.x, bullet.y);
        drawSprite(canvas, sprites.enemyBullet, bullet.x, bullet.y, 20f, 255);
        canvas.restore();
    }

    private void drawPlayer(Canvas canvas, Player player, float time) {
        boolean blinkOff = player.invulnerableTime > 0 && ((int) (time * 10f)) % 2 == 0;
        drawEngineFlame(canvas, player, time);
        int alpha = blinkOff ? 70 : 255;
        drawSprite(canvas, sprites.player, player.x, player.y, Sprites.PLAYER_WIDTH, alpha);
        int missing = player.maxHealth - player.health;
        if (player.health == 1 && player.maxHealth > 1) {
            drawSprite(canvas, sprites.damageHeavy, player.x, player.y, Sprites.PLAYER_WIDTH, alpha);
        } else if (missing >= 1) {
            drawSprite(canvas, sprites.damageLight, player.x, player.y, Sprites.PLAYER_WIDTH, alpha);
        }
        if (player.hasShield()) {
            boolean ending = player.shieldTime < 2f && ((int) (time * 8f)) % 2 == 0;
            drawSprite(canvas, sprites.shield, player.x, player.y - 2f, 112f, ending ? 90 : 220);
        }
    }

    private void drawEngineFlame(Canvas canvas, Player player, float time) {
        float flicker = 6f + 4f * (float) Math.sin(time * 40f);
        float top = player.y + 24f;
        paint.setColor(0xCCFFB43D);
        canvas.drawOval(player.x - 7f, top, player.x + 7f, top + 16f + flicker, paint);
        paint.setColor(0xEEFFF1C4);
        canvas.drawOval(player.x - 3.5f, top, player.x + 3.5f, top + 9f + flicker * 0.5f, paint);
    }

    private void drawPowerUp(Canvas canvas, PowerUp powerUp) {
        float pulse = 1f + 0.08f * (float) Math.sin(powerUp.getAge() * 6f);
        int ringColor = powerUp.type == PowerUp.Type.HEALTH ? 0xFF6DDC8C
                : powerUp.type == PowerUp.Type.SHIELD ? 0xFF36BBF5 : 0xFFFFC23D;
        paint.setColor(0xE6070B1A);
        canvas.drawCircle(powerUp.x, powerUp.y, 22f * pulse, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3.5f);
        paint.setColor(ringColor);
        canvas.drawCircle(powerUp.x, powerUp.y, 22f * pulse, paint);
        paint.setStyle(Paint.Style.FILL);
        if (powerUp.type == PowerUp.Type.HEALTH) {
            drawSprite(canvas, sprites.life, powerUp.x, powerUp.y, 26f, 255);
        } else if (powerUp.type == PowerUp.Type.SHIELD) {
            drawSprite(canvas, sprites.shield, powerUp.x, powerUp.y, 30f, 255);
        } else {
            drawSprite(canvas, sprites.playerBullet, powerUp.x - 6f, powerUp.y, 6f, 255);
            drawSprite(canvas, sprites.playerBullet, powerUp.x + 6f, powerUp.y, 6f, 255);
        }
    }

    /** Red chevrons on the edge where a flank attack will enter. */
    private void drawSideWarning(Canvas canvas, GameEngine engine, float time) {
        WaveDirector director = engine.getDirector();
        if (!director.isSideWarningActive()) {
            return;
        }
        boolean fromLeft = director.isWarningFromLeft();
        float x = fromLeft ? 26f : engine.getWorldWidth() - 26f;
        float direction = fromLeft ? 1f : -1f;
        int alpha = ((int) (time * 6f)) % 2 == 0 ? 255 : 120;
        paint.setColor(0xFFEF5A47);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(5f);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        for (float laneY : director.getWarningLanes()) {
            for (int i = 0; i < 2; i++) {
                float cx = x + direction * i * 14f;
                canvas.drawLine(cx - direction * 6f, laneY - 10f, cx + direction * 4f, laneY, paint);
                canvas.drawLine(cx + direction * 4f, laneY, cx - direction * 6f, laneY + 10f, paint);
            }
        }
        paint.setStyle(Paint.Style.FILL);
        paint.setAlpha(255);
    }

    private void drawEffect(Canvas canvas, Effect effect) {
        float t = effect.progress();
        int alpha = (int) (255 * (1f - t));
        switch (effect.kind) {
            case EXPLOSION:
                drawExplosion(canvas, effect.x, effect.y, 34f, t, alpha);
                break;
            case BIG_EXPLOSION:
                drawExplosion(canvas, effect.x, effect.y, 90f, t, alpha);
                break;
            case SHIELD_HIT:
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4f);
                paint.setColor(0xFF36BBF5);
                paint.setAlpha(alpha);
                canvas.drawCircle(effect.x, effect.y, 10f + 26f * t, paint);
                paint.setStyle(Paint.Style.FILL);
                break;
            case SCORE_TEXT:
                textPaint.setTextSize(effect.value >= 100 ? 26f : 18f);
                textPaint.setColor(0xFFFFC23D);
                textPaint.setAlpha(alpha);
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText("+" + effect.value, effect.x, effect.y - 30f * t, textPaint);
                textPaint.setAlpha(255);
                break;
        }
    }

    private void drawExplosion(Canvas canvas, float x, float y, float size, float t, int alpha) {
        paint.setColor(0xFFFFB43D);
        paint.setAlpha(alpha);
        canvas.drawCircle(x, y, size * (0.3f + 0.7f * t), paint);
        paint.setColor(0xFFFFF1C4);
        paint.setAlpha(alpha);
        canvas.drawCircle(x, y, size * 0.45f * (1f - t), paint);
        if (reducedEffects) {
            return;
        }
        paint.setColor(0xFFEF5A47);
        paint.setAlpha(alpha);
        paint.setStrokeWidth(3f);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4 + size;
            float inner = size * 0.5f * t;
            float outer = size * (0.4f + 0.9f * t);
            canvas.drawLine(x + (float) Math.cos(angle) * inner, y + (float) Math.sin(angle) * inner,
                    x + (float) Math.cos(angle) * outer, y + (float) Math.sin(angle) * outer, paint);
        }
        paint.setAlpha(255);
    }

    /** Draws a bitmap centred on (x, y) at the given width, keeping its ratio. */
    private void drawSprite(Canvas canvas, Bitmap bitmap, float x, float y, float width, int alpha) {
        float height = Sprites.heightFor(bitmap, width);
        rect.set(x - width / 2f, y - height / 2f, x + width / 2f, y + height / 2f);
        paint.setColor(0xFFFFFFFF);
        paint.setAlpha(alpha);
        canvas.drawBitmap(bitmap, null, rect, paint);
        paint.setAlpha(255);
    }

}
