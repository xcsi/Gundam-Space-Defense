import com.example.gundam.game.*;
import java.util.*;

/** Plays the real engine with a simple "average player" bot and reports level timings. */
public class BalanceSim {
    static class Recorder implements GameListener {
        int hits, shots;
        public void onPlayerShoot(){shots++;} public void onEnemyHit(){} public void onEnemyDestroyed(boolean b){}
        public void onPlayerDamaged(){hits++;} public void onShieldBlocked(){} public void onPowerUpCollected(PowerUp.Type t){}
        public void onSideAttackWarning(){} public void onBossWarning(){} public void onLevelComplete(int l){} public void onGameOver(){}
    }
    static float skill; // 0..1 : reaction quality
    public static void main(String[] a) {
        float worldH = Float.parseFloat(a.length>0?a[0]:"1067");
        skill = Float.parseFloat(a.length>1?a[1]:"0.5");
        int runs = 40, maxLevel = 12;
        for (int d = 0; d < 3; d++) {
            double[] dur = new double[maxLevel+1]; int[] cnt = new int[maxLevel+1]; int[] hits = new int[maxLevel+1]; int[] deaths = new int[maxLevel+1];
            double[] firstSpawn = new double[1]; List<Float> gaps = new ArrayList<>();
            for (int r = 0; r < runs; r++) {
                GameEngine e = new GameEngine(d, 1000 + r);
                Recorder rec = new Recorder(); e.setListener(rec);
                e.setWorldSize(480, worldH, 90);
                Random br = new Random(r); float decide = 0, tx = 240, ty = worldH*0.82f;
                int level = 1, prevHits = 0; float levelStart = 0, t = 0, lastSpawnT = -1; int prevEnemyCount=0;
                float dt = 1/60f;
                while (t < 1500) {
                    decide -= dt;
                    if (decide <= 0) { decide = 0.32f - 0.22f*skill; float[] tgt = choose(e, br); tx = tgt[0]; ty = tgt[1]; }
                    Player p = e.getPlayer();
                    float maxMove = 700*dt;
                    e.movePlayerBy(clamp(tx-p.x,-maxMove,maxMove), clamp(ty-p.y,-maxMove,maxMove));
                    int before = e.getEnemies().size();
                    e.update(dt); t += dt;
                    if (level==1 && e.getEnemies().size() > before && r<5) { if (lastSpawnT>=0) gaps.add(t-lastSpawnT); lastSpawnT = t; }
                    if (e.getLevel() != level) {
                        if (level <= maxLevel) { dur[level] += t - levelStart; cnt[level]++; hits[level] += rec.hits - prevHits; }
                        prevHits = rec.hits; level = e.getLevel(); levelStart = t;
                    }
                    if (e.getState() == GameEngine.State.GAME_OVER) { if (level<=maxLevel) {deaths[level]++; hits[level]+=rec.hits-prevHits;} break; }
                    if (level > maxLevel) break;
                }
            }
            System.out.printf("%n=== %s (worldH=%.0f, skill=%.2f) ===%n", GameBalance.difficultyName(d), worldH, skill);
            System.out.println("level  cleared  avgDuration(s)  hitsTaken/run  deathsHere");
            int alive = runs;
            for (int l = 1; l <= maxLevel; l++) {
                System.out.printf("%5d  %7d  %14.1f  %13.2f  %10d%n", l, cnt[l], cnt[l]>0?dur[l]/cnt[l]:0, (double)hits[l]/Math.max(1,cnt[l]+deaths[l]), deaths[l]);
            }
            double s=0; for(float g:gaps) s+=g; System.out.printf("level-1 time between new enemies (incl. wave gaps): mean %.2fs over %d spawns%n", gaps.isEmpty()?0:s/gaps.size(), gaps.size());
        }
    }
    static float[] choose(GameEngine e, Random br) {
        Player p = e.getPlayer();
        float x = p.x, y = p.getMaxY() - 60;
        // dodge bullets first
        for (Bullet b : e.getEnemyBullets()) {
            float dy = p.y - b.y;
            if (dy > 0 && dy < 220 && Math.abs(b.x + b.vx*dy/Math.max(1,b.vy) - p.x) < 50 && br.nextFloat() < 0.45f+0.5f*skill) {
                return new float[]{ p.x + (b.x < p.x ? 110 : -110), y };
            }
        }
        for (Enemy en : e.getEnemies()) {
            float dy = p.y - en.y;
            if (dy > 0 && dy < 170 && Math.abs(en.x - p.x) < 60 && br.nextFloat() < 0.45f+0.5f*skill) {
                return new float[]{ p.x + (en.x < p.x ? 120 : -120), y };
            }
        }
        for (PowerUp pu : e.getPowerUps()) if (pu.y > e.getWorldHeight()*0.4f) return new float[]{pu.x, y};
        Enemy best = null;
        for (Enemy en : e.getEnemies()) if (en.y > 0 && (best == null || en.y > best.y)) best = en;
        if (best != null) x = best.x + (br.nextFloat()-0.5f)*60*(1-skill);
        return new float[]{x, y};
    }
    static float clamp(float v,float a,float b){return Math.max(a,Math.min(b,v));}
}
