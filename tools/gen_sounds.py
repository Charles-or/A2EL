#!/usr/bin/env python3
"""A2EL 提示音重制（1.1-beta 同版重编）：现版 0.18–0.95s 太短、纯正弦太机械。
新版目标 0.9–1.8s：泛音列 + 指数衰减 + 5ms 淡入，听感接近真实乐器。
用法：python3 tools/gen_sounds.py [输出目录]
"""
import sys, os
import numpy as np
from scipy.io import wavfile

SR = 44100


def fade_in(x, ms=5):
    n = int(SR * ms / 1000)
    x[:n] *= np.linspace(0, 1, n)
    return x


def norm(x, peak=0.85):
    m = np.max(np.abs(x))
    return x / m * peak if m > 0 else x


def tone(freq, dur, partials, tau, t0=0.0, total=None):
    """partials: [(倍频, 振幅)]；tau: 指数衰减时间常数（秒）。
    每个声部先按振幅和归一化，避免多声部叠加后削波（削波是杂音/刺耳的根因）。"""
    total = total or (t0 + dur)
    n = int(SR * total)
    t = np.arange(n) / SR
    y = np.zeros(n)
    tt = t - t0
    m = tt >= 0
    env = np.exp(-tt[m] / tau)
    for mult, amp in partials:
        y[m] += amp * np.sin(2 * np.pi * freq * mult * tt[m]) * env
    y /= max(sum(a for _, a in partials), 1e-9)
    return fade_in(y)


def save(name, y, outdir):
    # 只归一化、不硬削波：削波会把波形顶削平，产生刺耳谐波失真
    y = norm(y)
    wavfile.write(os.path.join(outdir, name), SR, (y * 32767).astype(np.int16))
    print(f"{name}: {len(y)/SR:.2f}s")


def bell(freq, dur, tau, t0=0.0, total=None):
    # 钟类：非谐泛音 1 / 2.76 / 5.4，衰减慢；高频泛音压低，避免刺耳
    return tone(freq, dur, [(1, 1.0), (2.76, 0.30), (5.4, 0.08)], tau, t0, total)


def harp_note(freq, t0, total):
    """竖琴单音（原钢琴：拨弦感太强，改名竖琴更贴切）：泛音按非谐性拉伸，
    高频泛音衰减更快，再加 6ms 拨弦噪声。"""
    B = 0.0004
    n = int(SR * total)
    t = np.arange(n) / SR
    y = np.zeros(n)
    tt = t - t0
    m = tt >= 0
    for k, amp in ((1, 1.0), (2, 0.5), (3, 0.28), (4, 0.14), (5, 0.07)):
        f = freq * k * np.sqrt(1 + B * k * k)
        tau_k = 0.45 / (1 + 0.8 * (k - 1))
        y[m] += amp * np.sin(2 * np.pi * f * tt[m]) * np.exp(-tt[m] / tau_k)
    nn = int(SR * 0.006)
    noise = np.random.uniform(-1, 1, nn) * np.exp(-np.arange(nn) / SR / 0.002)
    y[int(t0 * SR):int(t0 * SR) + nn] += noise * 0.25
    return fade_in(y / 2.0)


def karplus_strong(freq, dur, damp=0.996):
    n = int(SR * dur)
    N = int(SR / freq)
    buf = np.random.uniform(-1, 1, N)
    y = np.zeros(n)
    for i in range(n):
        y[i] = buf[i % N]
        buf[i % N] = damp * 0.5 * (buf[i % N] + buf[(i + 1) % N])
    return fade_in(y * np.exp(-np.arange(n) / SR / 0.45))


