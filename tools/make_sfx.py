"""Generates the extra sound effects for Gundam from simple waveforms.
Written for this project; released as CC0 together with the game."""
import numpy as np, wave, subprocess, sys
SR = 22050
rng = np.random.default_rng(7)
def env(n, attack=0.005, decay=6.0):
    t = np.arange(n) / SR
    a = np.clip(t / attack, 0, 1)
    return a * np.exp(-decay * t)
def tone(freqs, dur, kind="sine"):
    n = int(SR * dur); t = np.arange(n) / SR
    f = np.interp(t, np.linspace(0, dur, len(freqs)), freqs)
    ph = 2 * np.pi * np.cumsum(f) / SR
    if kind == "square": return np.sign(np.sin(ph)) * 0.5
    if kind == "tri": return 2 / np.pi * np.arcsin(np.sin(ph))
    return np.sin(ph)
def noise(dur, cutoff=0.2):
    n = int(SR * dur); x = rng.standard_normal(n); y = np.zeros(n); a = cutoff
    for i in range(1, n): y[i] = y[i-1] + a * (x[i] - y[i-1])
    return y / (np.abs(y).max() + 1e-9)
def save(name, x, gain=0.8):
    x = x / (np.abs(x).max() + 1e-9) * gain
    pcm = (x * 32767).astype(np.int16)
    with wave.open(name + ".wav", "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", name + ".wav", "-c:a", "libvorbis", "-q:a", "4", name + ".ogg"], check=True)
d = 0.45; save("sfx_explosion", noise(d, 0.25) * env(int(SR*d), 0.002, 9) + 0.4 * tone([120, 50], d) * env(int(SR*d), 0.002, 10), 0.7)
d = 1.1;  save("sfx_explosion_big", noise(d, 0.12) * env(int(SR*d), 0.004, 3.5) + 0.6 * tone([90, 35], d) * env(int(SR*d), 0.004, 4), 0.85)
d = 0.07; save("sfx_enemy_hit", tone([900, 500], d, "square") * env(int(SR*d), 0.001, 40), 0.35)
d = 0.35; save("sfx_damage", noise(d, 0.4) * env(int(SR*d), 0.001, 12) + tone([220, 80], d, "square") * env(int(SR*d), 0.001, 9), 0.8)
d = 0.32; save("sfx_pickup", tone([520, 520, 780, 780, 1040, 1040], d, "tri") * env(int(SR*d), 0.004, 7), 0.6)
d = 0.5;  save("sfx_shield", tone([300, 900], d) * (0.6 + 0.4*np.sin(2*np.pi*18*np.arange(int(SR*d))/SR)) * env(int(SR*d), 0.01, 5), 0.6)
d = 0.8;  save("sfx_level_clear", np.concatenate([tone([f], 0.16, "tri") * env(int(SR*0.16), 0.004, 8) for f in (523, 659, 784)] + [tone([1047], 0.32, "tri") * env(int(SR*0.32), 0.004, 5)]), 0.6)
d = 1.0;  save("sfx_warning", np.concatenate([tone([f], 0.25, "square") * env(int(SR*0.25), 0.01, 3) for f in (440, 330, 440, 330)]), 0.4)
d = 0.05; save("sfx_click", tone([1400, 900], d, "tri") * env(int(SR*d), 0.001, 50), 0.4)
