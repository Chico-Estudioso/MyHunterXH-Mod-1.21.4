"""Sonidos del mod, hechos con fórmulas: ninguno sale de una grabación ni de otro mod.

    python3 art_templates/sounds/generar.py            escribe los .ogg en assets/myhunterxh/sounds
    python3 art_templates/sounds/generar.py --lista    enseña cuánto dura y cuánto suena cada uno

Hace falta numpy y ffmpeg. Todos van en mono: en estéreo, Minecraft no sabe desde dónde vienen.
"""
import subprocess
import sys
import tempfile
import wave
from pathlib import Path

import numpy as np

RATE = 44100
OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/myhunterxh/sounds"
TAU = 2 * np.pi


# ── Piezas ──

def time(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def curve(t, *points):
    """Une puntos (segundo, valor) con rectas."""
    xs, ys = zip(*points)
    return np.interp(t, xs, ys)


def tone(freq, shape="sine"):
    """Oscilador que sigue una frecuencia que puede cambiar a cada instante."""
    phase = TAU * np.cumsum(freq) / RATE
    if shape == "sine":
        return np.sin(phase)
    # Diente de sierra o triángulo por armónicos, para que no chirríe.
    out = np.zeros_like(phase)
    top = float(np.max(freq))
    for n in range(1, 24):
        if top * n > 15000:
            break
        if shape == "saw":
            out += np.sin(phase * n) / n
        elif n % 2:
            out += np.sin(phase * n) * (-1) ** ((n - 1) // 2) / (n * n)
    return out / np.max(np.abs(out))


def breath(rng, t, centre, width, level=1.0):
    """Ruido que solo suena alrededor de una frecuencia, y esa frecuencia se puede mover."""
    size, hop = 1024, 256
    noise = rng.standard_normal(len(t) + 2 * size)
    window = np.hanning(size)
    freqs = np.fft.rfftfreq(size, 1 / RATE)
    out, weight = np.zeros(len(noise)), np.zeros(len(noise))
    centre, width, level = (np.broadcast_to(np.asarray(v, float), t.shape) for v in (centre, width, level))
    for start in range(0, len(noise) - size, hop):
        i = min(max(start - size // 2, 0), len(t) - 1)
        octaves = np.log2(np.maximum(freqs, 20) / centre[i]) / width[i]
        band = np.exp(-0.5 * octaves ** 2) * level[i]
        out[start:start + size] += np.fft.irfft(np.fft.rfft(noise[start:start + size] * window) * band, size) * window
        weight[start:start + size] += window ** 2
    out = (out / np.maximum(weight, 1e-3))[size:size + len(t)]
    return out / (np.sqrt(np.mean(out ** 2)) + 1e-9) * 0.25


def bell(t, start, freq, length, partials=((1, 1.0), (2.76, 0.45), (5.4, 0.2))):
    since = np.maximum(t - start, 0)
    out = sum(a * np.sin(TAU * freq * r * since) * np.exp(-since * (4 + r) / length) for r, a in partials)
    return out * (t >= start) * np.minimum(since / 0.003, 1)


def thump(t, start, top, low, length, attack=0.002):
    """Un golpe: un grave que cae muy deprisa."""
    since = np.maximum(t - start, 0)
    freq = low + (top - low) * np.exp(-since * 28)
    return np.sin(TAU * np.cumsum(freq) / RATE) * np.exp(-since * 5 / length) * (t >= start) * np.minimum(since / attack, 1)


def settle(x, share):
    """Apaga del todo la última parte: algo que aún suena y se corta en seco hace un chasquido."""
    n = int(len(x) * share)
    x = x.copy()
    x[-n:] *= 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, n))
    return x


def room(rng, x, seconds, amount):
    """Eco corto, para que no parezca hecho dentro de una caja."""
    x = settle(x, 0.3)
    n = int(seconds * RATE)
    tail = rng.standard_normal(n) * np.exp(-np.arange(n) / RATE * 6.9 / seconds)
    tail = np.convolve(tail, np.ones(6) / 6, "same")
    size = len(x) + n
    wet = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(tail, size), size)
    dry = np.concatenate([x, np.zeros(n)])
    return dry + wet / (np.max(np.abs(wet)) + 1e-9) * np.max(np.abs(x)) * amount


def flame(rng, t, depth=0.5, speed=14):
    """Temblor irregular, como el de una llama."""
    knots = int(t[-1] * speed) + 3
    return 1 - depth * np.interp(t, np.linspace(0, t[-1], knots), rng.random(knots))


# ── Nen ──

def aura_on(r):
    t = time(1.1)
    swell = curve(t, (0, 0), (0.45, 1), (1.1, 0))
    hum = tone(curve(t, (0, 70), (0.5, 150), (1.1, 140))) + 0.5 * tone(curve(t, (0, 105), (0.5, 226), (1.1, 210)))
    air = breath(r, t, curve(t, (0, 250), (0.5, 1500), (1.1, 900)), 0.8)
    return room(r, (0.55 * hum + 1.5 * air) * swell * flame(r, t, 0.3), 0.5, 0.25)


def aura_off(r):
    t = time(0.7)
    air = breath(r, t, curve(t, (0, 1100), (0.7, 180)), 0.8)
    return (0.4 * tone(curve(t, (0, 140), (0.7, 55))) + 1.4 * air) * curve(t, (0, 0), (0.06, 1), (0.7, 0)) ** 1.4


def ten(r):
    """Redondo y tibio: el aura se cierra alrededor del cuerpo."""
    t = time(1.0)
    body = sum(a * tone(np.full_like(t, f) * (1 + 0.004 * np.sin(TAU * 5 * t))) for f, a in ((110, 1), (165, 0.6), (220, 0.35)))
    air = breath(r, t, curve(t, (0, 900), (0.35, 420), (1, 300)), 0.6)
    return room(r, (0.45 * body + 1.1 * air) * curve(t, (0, 0), (0.18, 1), (0.45, 0.6), (1, 0)), 0.5, 0.2)


def ren(r):
    """Estallido, y luego el rugido del aura abierta."""
    t = time(1.5)
    roar = breath(r, t, curve(t, (0, 200), (0.12, 900), (0.5, 520), (1.5, 260)), 1.3) * flame(r, t, 0.55, 22)
    low = tone(curve(t, (0, 45), (0.15, 82), (1.5, 58)), "saw") * flame(r, t, 0.35, 18)
    swell = curve(t, (0, 0), (0.1, 1), (0.5, 0.75), (1.5, 0))
    return room(r, (2.0 * roar + 0.5 * low) * swell + 1.1 * thump(t, 0.05, 190, 42, 0.8), 0.6, 0.25)


def zetsu(r):
    """Al revés que los demás: se traga el sonido y corta en seco."""
    t = time(0.75)
    swell = curve(t, (0, 0), (0.5, 1), (0.56, 0.05), (0.75, 0)) ** 1.6
    air = breath(r, t, curve(t, (0, 2600), (0.55, 260), (0.75, 120)), 0.5)
    return 1.6 * air * swell + 0.5 * tone(curve(t, (0, 420), (0.55, 70), (0.75, 60))) * swell


def ken(r):
    """Ten endurecido: dos capas que encajan."""
    t = time(1.2)
    shell = bell(t, 0.0, 196, 1.0, ((1, 1), (1.5, 0.5), (2.3, 0.4), (3.9, 0.2))) + 0.8 * bell(t, 0.09, 294, 0.9, ((1, 1), (2.1, 0.4), (3.3, 0.2)))
    return room(r, 0.7 * shell + 0.9 * thump(t, 0.0, 150, 62, 0.5) + 0.5 * breath(r, t, 520, 0.9) * curve(t, (0, 1), (0.4, 0)), 0.4, 0.2)


def ryu(r):
    """El aura corre de un lado a otro del cuerpo."""
    t = time(0.95)
    sway = np.sin(TAU * curve(t, (0, 2.2), (0.95, 4.2)) * t)
    air = breath(r, t, 700 * 2 ** (0.9 * sway), 0.45)
    return (1.6 * air + 0.35 * tone(150 * 2 ** (0.25 * sway))) * curve(t, (0, 0), (0.1, 1), (0.6, 0.7), (0.95, 0))


def stance_off(r):
    t = time(0.5)
    return breath(r, t, curve(t, (0, 800), (0.5, 240)), 0.7) * curve(t, (0, 0), (0.05, 1), (0.5, 0)) ** 1.5 + 0.25 * tone(curve(t, (0, 150), (0.5, 80))) * curve(t, (0, 0), (0.04, 1), (0.5, 0))


def ko_ready(r):
    """Todo el aura va a un puño: sube, se estrecha y queda sonando."""
    t = time(1.4)
    rise = curve(t, (0, 0.1), (0.55, 1), (0.6, 0)) ** 1.5
    air = breath(r, t, curve(t, (0, 300), (0.55, 3200), (1.1, 3200)), curve(t, (0, 1.2), (0.55, 0.2), (1.1, 0.2)))
    whine = tone(curve(t, (0, 90), (0.55, 660), (1.1, 660)))
    return room(r, 1.5 * air * rise + 0.4 * whine * rise + 0.8 * bell(t, 0.57, 660, 0.9), 0.4, 0.2)


def ko_hit(r):
    t = time(1.0)
    crack = breath(r, t, curve(t, (0, 2600), (0.08, 900), (1, 200)), 1.3) * np.exp(-t * 11)
    rumble = breath(r, t, 95, 0.7) * np.exp(-t * 4.5)
    return room(r, np.tanh(1.8 * (1.5 * thump(t, 0, 240, 38, 0.9) + 2.2 * crack + 1.4 * rumble)), 0.7, 0.3)


def gyo(r):
    """Fino y agudo: el aura se junta en los ojos."""
    t = time(0.65)
    lens = tone(curve(t, (0, 780), (0.18, 1560), (0.65, 1560))) + 0.4 * tone(curve(t, (0, 1170), (0.18, 2340), (0.65, 2340)))
    return room(r, 0.45 * lens * curve(t, (0, 0), (0.14, 1), (0.22, 0.5), (0.65, 0)) ** 1.5 + 0.35 * breath(r, t, 4200, 0.35) * curve(t, (0, 0), (0.12, 1), (0.4, 0)), 0.4, 0.3)


def in_ready(r):
    """El aura se va para dentro: un soplo que se encoge y se queda en nada."""
    t = time(0.9)
    air = breath(r, t, curve(t, (0, 2400), (0.55, 420), (0.9, 260)), curve(t, (0, 0.9), (0.6, 0.25), (0.9, 0.2))) * curve(t, (0, 0), (0.1, 1), (0.55, 0.35), (0.9, 0))
    veil = tone(curve(t, (0, 520), (0.6, 208), (0.9, 208))) * curve(t, (0, 0), (0.15, 0.6), (0.6, 0.5), (0.9, 0)) ** 1.5
    return room(r, air + 0.45 * veil, 0.5, 0.35)


def prick(r):
    """Un pinchazo en la nuca: dos notas que chocan, secas, y un latido debajo."""
    t = time(0.8)
    pin = (tone(np.full_like(t, 1975)) + 0.8 * tone(np.full_like(t, 2093))) * np.exp(-t * 13)
    again = np.where(t > 0.13, np.exp(-(t - 0.13) * 11), 0) * tone(np.full_like(t, 2093))
    return room(r, 0.5 * pin + 0.35 * again + 1.1 * thump(t, 0.02, 120, 48, 0.35) + 0.8 * thump(t, 0.3, 105, 44, 0.35), 0.35, 0.25)


def veil_break(r):
    """Se rompe el engaño: un cristal fino y el aire que sale de golpe."""
    t = time(1.1)
    glass = sum(bell(t, 0.01 + 0.035 * i, f, 0.55) for i, f in enumerate((1318, 1760, 2349, 3136)))
    return room(r, 0.32 * glass + 1.1 * breath(r, t, curve(t, (0, 3600), (0.3, 1200), (1.1, 500)), 0.9) * np.exp(-t * 7) + 0.7 * thump(t, 0, 210, 70, 0.3), 0.5, 0.3)


def en(r):
    """Una onda que se aleja y vuelve más floja."""
    t = time(1.5)
    out = np.zeros_like(t)
    for start, level in ((0.0, 1.0), (0.38, 0.45), (0.76, 0.2)):
        since = np.maximum(t - start, 0)
        out += level * np.sin(TAU * np.cumsum(330 + 60 * np.exp(-since * 9)) / RATE) * np.exp(-since * 5) * (t >= start) * np.minimum(since / 0.01, 1)
    ring = breath(r, t, curve(t, (0, 500), (1.5, 1800)), 0.4) * curve(t, (0, 0), (0.2, 0.7), (1.5, 0))
    return room(r, 0.8 * out + 0.7 * ring, 0.9, 0.4)


def collapse(r):
    """Se acaba el aura: todo se cae, y quedan dos latidos."""
    t = time(1.8)
    fall = tone(curve(t, (0, 320), (0.8, 60), (1.8, 40)), "saw") * curve(t, (0, 0), (0.03, 1), (0.8, 0.2), (1, 0), (1.8, 0))
    air = breath(r, t, curve(t, (0, 1600), (0.8, 160), (1.8, 100)), 0.9) * curve(t, (0, 0), (0.03, 1), (0.9, 0), (1.8, 0))
    return room(r, 0.45 * fall + 1.4 * air + 1.1 * thump(t, 0.95, 110, 45, 0.5, 0.02) + 0.8 * thump(t, 1.25, 100, 42, 0.5, 0.02), 0.4, 0.2)


# ── Examen y Copa ──

def correct(r):
    t = time(1.1)
    return room(r, bell(t, 0, 659, 0.9) + bell(t, 0.11, 988, 1.1), 0.3, 0.2)


def wrong(r):
    t = time(0.6)
    low = tone(np.where(t < 0.2, 196.0, 147.0), "triangle") + 0.6 * tone(np.where(t < 0.2, 208.0, 156.0), "triangle")
    return 0.6 * low * curve(t, (0, 0), (0.01, 1), (0.17, 0.7), (0.2, 0), (0.22, 1), (0.6, 0))


def reveal(r):
    """Una gota, y el agua contesta."""
    t = time(2.3)
    since = t
    drop = np.sin(TAU * np.cumsum(620 + 1100 * np.minimum(since / 0.07, 1)) / RATE) * np.exp(-since * 32)
    out = 0.9 * drop
    for i, f in enumerate((294, 440, 587, 740, 880)):
        out = out + 0.55 * bell(t, 0.3 + 0.13 * i, f, 1.8)
    return room(r, out + 0.5 * breath(r, t, curve(t, (0, 600), (1.2, 2600), (2.3, 2600)), 0.5) * curve(t, (0, 0), (0.3, 0), (1, 0.7), (2.3, 0)), 1.0, 0.35)


# ── Hatsus, uno por tipo ──

def cast_enhancer(r):
    """Fuerza bruta."""
    t = time(0.7)
    return room(r, np.tanh(1.5 * (thump(t, 0, 210, 55, 0.7) + 1.3 * breath(r, t, curve(t, (0, 1100), (0.7, 240)), 1.1) * np.exp(-t * 7))), 0.4, 0.2)


def cast_transmuter(r):
    """Chisporrotea."""
    t = time(0.75)
    sparks = np.zeros_like(t)
    for at in np.sort(r.random(16) * 0.5):
        sparks += r.uniform(0.3, 1) * np.exp(-np.maximum(t - at, 0) * 90) * (t >= at)
    buzz = tone(curve(t, (0, 130), (0.75, 95)), "saw") * flame(r, t, 0.9, 60)
    return 1.6 * breath(r, t, 3400, 0.8) * np.minimum(sparks, 1.4) + 0.4 * buzz * curve(t, (0, 0), (0.02, 1), (0.75, 0)) ** 1.5


def cast_emitter(r):
    """Algo que sale disparado."""
    t = time(0.7)
    shot = tone(curve(t, (0, 900), (0.12, 420), (0.7, 120)))
    return room(r, 0.7 * shot * np.exp(-t * 7) * np.minimum(t / 0.004, 1) + 1.7 * breath(r, t, curve(t, (0, 3000), (0.7, 420)), 0.7) * curve(t, (0, 0), (0.02, 1), (0.7, 0)) ** 1.7, 0.4, 0.2)


def cast_conjurer(r):
    """Algo que no estaba y cae en la mano: metal y cadena."""
    t = time(0.85)
    out = np.zeros_like(t)
    for i, f in enumerate((523, 698, 622, 830)):
        out += (0.9 - 0.15 * i) * bell(t, 0.05 * i, f * 1.5, 0.5, ((1, 1), (2.32, 0.7), (4.25, 0.5), (6.6, 0.3)))
    return room(r, 0.7 * out + 0.4 * breath(r, t, 5200, 0.5) * np.exp(-t * 9), 0.4, 0.25)


def cast_manipulator(r):
    """Una voz que no termina de serlo."""
    t = time(0.95)
    wob = 1 + 0.03 * np.sin(TAU * 6.5 * t)
    voice = tone(curve(t, (0, 174), (0.95, 155)) * wob, "saw") + tone(curve(t, (0, 184), (0.95, 146)) * wob, "saw")
    spec = np.fft.rfft(voice)
    f = np.fft.rfftfreq(len(voice), 1 / RATE)
    mouth = sum(a * np.exp(-0.5 * ((f - c) / w) ** 2) for c, w, a in ((420, 90, 1), (1050, 130, 0.6), (2500, 220, 0.25)))
    voice = np.fft.irfft(spec * mouth, len(voice))
    return room(r, voice / np.max(np.abs(voice)) * curve(t, (0, 0), (0.12, 1), (0.6, 0.7), (0.95, 0)) + 0.4 * breath(r, t, 1300, 0.6) * curve(t, (0, 0), (0.2, 0.8), (0.95, 0)), 0.6, 0.35)


def cast_specialist(r):
    """Raro a propósito: intervalos que no casan, y una cola al revés."""
    t = time(1.0)
    odd = sum(a * tone(curve(t, (0, f), (1, f * 0.94))) for f, a in ((311, 1), (440, 0.8), (622 * 1.03, 0.5)))
    tail = breath(r, t, curve(t, (0, 400), (0.8, 4000), (1, 4000)), 0.35) * curve(t, (0, 0), (0.78, 1), (0.82, 0), (1, 0)) ** 2
    return room(r, 0.35 * odd * curve(t, (0, 0), (0.03, 1), (1, 0)) ** 1.3 + 1.0 * tail, 0.7, 0.35)


# ── Forma híbrida ──

def fusion_in(r):
    """Dos notas que se buscan hasta ser la misma, y el rugido."""
    t = time(2.0)
    near = curve(t, (0, 0), (0.75, 1), (2, 1))
    two = tone(220 * 2 ** (-0.6 * (1 - near))) + tone(220 * 2 ** (0.6 * (1 - near)))
    build = curve(t, (0, 0), (0.75, 1), (0.85, 0.3), (2, 0))
    roar = breath(r, t, curve(t, (0, 300), (0.75, 700), (0.95, 480), (2, 200)), 1.0) * flame(r, t, 0.6, 26) * curve(t, (0, 0), (0.72, 0.15), (0.8, 1), (2, 0))
    growl = tone(curve(t, (0, 60), (0.8, 92), (2, 48)), "saw") * flame(r, t, 0.7, 34) * curve(t, (0, 0), (0.74, 0), (0.82, 1), (2, 0))
    return room(r, 0.35 * two * build + 2.0 * roar + 0.6 * growl + 1.2 * thump(t, 0.76, 220, 38, 1.0), 0.8, 0.3)


def fusion_out(r):
    t = time(1.0)
    apart = curve(t, (0, 0), (1, 1))
    two = tone(220 * 2 ** (-0.7 * apart)) + tone(220 * 2 ** (0.7 * apart))
    return room(r, 0.4 * two * curve(t, (0, 0), (0.03, 1), (1, 0)) ** 1.4 + 1.2 * breath(r, t, curve(t, (0, 1500), (1, 250)), 0.8) * curve(t, (0, 0), (0.04, 1), (1, 0)) ** 1.5, 0.5, 0.25)


def strike(r):
    """Un golpe de los de todas. Tres distintos, para que una ráfaga no parezca una metralleta."""
    t = time(0.32)
    f = r.uniform(150, 200)
    return np.tanh(1.6 * (thump(t, 0, f, 62, 0.35) + 1.6 * breath(r, t, curve(t, (0, r.uniform(1500, 2300)), (0.32, 300)), 1.0) * np.exp(-t * 20)))


def heavy_ready(r):
    t = time(0.8)
    return room(r, 0.9 * bell(t, 0, 440, 0.6) + 0.5 * bell(t, 0.05, 659, 0.6) + 0.6 * breath(r, t, curve(t, (0, 700), (0.2, 2600), (0.8, 2600)), 0.5) * curve(t, (0, 0), (0.08, 1), (0.55, 0)), 0.3, 0.2)


def heavy_hit(r):
    t = time(0.9)
    return room(r, np.tanh(1.7 * (1.4 * thump(t, 0, 190, 40, 0.8) + 1.6 * breath(r, t, curve(t, (0, 1700), (0.15, 420), (0.9, 150)), 1.2) * np.exp(-t * 8))), 0.5, 0.25)


# ── Choque de Hatsus ──

def clash_ready(r):
    """Aviso corto y claro: toca soltar."""
    t = time(0.45)
    return room(r, 0.8 * bell(t, 0, 880, 0.25) + 0.9 * bell(t, 0.07, 1318, 0.3), 0.2, 0.15)


def clash_start(r):
    """Dos auras que se dan de frente: un golpe seco y un zumbido de dos notas que no casan."""
    t = time(1.3)
    hum = tone(curve(t, (0, 150), (1.3, 185)), "saw") + tone(curve(t, (0, 226), (1.3, 262)), "saw")
    crack = breath(r, t, curve(t, (0, 4200), (0.2, 1500), (1.3, 700)), 1.0) * np.exp(-t * 6)
    return room(r, np.tanh(1.4 * thump(t, 0, 170, 46, 0.5) + 1.0 * crack + 0.35 * hum * curve(t, (0, 0), (0.06, 1), (1.2, 0), (1.3, 0))), 0.5, 0.25)


def clash_beat(r):
    """Un compás acertado: metal limpio con un empujón debajo."""
    t = time(0.4)
    return room(r, 0.9 * bell(t, 0, 988, 0.25) + 0.4 * bell(t, 0, 1976, 0.15) + 0.8 * thump(t, 0, 150, 70, 0.15), 0.2, 0.12)


def clash_break(r):
    """Uno de los dos cede: revienta y se abre."""
    t = time(1.4)
    burst = breath(r, t, curve(t, (0, 900), (0.12, 2600), (1.4, 260)), 1.3) * np.exp(-t * 4.5)
    glass = sum(bell(t, 0.02 + 0.03 * i, f, 0.5) for i, f in enumerate((1046, 1568, 2093)))
    return room(r, np.tanh(1.5 * (1.5 * thump(t, 0, 200, 38, 0.8) + 1.5 * burst)) + 0.2 * glass, 0.7, 0.3)


def phone_ring(r):
    """El Teléfono: dos timbrazos cortos de tres notas, con el zumbido de quien vibra debajo."""
    t = time(1.2)
    out = np.zeros_like(t)
    for start in (0.0, 0.52):
        for i, f in enumerate((1318, 1760, 1568)):
            out += 0.5 * bell(t, start + 0.09 * i, f, 0.22, ((1, 1.0), (2, 0.35), (3, 0.12)))
        buzz = np.where((t > start) & (t < start + 0.34), 1.0, 0.0)
        out += 0.12 * tone(np.full_like(t, 155), "triangle") * np.convolve(buzz, np.ones(400) / 400, "same")
    return room(r, out, 0.15, 0.08)


def phone_pick(r):
    """Descuelga: un clic y un soplo de línea."""
    t = time(0.22)
    return room(r, 0.7 * bell(t, 0, 1480, 0.06) + 0.5 * bell(t, 0.05, 1976, 0.08) + 0.15 * breath(r, t, 2400, 0.8) * np.exp(-t * 18), 0.1, 0.1)


def phone_hang(r):
    """Cuelga: dos notas que bajan."""
    t = time(0.4)
    return room(r, 0.8 * bell(t, 0, 988, 0.12) + 0.8 * bell(t, 0.11, 659, 0.18), 0.12, 0.1)


def voice(r):
    """Una sílaba sin letras: grave, redonda y muy corta. El tono lo pone el juego, distinto para cada persona."""
    t = time(0.085)
    f = curve(t, (0, 250), (0.03, 285), (0.085, 235))
    throat = tone(f, "saw") * 0.55 + tone(f * 2.02) * 0.4 + tone(f * 3.4) * 0.16
    return throat * curve(t, (0, 0), (0.012, 1), (0.045, 0.75), (0.085, 0))


# Ruta del archivo: (función, semilla, volumen). El volumen es el de la media del sonido, en decibelios: así
# unos no tapan a otros, y lo que suena a menudo va más bajo.
SOUNDS = {
    "nen/aura_activate": (aura_on, 1, -20), "nen/aura_deactivate": (aura_off, 2, -22),
    "nen/ten_activate": (ten, 3, -20), "nen/ren_activate": (ren, 4, -16), "nen/zetsu_activate": (zetsu, 5, -20),
    "nen/ken_activate": (ken, 6, -18), "nen/ryu_activate": (ryu, 7, -19), "nen/stance_off": (stance_off, 8, -23),
    "nen/ko_ready": (ko_ready, 9, -18), "nen/ko_hit": (ko_hit, 10, -14), "nen/gyo": (gyo, 11, -22), "nen/en": (en, 12, -20),
    "nen/in_ready": (in_ready, 17, -23), "nen/prick": (prick, 18, -17), "nen/veil_break": (veil_break, 19, -18),
    "nen/collapse": (collapse, 13, -17),
    "nen/exam_correct": (correct, 14, -20), "nen/exam_wrong": (wrong, 15, -20), "nen/reveal_type": (reveal, 16, -19),
    "hatsu/enhancer": (cast_enhancer, 21, -18), "hatsu/transmuter": (cast_transmuter, 22, -20), "hatsu/emitter": (cast_emitter, 23, -19),
    "hatsu/conjurer": (cast_conjurer, 24, -21), "hatsu/manipulator": (cast_manipulator, 25, -20), "hatsu/specialist": (cast_specialist, 26, -20),
    "fusion/enter": (fusion_in, 31, -15), "fusion/leave": (fusion_out, 32, -19),
    "fusion/strike1": (strike, 33, -19), "fusion/strike2": (strike, 34, -19), "fusion/strike3": (strike, 35, -19),
    "hatsu/clash_ready": (clash_ready, 41, -21), "hatsu/clash_start": (clash_start, 42, -16),
    "hatsu/clash_beat": (clash_beat, 43, -20), "hatsu/clash_break": (clash_break, 44, -15),
    "phone/ring": (phone_ring, 51, -20), "phone/pick": (phone_pick, 52, -24), "phone/hang": (phone_hang, 53, -23), "speech/voice": (voice, 54, -22),
    "fusion/heavy_ready": (heavy_ready, 36, -21), "fusion/heavy_hit": (heavy_hit, 37, -15),
}


def render(name):
    make, seed, level = SOUNDS[name]
    x = make(np.random.default_rng(seed))
    x = x - np.mean(x)
    # Sin chasquidos: empieza y acaba en silencio.
    edge = int(0.004 * RATE)
    x[:edge] *= np.linspace(0, 1, edge)
    end = np.nonzero(np.abs(x) > np.max(np.abs(x)) * 0.002)[0][-1] + 1
    x = x[:end]
    x = settle(x, min(0.05 * RATE / len(x), 0.25))
    loud = x[np.abs(x) > np.max(np.abs(x)) * 0.05]
    x = x * 10 ** (level / 20) / np.sqrt(np.mean(loud ** 2))
    # Lo que se pase de tope se dobla con suavidad en vez de recortarse.
    return np.where(np.abs(x) > 0.7, np.sign(x) * (0.7 + 0.25 * np.tanh((np.abs(x) - 0.7) / 0.25)), x)


def save(x, path):
    path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav") as raw:
        with wave.open(raw.name, "wb") as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes((x * 32767).astype("<i2").tobytes())
        subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", raw.name, "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
                        "-c:a", "libvorbis", "-q:a", "4", str(path)], check=True)


if __name__ == "__main__":
    for name in SOUNDS:
        x = render(name)
        if "--lista" in sys.argv:
            print(f"{name:24} {len(x) / RATE:4.2f} s   media {20 * np.log10(np.sqrt(np.mean(x ** 2))):6.1f} dB   tope {np.max(np.abs(x)):.2f}")
        else:
            save(x, OUT / (name + ".ogg"))