def main(outdir):
    os.makedirs(outdir, exist_ok=True)
    # 叮咚：E5 -> C5 两声门铃，1.2s
    y = bell(659.3, 1.2, 0.35, 0.0, 1.2) + bell(523.3, 1.2, 0.35, 0.32, 1.2)
    save("snd_dingdong.wav", y, outdir)
    # 水滴：1200 -> 480Hz 滑音 + 衰减，0.9s
    n = int(SR * 0.9)
    t = np.arange(n) / SR
    f = 1200 * (480 / 1200) ** (t / 0.14)
    f[t > 0.14] = 480
    y = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / 0.22)
    save("snd_drop.wav", fade_in(y), outdir)
    # 风铃 v5（Liu 2026-12-09：三个音就好，缓慢一点）：只留三击，
    # 五声音阶上行 A5→C6→E6，间隔拉到 0.5s，力度先起后落（0.4→0.65→0.35），
    # 余音 0.6s 慢慢散，总长 2.0s
    def soft_bell(freq, total, tau, t0):
        return tone(freq, total, [(1, 1.0), (2.76, 0.15), (5.4, 0.03)], tau, t0, total)
    y = np.zeros(int(SR * 2.0))
    for f, t0, amp in ((880, 0.00, 0.40), (1046, 0.50, 0.65), (1319, 1.00, 0.35)):
        det = 1.0 + np.random.uniform(-0.004, 0.004)
        y += soft_bell(f * det, 2.0, 0.6, t0) * amp
    save("snd_chime.wav", y, outdir)
    # 木鱼：两声暖敲（800Hz 共鸣 + 短噪声），0.8s
    def knock(t0):
        nn = int(SR * 0.25)
        tt = np.arange(nn) / SR
        sig = (np.sin(2 * np.pi * 780 * tt) * np.exp(-tt / 0.045)
               + 0.35 * np.random.uniform(-1, 1, nn) * np.exp(-tt / 0.012))
        yy = np.zeros(int(SR * 0.8))
        yy[int(t0 * SR):int(t0 * SR) + nn] = sig
        return yy
    save("snd_wood.wav", knock(0.0) + knock(0.28), outdir)
    # 竖琴：C 大调上行琶音（四音先后 50ms 错开），1.6s
    y = (harp_note(523.3, 0.0, 1.6) + harp_note(659.3, 0.05, 1.6)
         + harp_note(784.0, 0.10, 1.6) + harp_note(1046.5, 0.15, 1.6))
    save("snd_harp.wav", y, outdir)
    # 鸟鸣：两声颤鸣，1.1s
    def chirp(t0, f0):
        nn = int(SR * 0.45)
        tt = np.arange(nn) / SR
        fr = f0 + 500 * np.sin(2 * np.pi * 9 * tt) + 700 * tt / 0.45
        env = np.sin(np.pi * tt / 0.45) ** 2
        yy = np.zeros(int(SR * 1.1))
        yy[int(t0 * SR):int(t0 * SR) + nn] = np.sin(2 * np.pi * np.cumsum(fr) / SR) * env * 0.9
        return yy
    save("snd_bird.wav", chirp(0.0, 2900) + chirp(0.5, 3200), outdir)
    # 拨弦：Karplus-Strong，G4 + E5 先后，1.3s
    y = karplus_strong(392.0, 1.3)
    y2 = np.zeros_like(y)
    y2[int(0.3 * SR):] = karplus_strong(659.3, 1.0)[:len(y) - int(0.3 * SR)]
    save("snd_pluck.wav", y + y2, outdir)
    # 颂钵：非谐泛音 + 慢拍频，长衰减，1.8s；高频泛音压低，避免沙沙的杂音感
    y = np.zeros(int(SR * 1.8))
    for fr, amp in ((420, 1.0), (643, 0.5), (887, 0.28), (1153, 0.10)):
        y += tone(fr, 1.8, [(1, amp)], 0.7, 0.0, 1.8)
    # 轻微拍频
    t = np.arange(len(y)) / SR
    y *= (0.85 + 0.15 * np.sin(2 * np.pi * 5.5 * t))
    save("snd_bowl.wav", y, outdir)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "/tmp/sounds_new")
