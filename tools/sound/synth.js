/* Lifa OS 的聲音：全部用算的，沒有錄音檔。試聽頁直接用；App 用 build.js 先算好、存成 ogg。 */
(function (root) {
'use strict';
const SR = (typeof process !== 'undefined' && process.env && +process.env.LIFA_SR) || 44100, TAU = Math.PI * 2;
const hz = m => 440 * Math.pow(2, (m - 69) / 12);
const rng = a => () => { a |= 0; a = a + 0x6D2B79F5 | 0; let t = Math.imul(a ^ a >>> 15, 1 | a); t = t + Math.imul(t ^ t >>> 7, 61 | t) ^ t; return ((t ^ t >>> 14) >>> 0) / 4294967296; };
const S = t => Math.round(t * SR);
const buf = t => new Float32Array(Math.max(1, S(t)));
const clamp = (x, a, b) => x < a ? a : x > b ? b : x;

/* ── 基本零件 ─────────────────────────── */
// 一個會自己變小聲的正弦波。t60：多久掉到聽不見
function ring(out, at, f, amp, t60, att = 0.0015, phase = 0) {
  if (f > 15000 || amp < 1e-5) return;
  const w = TAU * f / SR, r = Math.pow(10, -3 / (t60 * SR)), a = 2 * r * Math.cos(w), b = r * r;
  let y2 = Math.sin(phase - w) / r, y1 = Math.sin(phase); const n0 = S(at), na = Math.max(2, S(att)), len = Math.min(out.length - n0, S(t60 * 1.25));
  const fade = Math.min(S(0.012), len >> 1);
  for (let i = 0; i < len; i++) {
    let y; if (i === 0) y = y1; else { y = a * y1 - b * y2; y2 = y1; y1 = y; }
    let g = amp; if (i < na) g *= 0.5 - 0.5 * Math.cos(Math.PI * i / na); if (i > len - fade) g *= (len - i) / fade;
    out[n0 + i] += y * g;
  }
}
// 會滑動音高的一聲（泡泡、彈跳、滑音）
function glide(out, at, f0, f1, dur, amp, o = {}) {
  const n0 = S(at), n = Math.min(out.length - n0, S(dur)), na = S(o.att ?? 0.004), nr = S(o.rel ?? dur * 0.5), h2 = o.h2 || 0, h3 = o.h3 || 0, vib = o.vib || 0, vf = o.vf || 6, pw = o.pow || 1; let ph = 0;
  for (let i = 0; i < n; i++) {
    const t = i / n, f = f0 * Math.pow(f1 / f0, Math.pow(t, pw)) * (1 + vib * Math.sin(TAU * vf * i / SR)); ph += TAU * f / SR;
    let g = amp; if (i < na) g *= 0.5 - 0.5 * Math.cos(Math.PI * i / na); if (i > n - nr) { const k = (n - i) / nr; g *= k * k * (3 - 2 * k); }
    out[n0 + i] += g * (Math.sin(ph) + h2 * Math.sin(2 * ph) + h3 * Math.sin(3 * ph));
  }
}
// 一陣沙沙聲。f0→f1 是中心頻率，q 越大越像口哨
function hiss(out, at, dur, f0, f1, amp, o = {}) {
  const n0 = S(at), n = Math.min(out.length - n0, S(dur)), na = Math.max(8, S(o.att ?? dur * 0.25)), nr = Math.max(8, S(o.rel ?? dur * 0.6)), R = rng(o.seed || 7), q = o.q ?? 1, type = o.type || 'bp', am = o.am || 0, af = o.af || 20;
  let ic1 = 0, ic2 = 0, slow = 0; const k = 1 / q;
  for (let i = 0; i < n; i++) {
    const t = i / n, f = clamp(f0 * Math.pow(f1 / f0, t), 30, 15000), g = Math.tan(Math.PI * f / SR), a1 = 1 / (1 + g * (g + k)), a2 = g * a1, a3 = g * a2;
    const x = R() * 2 - 1, v3 = x - ic2, v1 = a1 * ic1 + a2 * v3, v2 = ic2 + a2 * ic1 + a3 * v3; ic1 = 2 * v1 - ic1; ic2 = 2 * v2 - ic2;
    let y = type === 'lp' ? v2 : type === 'hp' ? x - k * v1 - v2 : v1 * k;
    let e = amp; if (i < na) e *= 0.5 - 0.5 * Math.cos(Math.PI * i / na); if (i > n - nr) { const z = (n - i) / nr; e *= z * z; }
    if (am) { slow += (R() - 0.5 - slow) * (af / SR) * TAU; e *= 1 + am * slow * 40 * 0.05; }
    out[n0 + i] += y * e;
  }
}
// 咚：往下掉的低音，加一點中音讓手機喇叭也聽得到
function thump(out, at, f0, f1, dur, amp, seed = 3) {
  glide(out, at, f0, f1, dur, amp, { att: 0.002, rel: dur * 0.85, pow: 0.45, h2: 0.35, h3: 0.12 });
  hiss(out, at, Math.min(0.05, dur * 0.5), 900, 500, amp * 0.5, { type: 'lp', att: 0.001, rel: dur * 0.4, q: 0.7, seed });
}
const tick = (out, at, f, amp, seed = 11, t = 0.012) => { hiss(out, at, t, f, f * 0.8, amp, { q: 1.6, att: 0.0008, rel: t * 0.85, seed }); ring(out, at, f * 0.9, amp * 0.35, t * 2.2, 0.0006); };
const add = (out, b, at, g = 1) => { const n0 = S(at), n = Math.min(b.length, out.length - n0); for (let i = 0; i < n; i++) out[n0 + i] += b[i] * g; };

/* ── 三套音色 ─────────────────────────── */
const cache = new Map();
function note(tone, m, vel = 1, short = 1) {
  const key = tone + m.toFixed(2) + '/' + short; let b = cache.get(key);
  if (!b) {
    const f = hz(m);
    if (tone === 'wood') { // 木琴：琴條的泛音是 1:4:10，敲下去那一瞬間最亮
      const t = clamp(0.95 * Math.pow(523 / f, 0.62), 0.22, 1.8) * short; b = buf(t * 1.3 + 0.03);
      ring(b, 0, f, 0.92, t, 0.0016); ring(b, 0, f * 1.0012, 0.12, t * 0.8, 0.002);
      ring(b, 0, f * 3.984, 0.26 * clamp(1500 / f, 0.25, 1), t * 0.22, 0.001); ring(b, 0, f * 9.6, 0.09 * clamp(700 / f, 0, 1), t * 0.07, 0.0008);
      hiss(b, 0, 0.014, 1900, 900, 0.20, { type: 'lp', att: 0.0008, rel: 0.012, q: 0.7, seed: 5 });
    } else if (tone === 'glass') { // 玻璃：兩個很近的音一起響，會輕輕晃
      const t = clamp(1.7 * Math.pow(660 / f, 0.5), 0.5, 2.6) * Math.pow(short, 0.75); b = buf(t * 1.3 + 0.03);
      ring(b, 0, f, 0.66, t, 0.003); ring(b, 0, f * 1.0021, 0.30, t * 0.9, 0.003, 0.6);
      ring(b, 0, f * 2.0, 0.10, t * 0.45, 0.002); ring(b, 0, f * 2.76, 0.17 * clamp(1400 / f, 0.2, 1), t * 0.26, 0.0012); ring(b, 0, f * 5.4, 0.06 * clamp(900 / f, 0, 1), t * 0.1, 0.001);
      hiss(b, 0, 0.006, 5200, 4200, 0.05, { q: 1.2, att: 0.0008, rel: 0.005, seed: 9 });
    } else { // 毛氈：像蓋了一層布的小鋼琴
      const t = clamp(1.35 * Math.pow(440 / f, 0.42), 0.4, 2.2) * short; b = buf(t * 1.3 + 0.03);
      const A = [0.9, 0.36, 0.15, 0.06, 0.025, 0.012], D = [1, 0.72, 0.5, 0.36, 0.26, 0.2];
      for (let k = 0; k < 6; k++) ring(b, 0, f * (k + 1) * (1 + 0.00035 * (k + 1) * (k + 1)), A[k] * clamp(2600 / (f * (k + 1)), 0.08, 1), t * D[k], 0.007 - k * 0.0007, k * 0.4);
      hiss(b, 0, 0.035, 520, 260, 0.30, { type: 'lp', att: 0.003, rel: 0.03, q: 0.7, seed: 6 });
    }
    cache.set(key, b);
  }
  if (vel === 1) return b; const c = new Float32Array(b.length); for (let i = 0; i < b.length; i++) c[i] = b[i] * vel; return c;
}
const play = (out, tone, at, m, vel = 1, short = 1) => add(out, note(tone, m, 1, short), at, vel);
const arp = (out, tone, at, ms, gap, v0 = 0.6, v1 = 0.8, short = 1) => ms.forEach((m, i) => play(out, tone, at + i * gap, m, v0 + (v1 - v0) * i / Math.max(1, ms.length - 1), short));
function sparkle(out, at, n, span, amp, seed = 21, lo = 91) { const R = rng(seed), P = [0, 3, 5, 9, 12, 15]; for (let i = 0; i < n; i++) { const m = lo + P[Math.floor(R() * P.length)]; ring(out, at + span * (i + R() * 0.7) / n, hz(m), amp * (0.5 + 0.5 * R()) * (1 - i / n * 0.5), 0.32, 0.002); } }
// 金屬小圓片
const coin = (out, at, f, amp) => { ring(out, at, f, amp, 0.30, 0.001); ring(out, at, f * 1.505, amp * 0.5, 0.2, 0.001); ring(out, at, f * 2.32, amp * 0.28, 0.12, 0.0008); hiss(out, at, 0.006, 5000, 4200, amp * 0.3, { q: 1, att: 0.0006, rel: 0.005, seed: 31 }); };
const bloop = (out, at, f, amp, d = 0.055) => glide(out, at, f, f * 2.1, d, amp, { att: 0.006, rel: d * 0.6, pow: 1.4 });

/* ── 空間感 ─────────────────────────── */
function room(L, R, wet, t60 = 0.9, damp = 0.38, loop = false) {
  const LEN = [1116, 1188, 1277, 1356], AP = [556, 341], n = L.length;
  const mk = sp => ({ c: LEN.map(l => ({ b: new Float32Array(l + sp), i: 0, z: 0, g: Math.pow(10, -3 * (l + sp) / (t60 * SR)) })), a: AP.map(l => ({ b: new Float32Array(l + sp), i: 0 })) });
  const A = mk(0), B = mk(23); let hp = 0; const pre = new Float32Array(S(0.011)); let pi = 0;
  const run = (st, x) => { let y = 0; for (const c of st.c) { const o = c.b[c.i]; c.z += (o - c.z) * (1 - damp); c.b[c.i] = x + c.z * c.g; if (++c.i >= c.b.length) c.i = 0; y += o; } for (const a of st.a) { const o = a.b[a.i], v = y + o * 0.5; a.b[a.i] = v; y = o - v * 0.5; if (++a.i >= a.b.length) a.i = 0; } return y; };
  for (let pass = loop ? 0 : 1; pass < 2; pass++) for (let i = 0; i < n; i++) {
    const x0 = (L[i] + R[i]) * 0.5; hp += (x0 - hp) * 0.03; const x = pre[pi]; pre[pi] = (x0 - hp) * 0.28; if (++pi >= pre.length) pi = 0;
    const l = run(A, x), r = run(B, x); if (pass) { L[i] += l * wet; R[i] += r * wet; }
  }
}
// 音量對齊：看最大聲的 50 毫秒，低音打折（手機喇叭放不出來）
function loud(b) { let hp = 0, e = 0, best = 0; const w = S(0.05), q = new Float32Array(w); let k = 0; for (let i = 0; i < b.length; i++) { hp += (b[i] - hp) * 0.045; const y = b[i] - hp, p = y * y; e += p - q[k]; q[k] = p; if (++k >= w) k = 0; if (e > best) best = e; } return Math.sqrt(best / w); }
function full(b) { let e = 0, best = 0, k = 0; const w = S(0.05), q = new Float32Array(w); for (let i = 0; i < b.length; i++) { const p = b[i] * b[i]; e += p - q[k]; q[k] = p; if (++k >= w) k = 0; if (e > best) best = e; } return Math.sqrt(best / w); }
function finish(m, target, wet = 0.10, t60 = 0.7, tail = 0.35) {
  const n = m.length + S(tail), L = new Float32Array(n), R = new Float32Array(n); L.set(m); R.set(m);
  room(L, R, wet, t60); return norm(L, R, target);
}
function norm(L, R, target, cap = 0.86) {
  const mono = new Float32Array(L.length); let pk = 0; for (let i = 0; i < L.length; i++) { mono[i] = (L[i] + R[i]) * 0.5; pk = Math.max(pk, Math.abs(L[i]), Math.abs(R[i])); }
  const g = Math.min(target / (Math.max(loud(mono), full(mono) * 0.72) || 1), cap / (pk || 1)), f = Math.min(S(0.02), L.length >> 2); const lim = target * 4.4, soft = pk * g > lim; for (let i = 0; i < L.length; i++) { const e = i > L.length - f ? (L.length - i) / f : 1; let l = L[i] * g * e, r = R[i] * g * e; if (soft) { l = lim * Math.tanh(l / lim); r = lim * Math.tanh(r / lim); } L[i] = l; R[i] = r; }
  return { l: L, r: R };
}

/* ── 音效 ─────────────────────────── 每個：長度、音量、畫聲音的函式 */
// 全部用同一個五聲音階（C D E G A），和島上的音樂疊在一起也不打架
const CUES = {
  tap: [0.35, 0.070, (o, t, v) => { play(o, t, 0, [79, 81, 76][v % 3], 0.9, 0.34); }],
  back: [0.45, 0.075, (o, t) => { play(o, t, 0, 79, 0.75, 0.38); play(o, t, 0.062, 74, 0.8, 0.45); }],
  open: [0.6, 0.085, (o, t) => { hiss(o, 0, 0.16, 900, 2600, 0.05, { q: 0.8, att: 0.06, rel: 0.08 }); arp(o, t, 0, [72, 79, 84], 0.052, 0.5, 0.85, 0.5); }],
  tab: [0.35, 0.070, (o, t, v) => { play(o, t, 0, [84, 81][v % 2], 0.8, 0.3); play(o, t, 0.028, [88, 86][v % 2], 0.35, 0.3); }],
  on: [0.4, 0.080, (o, t) => { tick(o, 0, 1500, 0.22); play(o, t, 0.012, 76, 0.6, 0.35); play(o, t, 0.07, 81, 0.85, 0.45); }],
  off: [0.4, 0.075, (o, t) => { tick(o, 0, 1300, 0.22); play(o, t, 0.012, 81, 0.6, 0.35); play(o, t, 0.07, 76, 0.8, 0.45); }],
  slide: [1.0, 0.070, (o, t) => { [72, 74, 76, 79, 81, 84, 86, 88].forEach((m, i) => play(o, t, i * 0.082, m, 0.5 + i * 0.03, 0.26)); }],
  hold: [0.5, 0.075, (o, t) => { glide(o, 0, 320, 560, 0.15, 0.35, { att: 0.05, rel: 0.05, h2: 0.2 }); play(o, t, 0.14, 84, 0.8, 0.4); play(o, t, 0.165, 88, 0.45, 0.4); }],
  type: [1.2, 0.052, (o, t, v) => { const R = rng(40 + v); let a = 0; for (let i = 0; i < 8; i++) { tick(o, a, 1500 + R() * 700, 0.10 + R() * 0.05, 50 + i, 0.011); play(o, t, a, [79, 81, 84, 86][Math.floor(R() * 4)], 0.30, 0.18); a += 0.085 + R() * 0.045; } }],
  nope: [0.5, 0.070, (o, t) => { play(o, t, 0, 65, 0.8, 0.35); play(o, t, 0.1, 62, 0.75, 0.45); }],
  undo: [0.55, 0.075, (o, t) => { hiss(o, 0, 0.2, 2600, 800, 0.07, { q: 0.9, att: 0.03, rel: 0.12 }); play(o, t, 0.02, 84, 0.6, 0.4); play(o, t, 0.09, 81, 0.6, 0.4); play(o, t, 0.16, 76, 0.7, 0.5); }],

  check: [0.9, 0.105, (o, t) => { play(o, t, 0, 79, 0.62, 0.5); play(o, t, 0.075, 84, 0.95, 0.9); ring(o, 0.14, hz(96), 0.10, 0.4, 0.004); }],
  stamp: [0.8, 0.110, (o, t) => { thump(o, 0, 270, 130, 0.1, 0.62); ring(o, 0, 390, 0.26, 0.08); ring(o, 0, 620, 0.12, 0.05); play(o, t, 0.1, 84, 0.62, 0.8); play(o, t, 0.13, 88, 0.3, 0.8); }],
  stampBig: [1.9, 0.135, (o, t) => { hiss(o, 0, 0.07, 1200, 600, 0.12, { att: 0.05, rel: 0.015 }); thump(o, 0.07, 250, 92, 0.19, 0.9); ring(o, 0.07, 330, 0.36, 0.12); ring(o, 0.07, 520, 0.2, 0.07); arp(o, t, 0.2, [72, 76, 79, 84, 88], 0.062, 0.5, 0.85, 1); sparkle(o, 0.5, 6, 0.6, 0.10); }],
  streak: [2.0, 0.125, (o, t) => { arp(o, t, 0, [72, 74, 76, 79, 81, 84], 0.066, 0.5, 0.8, 0.6); [84, 88, 91].forEach((m, i) => play(o, t, 0.43 + i * 0.012, m, 0.6, 1.2)); play(o, t, 0.43, 60, 0.4, 1); sparkle(o, 0.55, 8, 0.8, 0.09, 22); }],
  dayend: [4.2, 0.110, (o, t) => { arp(o, t, 0, [65, 69, 72, 76], 0.12, 0.5, 0.65, 1.3); arp(o, t, 0.86, [67, 71, 74, 79], 0.12, 0.5, 0.6, 1.3); arp(o, t, 1.78, [60, 67, 72, 74, 76, 79, 84], 0.095, 0.5, 0.62, 1.7); sparkle(o, 2.6, 5, 0.9, 0.05, 23); }],

  coinIn: [0.7, 0.085, o => { coin(o, 0, 2093, 0.5); coin(o, 0.052, 2349, 0.55); coin(o, 0.125, 2793, 0.6); }],
  coinOut: [0.7, 0.075, o => { hiss(o, 0, 0.12, 1400, 900, 0.10, { q: 0.7, att: 0.02 }); coin(o, 0.05, 2637, 0.45); coin(o, 0.14, 2093, 0.4); thump(o, 0.23, 420, 260, 0.06, 0.14); }],
  gacha: [3.9, 0.115, (o, t) => { crank(o); dropCapsule(o, 1.5); pop(o, 2.25); arp(o, t, 2.31, [79, 84, 88], 0.07, 0.6, 0.85, 1); sparkle(o, 2.45, 5, 0.5, 0.08, 24); }],
  gachaRare: [6.4, 0.125, (o, t) => { crank(o); dropCapsule(o, 1.5); for (let i = 0; i < 22; i++) play(o, t, 2.25 + i * 0.062, [72, 76, 79, 76][i % 4] + (i > 13 ? 5 : 0), 0.10 + 0.022 * i, 0.3); hiss(o, 2.2, 1.45, 600, 3200, 0.10, { q: 1.2, att: 1.2, rel: 0.1 }); pop(o, 4.0); arp(o, t, 4.06, [72, 76, 79, 84, 88, 91, 96], 0.055, 0.55, 0.9, 1.2); [72, 79, 84, 88].forEach(m => play(o, t, 4.5, m, 0.5, 1.5)); sparkle(o, 4.55, 16, 1.4, 0.10, 25); }],
  wheel: [4.6, 0.095, (o, t) => { let a = 0, g = 0.045; for (let i = 0; i < 27; i++) { tick(o, a, 1250, 0.6, 60 + i, 0.016); ring(o, a, 620, 0.35, 0.04); a += g; g *= 1.088; } play(o, t, a - g * 0.2, 84, 0.8, 1); play(o, t, a - g * 0.2 + 0.09, 88, 0.7, 1); }],
  chest: [2.0, 0.115, (o, t) => { tick(o, 0, 1100, 0.7, 70, 0.02); ring(o, 0, 1480, 0.2, 0.08); const R = rng(8); let a = 0.14; for (let i = 0; i < 34; i++) { const f = 480 + 380 * i / 34 + R() * 60; ring(o, a, f, 0.10 + 0.08 * Math.sin(Math.PI * i / 34), 0.02, 0.001); a += 0.017 - 0.006 * i / 34; } thump(o, 0.62, 180, 95, 0.1, 0.45); arp(o, t, 0.68, [76, 79, 84, 88, 91], 0.055, 0.5, 0.8, 1.1); sparkle(o, 0.85, 8, 0.8, 0.09, 26); }],
  brew: [2.6, 0.100, (o, t) => { const R = rng(12); for (let i = 0; i < 15; i++) bloop(o, 0.02 + i * 0.09 + R() * 0.05, 230 + R() * 330, 0.28 + R() * 0.2, 0.045 + R() * 0.03); hiss(o, 1.38, 0.5, 700, 2600, 0.2, { q: 0.6, att: 0.05, rel: 0.4 }); [69, 76, 81, 84].forEach((m, i) => play(o, t, 1.46 + i * 0.05, m, 0.6, 1.2)); }],
  hit: [0.7, 0.115, (o, t) => { thump(o, 0, 330, 160, 0.09, 0.55); glide(o, 0.012, 520, 250, 0.26, 0.5, { vib: 0.09, vf: 17, h2: 0.3, rel: 0.2 }); hiss(o, 0, 0.09, 700, 380, 0.3, { q: 1.4, att: 0.004 }); play(o, t, 0.02, 67, 0.4, 0.4); }],
  ship: [2.6, 0.110, (o, t) => { hiss(o, 0, 0.9, 500, 900, 0.09, { q: 0.7, att: 0.4, am: 1 }); play(o, 'felt', 0.05, 60, 0.7, 1.2); play(o, 'felt', 0.42, 67, 0.8, 1.4); thump(o, 0.86, 190, 110, 0.09, 0.35); arp(o, t, 0.95, [72, 76, 79, 81, 84], 0.085, 0.5, 0.75, 1); }],

  water: [2.1, 0.080, o => { pour(o, 0, 1.6, 700, 1500, 0.34, 3); bloop(o, 1.66, 420, 0.5, 0.07); bloop(o, 1.78, 560, 0.3, 0.05); }],
  tea: [2.3, 0.070, o => { pour(o, 0, 1.65, 1300, 2500, 0.26, 4); ring(o, 1.78, 1870, 0.35, 0.28, 0.001); ring(o, 1.78, 3140, 0.14, 0.16, 0.001); ring(o, 1.86, 1870, 0.12, 0.2, 0.001); }],
  kibble: [1.6, 0.085, o => { const R = rng(14); for (let i = 0; i < 90; i++) { const a = Math.pow(R(), 0.8) * 1.15, e = Math.sin(Math.PI * clamp(a / 1.2, 0, 1)); tick(o, a, 2100 + R() * 2200, (0.18 + R() * 0.25) * (0.35 + e), 100 + i, 0.006); if (i % 3 === 0) ring(o, a, 880 + R() * 60, 0.10 * e, 0.10, 0.001); } }],
  fridge: [1.3, 0.090, o => { hiss(o, 0, 0.13, 400, 1100, 0.3, { q: 0.8, att: 0.06, rel: 0.05 }); thump(o, 0.12, 300, 170, 0.11, 0.42); ring(o, 0.12, 520, 0.12, 0.07); for (const [k, a] of [[2, 0.035], [4, 0.030], [6, 0.018]]) glide(o, 0.2, 60 * k, 60 * k, 0.95, a, { att: 0.2, rel: 0.5 }); ring(o, 0.34, 2210, 0.16, 0.26); ring(o, 0.34, 3570, 0.06, 0.14); ring(o, 0.43, 2480, 0.09, 0.2); }],
  hanger: [0.9, 0.075, o => { hiss(o, 0, 0.2, 3000, 4200, 0.10, { q: 2, att: 0.08, am: 1 }); [0.17, 0.23, 0.33].forEach((a, i) => { ring(o, a, 2150 + i * 90, 0.22 - i * 0.05, 0.2, 0.001); ring(o, a, 3320 + i * 60, 0.12 - i * 0.03, 0.13, 0.001); tick(o, a, 2600, 0.2, 80 + i); }); }],
  broom: [1.2, 0.070, o => { for (const [a, f] of [[0, 1], [0.42, 0.88]]) { hiss(o, a, 0.32, 1500 * f, 3000 * f, 0.4, { q: 0.7, att: 0.14, rel: 0.16, am: 1.5, seed: 15 + a * 10 }); hiss(o, a + 0.02, 0.26, 420, 640, 0.18, { q: 0.8, att: 0.12, rel: 0.1, seed: 17 }); } }],
  page: [0.6, 0.075, o => { hiss(o, 0, 0.24, 1300, 3600, 0.32, { q: 0.75, att: 0.15, rel: 0.07, am: 1, seed: 18 }); hiss(o, 0.235, 0.05, 2200, 1100, 0.4, { q: 0.8, att: 0.004, rel: 0.045, seed: 19 }); }],
  shutter: [0.5, 0.085, o => { tick(o, 0, 1900, 0.7, 90, 0.014); thump(o, 0.004, 300, 210, 0.035, 0.3); tick(o, 0.085, 1500, 0.6, 91, 0.018); hiss(o, 0.09, 0.09, 2500, 3400, 0.08, { q: 3, att: 0.02 }); }],
  basket: [0.8, 0.090, (o, t) => { hiss(o, 0, 0.12, 900, 500, 0.12, { q: 0.8, att: 0.09 }); thump(o, 0.12, 260, 150, 0.08, 0.55); hiss(o, 0.13, 0.14, 1500, 900, 0.2, { q: 1.2, att: 0.004, am: 1.5, seed: 20 }); play(o, t, 0.2, 81, 0.5, 0.5); }],

  shuffle: [1.7, 0.080, o => { const R = rng(16); for (const s of [0, 0.62]) { let a = s; for (let i = 0; i < 26; i++) { tick(o, a, 2300 + R() * 700, 0.35 + 0.3 * Math.sin(Math.PI * i / 26), 120 + i, 0.007); a += 0.011 + 0.010 * Math.abs(i - 13) / 13; } hiss(o, a, 0.12, 1600, 2600, 0.14, { q: 0.8, att: 0.07 }); } thump(o, 1.32, 460, 320, 0.045, 0.2); tick(o, 1.32, 1500, 0.4, 150, 0.012); }],
  flip: [2.0, 0.095, (o, t) => { hiss(o, 0, 0.1, 1800, 3400, 0.28, { q: 0.8, att: 0.07, rel: 0.03 }); thump(o, 0.1, 330, 220, 0.045, 0.35); [69, 76, 81, 88].forEach((m, i) => play(o, t === 'wood' ? 'glass' : t, 0.17 + i * 0.07, m, 0.5 - i * 0.05, 1.4)); }],
  crystal: [2.8, 0.085, o => { [84, 91, 93, 96].forEach((m, i) => play(o, 'glass', i * 0.13, m, 0.6 - i * 0.08, 1.8)); sparkle(o, 0.6, 7, 1.2, 0.05, 27, 96); }],
  proof: [1.2, 0.095, (o, t) => { hiss(o, 0, 0.16, 1500, 2900, 0.26, { q: 0.8, att: 0.1, rel: 0.05, seed: 28 }); play(o, t, 0.18, 81, 0.6, 0.6); play(o, t, 0.25, 84, 0.6, 0.7); play(o, t, 0.32, 88, 0.75, 0.9); }],
  breath: [8.4, 0.060, o => { hiss(o, 0, 3.4, 420, 1000, 0.30, { q: 0.9, att: 3.0, rel: 0.4 }); hiss(o, 3.9, 4.2, 950, 330, 0.30, { q: 0.9, att: 0.5, rel: 3.6, seed: 29 }); for (const [m, a] of [[60, 0.10], [67, 0.08], [72, 0.05]]) { glide(o, 0, hz(m), hz(m), 8.2, a, { att: 3.4, rel: 4.4 }); glide(o, 0, hz(m) * 1.003, hz(m) * 1.003, 8.2, a * 0.7, { att: 3.4, rel: 4.4 }); } }],

  rPill: [2.8, 0.120, (o, t) => { for (const a of [0, 1.15]) { play(o, t, a, 76, 0.7, 0.9); play(o, t, a + 0.16, 79, 0.75, 0.9); play(o, t, a + 0.32, 84, 0.9, 1.3); bloop(o, a + 0.6, 520, 0.18); bloop(o, a + 0.7, 680, 0.12); } }],
  rEvent: [2.6, 0.120, (o, t) => { [72, 79, 76, 84].forEach((m, i) => play(o, t, i * 0.21, m, 0.75, 1.1)); play(o, t, 1.05, 84, 0.55, 1.1); play(o, t, 1.05, 76, 0.45, 1.1); }],
  rTimer: [2.8, 0.125, (o, t) => { for (const a of [0, 1.0]) { [0, 0.17, 0.34].forEach((d, i) => play(o, t, a + d, 88, 0.8, 0.6)); play(o, t, a + 0.51, 91, 0.9, 1.2); } }],
  rHer: [3.4, 0.095, o => { flute(o, 0, 69, 0.42, 0.5); flute(o, 0.40, 76, 0.55, 0.5); flute(o, 0.93, 74, 1.3, 0.45); bloop(o, 1.5, 460, 0.10, 0.07); bloop(o, 1.66, 600, 0.08, 0.06); }],

  rise: [3.05, 0.110, (o, t) => { const ladder = [48, 55, 60, 62, 64, 67, 69, 72, 74, 76, 79, 81, 84, 86, 88, 91, 93, 96]; let a = 0, i = 0; while (a < 2.93) { const x = a / 3, k = Math.min(ladder.length - 1, Math.floor(Math.pow(x, 1.05) * ladder.length)); play(o, t, a, ladder[k] + (i % 2 && k > 3 ? (k < 14 ? 12 : 0) : 0), 0.30 + 0.50 * x, 0.55); a += 0.20 - 0.135 * x; i++; } hiss(o, 0, 3.0, 480, 3600, 0.11, { q: 1.3, att: 2.8, rel: 0.12 }); swell(o, 0, [60, 67, 72, 76], 3.0, 0.16); }],
  fall: [0.7, 0.070, (o, t) => { play(o, t, 0, 76, 0.5, 0.5); play(o, t, 0.08, 72, 0.5, 0.5); play(o, t, 0.16, 67, 0.55, 0.7); }],
  // ── 13.0 補齊的 ──
  note: [1.2, 0.085, (o, t) => { play(o, t, 0, 79, 1, 0.9); }],
  notes: [0.45, 0.070, (o, t) => { play(o, t, 0, 79, 1, 0.36); }],
  pop: [0.4, 0.075, (o, t) => { glide(o, 0, 430, 880, 0.05, 0.5, { att: 0.003, rel: 0.03, pow: 1.5 }); play(o, t, 0.03, 84, 0.45, 0.35); }],
  sheet_up: [0.6, 0.070, (o, t) => { hiss(o, 0, 0.2, 420, 1500, 0.20, { q: 0.7, att: 0.09, rel: 0.1 }); play(o, t, 0.05, 72, 0.5, 0.4); play(o, t, 0.1, 79, 0.6, 0.5); }],
  sheet_down: [0.5, 0.062, (o, t) => { hiss(o, 0, 0.17, 1500, 420, 0.20, { q: 0.7, att: 0.04, rel: 0.11 }); play(o, t, 0.05, 74, 0.45, 0.35); play(o, t, 0.1, 67, 0.5, 0.45); }],
  fold_open: [0.4, 0.065, (o, t) => { play(o, t, 0, 76, 0.55, 0.3); play(o, t, 0.045, 81, 0.75, 0.38); }],
  fold_close: [0.4, 0.060, (o, t) => { play(o, t, 0, 81, 0.5, 0.3); play(o, t, 0.045, 76, 0.65, 0.38); }],
  ring: [0.8, 0.085, (o, t) => { hiss(o, 0, 0.22, 700, 2400, 0.12, { q: 0.8, att: 0.1, rel: 0.1 }); arp(o, t, 0, [72, 76, 79, 84, 88], 0.034, 0.45, 0.75, 0.5); }],
  turn: [0.2, 0.060, (o, t) => { tick(o, 0, 1300, 0.35, 41, 0.012); play(o, t, 0, 84, 0.5, 0.16); }],
  pull: [0.6, 0.060, (o, t) => { glide(o, 0, 250, 500, 0.24, 0.4, { att: 0.06, rel: 0.1, h2: 0.15 }); play(o, t, 0.2, 79, 0.5, 0.5); }],
  focus: [0.22, 0.045, (o, t) => { tick(o, 0, 1800, 0.12, 42, 0.008); play(o, t, 0, 88, 0.6, 0.14); }],
  pick: [0.4, 0.072, (o, t) => { play(o, t, 0, 79, 0.6, 0.35); play(o, t, 0.034, 84, 0.8, 0.42); }],
  drag: [0.35, 0.065, (o, t) => { glide(o, 0, 300, 470, 0.08, 0.45, { att: 0.006, rel: 0.05, h2: 0.2 }); play(o, t, 0.02, 81, 0.35, 0.25); }],
  drop: [0.45, 0.075, (o, t) => { thump(o, 0, 330, 190, 0.07, 0.45); play(o, t, 0.02, 72, 0.6, 0.4); }],
  search: [0.5, 0.068, (o, t) => { hiss(o, 0, 0.12, 1800, 3000, 0.10, { q: 1, att: 0.05 }); play(o, t, 0.02, 84, 0.6, 0.35); play(o, t, 0.1, 88, 0.7, 0.45); }],
  uncheck: [0.5, 0.065, (o, t) => { play(o, t, 0, 84, 0.5, 0.35); play(o, t, 0.07, 79, 0.6, 0.45); }],
  step: [0.7, 0.095, (o, t) => { play(o, t, 0, 76, 0.55, 0.5); play(o, t, 0.06, 79, 0.65, 0.55); play(o, t, 0.12, 84, 0.8, 0.7); }],
  save: [0.9, 0.095, (o, t) => { thump(o, 0, 300, 170, 0.07, 0.4); play(o, t, 0.05, 72, 0.5, 0.7); play(o, t, 0.1, 79, 0.6, 0.7); play(o, t, 0.16, 84, 0.7, 0.8); }],
  delete: [0.7, 0.070, (o, t) => { for (const [a, f] of [[0, 1900], [0.07, 2500], [0.13, 1600]]) hiss(o, a, 0.09, f, f * 0.7, 0.35, { q: 0.9, att: 0.012, rel: 0.06, am: 2, seed: 60 + Math.round(a * 100) }); play(o, t, 0.16, 72, 0.45, 0.4); play(o, t, 0.24, 67, 0.5, 0.5); }],
  level: [2.8, 0.130, (o, t) => { arp(o, t, 0, [67, 72, 76, 79], 0.095, 0.55, 0.75, 0.7); [84, 88, 91].forEach((m, i) => play(o, t, 0.42 + i * 0.014, m, 0.62, 1.5)); play(o, t, 0.42, 60, 0.5, 1.4); play(o, t, 0.42, 72, 0.4, 1.4); play(o, t, 0.62, 96, 0.35, 1.2); sparkle(o, 0.55, 12, 1.1, 0.09, 61); }],
  achieve: [3.4, 0.130, (o, t) => { thump(o, 0, 240, 130, 0.12, 0.6); for (const [a, m] of [[0, 72], [0.13, 72], [0.26, 79], [0.42, 76], [0.55, 79]]) { play(o, t, a, m, 0.65, 0.6); play(o, t, a, m - 12, 0.35, 0.6); } thump(o, 0.72, 260, 120, 0.15, 0.7); [72, 76, 79, 84, 88].forEach((m, i) => play(o, t, 0.72 + i * 0.02, m, 0.55, 1.7)); play(o, t, 0.72, 60, 0.5, 1.6); sparkle(o, 0.9, 16, 1.5, 0.10, 62); }],
  fanfare: [2.4, 0.125, (o, t) => { arp(o, t, 0, [72, 76, 79], 0.09, 0.6, 0.7, 0.6); [76, 79, 84, 88].forEach((m, i) => play(o, t, 0.29 + i * 0.016, m, 0.55, 1.4)); play(o, t, 0.29, 60, 0.4, 1.3); sparkle(o, 0.42, 8, 0.9, 0.09, 63); }],
  glow: [1.6, 0.105, (o, t) => { arp(o, t, 0, [72, 76, 79, 84], 0.055, 0.5, 0.65, 1.2); ring(o, 0.24, hz(96), 0.08, 0.6, 0.006); }],
  soft: [1.2, 0.070, (o, t) => { play(o, t, 0, 74, 0.55, 1.1); play(o, t, 0.1, 81, 0.45, 1.1); }],
  ticket: [0.8, 0.085, (o, t) => { hiss(o, 0, 0.16, 2600, 3800, 0.4, { q: 0.8, att: 0.02, rel: 0.05, am: 2.5, seed: 64 }); play(o, t, 0.17, 86, 0.6, 0.5); play(o, t, 0.24, 91, 0.75, 0.7); }],
  gacha_turn: [2.05, 0.100, o => { crank(o); dropCapsule(o, 1.5); }],
  gacha_open: [1.5, 0.115, (o, t) => { pop(o, 0); arp(o, t, 0.06, [79, 84, 88], 0.07, 0.6, 0.85, 1); sparkle(o, 0.2, 5, 0.5, 0.08, 24); }],
  gacha_good: [2.2, 0.125, (o, t) => { pop(o, 0); arp(o, t, 0.06, [74, 79, 83, 86, 91], 0.06, 0.55, 0.85, 1.1); [79, 86, 91].forEach(m => play(o, t, 0.42, m, 0.45, 1.3)); sparkle(o, 0.4, 10, 0.9, 0.09, 65); }],
  gacha_rare: [4.6, 0.130, (o, t) => { for (let i = 0; i < 22; i++) play(o, t, i * 0.062, [72, 76, 79, 76][i % 4] + (i > 13 ? 5 : 0), 0.10 + 0.022 * i, 0.3); hiss(o, 0, 1.45, 600, 3200, 0.10, { q: 1.2, att: 1.2, rel: 0.1 }); pop(o, 1.7); arp(o, t, 1.76, [72, 76, 79, 84, 88, 91, 96], 0.055, 0.55, 0.9, 1.2); [72, 79, 84, 88].forEach(m => play(o, t, 2.2, m, 0.5, 1.5)); sparkle(o, 2.25, 16, 1.4, 0.10, 25); }],
  wheel_tick: [0.12, 0.085, o => { tick(o, 0, 1250, 0.6, 60, 0.016); ring(o, 0, 620, 0.35, 0.04); }],
  wheel_stop: [1.6, 0.115, (o, t) => { play(o, t, 0, 84, 0.8, 1); play(o, t, 0.09, 88, 0.7, 1); play(o, t, 0.18, 91, 0.75, 1.2); sparkle(o, 0.3, 5, 0.5, 0.08, 66); }],
  brew_done: [1.6, 0.110, (o, t) => { hiss(o, 0, 0.5, 700, 2600, 0.2, { q: 0.6, att: 0.05, rel: 0.4 }); [69, 76, 81, 84].forEach((m, i) => play(o, t, 0.08 + i * 0.05, m, 0.6, 1.2)); }],
  hit_big: [1.2, 0.135, (o, t) => { hiss(o, 0, 0.05, 3200, 1500, 0.5, { q: 0.7, att: 0.002, seed: 67 }); thump(o, 0.02, 380, 140, 0.13, 0.8); glide(o, 0.04, 620, 210, 0.38, 0.5, { vib: 0.10, vf: 15, h2: 0.3, rel: 0.3 }); play(o, t, 0.05, 72, 0.5, 0.6); play(o, t, 0.1, 79, 0.5, 0.7); play(o, t, 0.15, 84, 0.55, 0.8); }],
  boss_down: [3.6, 0.130, (o, t) => { for (let i = 0; i < 5; i++) glide(o, i * 0.11, 560 - i * 70, 300 - i * 36, 0.13, 0.42, { vib: 0.08, vf: 16, h2: 0.3, rel: 0.08 }); thump(o, 0.62, 320, 110, 0.2, 0.9); arp(o, t, 0.86, [72, 76, 79, 84], 0.09, 0.6, 0.8, 0.8); [76, 79, 84, 88].forEach((m, i) => play(o, t, 1.26 + i * 0.016, m, 0.6, 1.6)); play(o, t, 1.26, 60, 0.5, 1.5); sparkle(o, 1.4, 14, 1.3, 0.10, 68); }],
  ally: [1.9, 0.100, (o, t) => { hiss(o, 0, 0.3, 600, 2600, 0.16, { q: 0.8, att: 0.18, rel: 0.1 }); [69, 76, 81, 88].forEach((m, i) => play(o, t, 0.16 + i * 0.07, m, 0.6, 1.3)); }],
  ship_go: [2.0, 0.100, (o, t) => { hiss(o, 0, 0.34, 420, 900, 0.3, { q: 0.8, att: 0.12, rel: 0.18, am: 2, seed: 69 }); [60, 67, 72, 79].forEach((m, i) => play(o, i < 2 ? 'felt' : t, 0.2 + i * 0.17, m, 0.65, 1.2)); hiss(o, 0.9, 0.8, 700, 500, 0.10, { q: 0.6, att: 0.3, rel: 0.4, am: 1, seed: 70 }); }],
  pass: [1.7, 0.115, (o, t) => { thump(o, 0, 300, 160, 0.08, 0.5); coin(o, 0.06, 2093, 0.25); arp(o, t, 0.1, [76, 79, 84, 88], 0.06, 0.55, 0.8, 1); sparkle(o, 0.32, 6, 0.6, 0.08, 71); }],
  bounty: [0.9, 0.100, (o, t) => { hiss(o, 0, 0.2, 1500, 3000, 0.45, { q: 0.8, att: 0.03, rel: 0.06, am: 2.4, seed: 72 }); thump(o, 0.24, 360, 200, 0.08, 0.5); ring(o, 0.24, 560, 0.2, 0.07); play(o, t, 0.3, 79, 0.5, 0.6); }],
  gift: [1.4, 0.105, (o, t) => { hiss(o, 0, 0.18, 2000, 3400, 0.28, { q: 0.9, att: 0.1, rel: 0.06, am: 1.4, seed: 73 }); pop(o, 0.18); arp(o, t, 0.24, [79, 84, 88], 0.06, 0.6, 0.8, 0.9); }],
  fate: [1.7, 0.085, (o, t) => { glide(o, 0, 420, 760, 0.5, 0.18, { att: 0.2, rel: 0.25, vib: 0.02, vf: 5 }); [88, 84, 91, 88].forEach((m, i) => play(o, t, 0.12 + i * 0.13, m, 0.55, 0.9)); }],
  litter: [1.4, 0.070, o => { for (const a of [0, 0.52]) { hiss(o, a, 0.36, 900, 1900, 0.45, { q: 0.7, att: 0.1, rel: 0.14, am: 3, af: 60, seed: 74 + a * 10 }); const R = rng(75 + a * 10); for (let i = 0; i < 26; i++) tick(o, a + R() * 0.34, 1500 + R() * 1800, 0.10 + R() * 0.12, 160 + i, 0.006); } thump(o, 1.02, 420, 280, 0.05, 0.25); }],
  cat: [0.9, 0.090, o => { vowel(o, 0, 560, 800, 0.16, 'i', 0.4, { att: 0.03, rel: 0.03, tilt: 0.8, shift: 1.15 }); vowel(o, 0.13, 800, 520, 0.38, 'a', 0.5, { att: 0.03, rel: 0.22, tilt: 0.85, shift: 1.2, vib: 0.012, pow: 1.4 }); }],
  dog: [0.8, 0.095, o => { for (const [a, g] of [[0, 1], [0.24, 0.85]]) { hiss(o, a, 0.03, 900, 500, 0.4 * g, { type: 'lp', att: 0.002, seed: 76 }); vowel(o, a, 330, 210, 0.12, 'o', 0.7 * g, { att: 0.006, rel: 0.08, tilt: 0.45, h: 16 }); } }],
  rabbit: [0.9, 0.065, (o, t) => { [0, 0.13, 0.34, 0.47].forEach((a, i) => { thump(o, a, 420, 260, 0.045, 0.3 - i * 0.03, 77 + i); }); play(o, t, 0.6, 91, 0.35, 0.3); play(o, t, 0.66, 93, 0.3, 0.3); }],
  dish: [0.8, 0.075, o => { [[0, 1], [0.12, 0.6]].forEach(([a, g]) => { ring(o, a, 1650, 0.3 * g, 0.3, 0.001); ring(o, a, 2790, 0.16 * g, 0.2, 0.001); ring(o, a, 4120, 0.07 * g, 0.1, 0.001); tick(o, a, 2400, 0.2 * g, 78); }); }],
  pencil: [0.9, 0.055, o => { const R = rng(79); [0, 0.12, 0.21, 0.36, 0.46, 0.55].forEach((a, i) => hiss(o, a, 0.07 + R() * 0.05, 2600 + R() * 900, 3300 + R() * 700, 0.4, { q: 1.1, att: 0.02, rel: 0.03, am: 2, af: 90, seed: 80 + i })); }],
  pill: [0.8, 0.085, (o, t) => { tick(o, 0, 2300, 0.6, 86, 0.012); glide(o, 0.004, 700, 360, 0.03, 0.35, { att: 0.001, rel: 0.025 }); bloop(o, 0.2, 430, 0.35, 0.07); bloop(o, 0.3, 560, 0.25, 0.06); play(o, t, 0.4, 84, 0.5, 0.5); }],
  wash: [1.4, 0.070, o => { pour(o, 0, 0.95, 900, 1500, 0.3, 87); [0.3, 0.55, 0.8, 1.02].forEach((a, i) => bloop(o, a, 520 + i * 90, 0.3, 0.05)); }],
  jar: [0.9, 0.085, o => { coin(o, 0, 2349, 0.4); ring(o, 0.09, 1240, 0.3, 0.4, 0.001); ring(o, 0.09, 3100, 0.10, 0.2, 0.001); coin(o, 0.09, 2093, 0.25); coin(o, 0.19, 1976, 0.14); }],
  receipt: [0.9, 0.080, o => { [0, 0.075, 0.15].forEach((a, i) => tick(o, a, 1500 + i * 120, 0.45, 88 + i, 0.014)); hiss(o, 0.22, 0.2, 2200, 3000, 0.25, { q: 0.9, att: 0.03, rel: 0.05, am: 2, af: 50, seed: 91 }); coin(o, 0.42, 2637, 0.35); }],
  seed: [0.9, 0.070, (o, t) => { [0, 0.11, 0.22].forEach((a, i) => { thump(o, a, 360 - i * 20, 220, 0.05, 0.3, 92 + i); hiss(o, a, 0.05, 900, 600, 0.2, { q: 0.8, att: 0.004, seed: 95 + i }); }); play(o, t, 0.36, 76, 0.5, 0.5); }],
  sprinkle: [1.4, 0.060, o => { hiss(o, 0, 1.0, 2300, 3100, 0.34, { q: 0.7, att: 0.2, rel: 0.4, am: 1.2, af: 30, seed: 98 }); const R = rng(99); for (let i = 0; i < 24; i++) bloop(o, 0.1 + R() * 0.95, 900 + R() * 900, 0.06 + R() * 0.08, 0.02 + R() * 0.015); }],
  harvest: [1.2, 0.100, (o, t) => { glide(o, 0, 420, 900, 0.05, 0.5, { att: 0.002, rel: 0.025 }); hiss(o, 0.02, 0.18, 2400, 1700, 0.3, { q: 0.8, att: 0.01, am: 2, seed: 100 }); arp(o, t, 0.12, [79, 84, 88], 0.07, 0.6, 0.8, 0.9); }],
  door: [1.0, 0.080, o => { tick(o, 0, 1200, 0.5, 101, 0.018); ring(o, 0, 1700, 0.12, 0.06); for (let i = 0; i < 14; i++) ring(o, 0.12 + i * 0.022, 420 + i * 16, 0.10, 0.02, 0.001); thump(o, 0.52, 440, 260, 0.08, 0.34); ring(o, 0.52, 620, 0.14, 0.07); }],
  key: [0.7, 0.075, o => { [0, 0.07, 0.17].forEach((a, i) => { tick(o, a, 2300 - i * 200, 0.4, 102 + i, 0.01); ring(o, a, 2650 + i * 130, 0.12, 0.08, 0.001); }); thump(o, 0.26, 460, 300, 0.04, 0.3); ring(o, 0.26, 1320, 0.2, 0.08); }],
  clock: [1.2, 0.090, (o, t) => { let a = 0; for (let i = 0; i < 7; i++) { tick(o, a, 1500 + i * 60, 0.4, 105 + i, 0.012); ring(o, a, 760, 0.12, 0.025); a += 0.062 - i * 0.004; } play(o, t, a + 0.06, 84, 0.75, 1); }],
  battery: [0.9, 0.085, (o, t) => { [67, 72, 79].forEach((m, i) => play(o, t, i * 0.1, m, 0.55 + i * 0.1, 0.6)); }],
  write_in: [3.4, 0.130, (o, t) => { thump(o, 0, 260, 96, 0.2, 0.85); ring(o, 0, 330, 0.36, 0.12); ring(o, 0, 520, 0.2, 0.07); arp(o, t, 0.12, [72, 79, 84, 88, 91, 96], 0.07, 0.5, 0.75, 1.4); [60, 67].forEach(m => play(o, 'felt', 0.12, m, 0.5, 1.6)); sparkle(o, 0.6, 14, 1.5, 0.08, 112); }],
  cut: [0.7, 0.075, o => { hiss(o, 0, 0.14, 1700, 2700, 0.3, { q: 0.8, att: 0.09, rel: 0.04 }); tick(o, 0.15, 1600, 0.45, 113, 0.012); thump(o, 0.15, 420, 300, 0.04, 0.25); hiss(o, 0.27, 0.1, 2400, 1700, 0.24, { q: 0.8, att: 0.03, rel: 0.05, seed: 114 }); }],
  lamp_on: [2.0, 0.085, (o, t) => { tick(o, 0, 1400, 0.5, 115, 0.014); thump(o, 0, 420, 300, 0.035, 0.2); [60, 67, 72, 76].forEach((m, i) => play(o, t === 'wood' ? 'felt' : t, 0.08 + i * 0.07, m, 0.5, 1.5)); }],
  lamp_off: [1.6, 0.070, (o, t) => { tick(o, 0, 1200, 0.45, 116, 0.014); [72, 67, 60].forEach((m, i) => play(o, t === 'wood' ? 'felt' : t, 0.07 + i * 0.12, m, 0.45, 1.4)); }],
  inhale: [4.2, 0.055, o => { hiss(o, 0, 4.0, 380, 1050, 0.32, { q: 0.9, att: 3.6, rel: 0.4 }); for (const [m, a] of [[60, 0.09], [67, 0.07], [72, 0.05]]) glide(o, 0, hz(m), hz(m), 4.1, a, { att: 3.4, rel: 0.6 }); }],
  exhale: [5.6, 0.055, o => { hiss(o, 0, 5.4, 1000, 320, 0.32, { q: 0.9, att: 0.4, rel: 4.8, seed: 117 }); for (const [m, a] of [[60, 0.09], [65, 0.06], [69, 0.05]]) glide(o, 0, hz(m), hz(m), 5.5, a, { att: 0.5, rel: 4.6 }); }],
  moon: [3.2, 0.070, (o, t) => { [[0, 72], [0.42, 67], [0.84, 64], [1.4, 60]].forEach(([a, m]) => play(o, t === 'wood' ? 'felt' : t, a, m, 0.5, 1.7)); }],
  msg_in: [1.5, 0.085, o => { flute(o, 0, 76, 0.2, 0.5); flute(o, 0.17, 81, 0.6, 0.5); bloop(o, 0.6, 520, 0.08, 0.06); }],
  msg_out: [0.6, 0.075, (o, t) => { hiss(o, 0, 0.18, 900, 3000, 0.22, { q: 0.8, att: 0.1, rel: 0.05 }); play(o, t, 0.09, 81, 0.5, 0.4); play(o, t, 0.15, 88, 0.6, 0.5); }],
  like: [0.8, 0.090, (o, t) => { glide(o, 0, 480, 1000, 0.05, 0.5, { att: 0.003, rel: 0.03, pow: 1.5 }); play(o, t, 0.04, 84, 0.6, 0.6); play(o, t, 0.11, 91, 0.6, 0.7); hiss(o, 0.1, 0.2, 3000, 2200, 0.08, { q: 0.9, att: 0.05, seed: 118 }); }],
  unlike: [0.5, 0.055, (o, t) => { play(o, t, 0, 81, 0.5, 0.35); play(o, t, 0.07, 76, 0.5, 0.45); }],
  comment: [0.6, 0.075, (o, t) => { [0, 0.05, 0.1].forEach((a, i) => tick(o, a, 1700 + i * 150, 0.10, 119 + i, 0.01)); play(o, t, 0.12, 79, 0.6, 0.45); play(o, t, 0.18, 83, 0.6, 0.5); }],
  story: [0.8, 0.075, (o, t) => { hiss(o, 0, 0.22, 900, 2800, 0.24, { q: 0.8, att: 0.13, rel: 0.07 }); play(o, t, 0.14, 76, 0.55, 0.5); play(o, t, 0.21, 83, 0.6, 0.6); }],
  post: [1.4, 0.105, (o, t) => { hiss(o, 0, 0.2, 2100, 3100, 0.34, { q: 0.9, att: 0.03, rel: 0.05, am: 2.6, af: 60, seed: 122 }); thump(o, 0.23, 320, 190, 0.07, 0.45); [76, 81, 84, 88].forEach((m, i) => play(o, t, 0.28 + i * 0.05, m, 0.6, 1)); }],
  knock: [0.9, 0.095, o => { for (const [a, g] of [[0, 1], [0.2, 0.85]]) { thump(o, a, 420, 260, 0.06, 0.55 * g, 123); ring(o, a, 560, 0.3 * g, 0.08, 0.001); ring(o, a, 910, 0.12 * g, 0.05, 0.001); } }],
  r_soft: [2.2, 0.090, (o, t) => { play(o, t, 0, 76, 0.6, 1.2); play(o, t, 0.22, 84, 0.6, 1.4); }],
};
function swell(o, at, ms, dur, amp) { ms.forEach((m, j) => { const f = hz(m), n0 = S(at), n = Math.min(o.length - n0, S(dur)); let ph = 0, tr = 0; for (let i = 0; i < n; i++) { const x = i / n; ph += TAU * f / SR; tr += TAU * (3.5 + 11 * x * x) / SR; const e = amp * Math.pow(x, 1.3) * (1 - 0.35 * x * (0.5 - 0.5 * Math.cos(tr + j))) * (n - i < 900 ? (n - i) / 900 : 1); o[n0 + i] += e * (Math.sin(ph) + 0.3 * x * Math.sin(2 * ph) + 0.12 * x * Math.sin(3 * ph)); } }); }
function crank(o) { coin(o, 0, 2217, 0.35); coin(o, 0.07, 1865, 0.25); tick(o, 0.2, 900, 0.5, 71, 0.02); const R = rng(9); let a = 0.36; for (let i = 0; i < 12; i++) { tick(o, a, 1050 + (i % 3) * 130, 0.55, 72 + i, 0.014); ring(o, a, 430 + R() * 40, 0.22, 0.035); a += 0.062 + 0.045 * i / 12; } hiss(o, 0.34, 1.0, 300, 420, 0.10, { q: 1, att: 0.1, rel: 0.2, am: 1 }); }
function dropCapsule(o, a) { [[0, 1], [0.17, 0.6], [0.28, 0.38], [0.35, 0.22]].forEach(([d, g], i) => { glide(o, a + d, 760 - i * 30, 420, 0.05, 0.55 * g, { att: 0.001, rel: 0.045, h2: 0.3 }); tick(o, a + d, 1700, 0.35 * g, 95 + i); }); }
function pop(o, a) { glide(o, a, 330, 1150, 0.045, 0.7, { att: 0.002, rel: 0.02, pow: 1.6 }); hiss(o, a + 0.02, 0.05, 2200, 1400, 0.3, { q: 0.8, att: 0.002, seed: 33 }); }
function pour(o, at, dur, f0, f1, amp, seed) { hiss(o, at, dur, f0, f1, amp, { q: 1.6, att: 0.12, rel: 0.2, am: 1.6, af: 14, seed }); hiss(o, at, dur, f0 * 2.6, f1 * 2.3, amp * 0.35, { q: 1, att: 0.12, rel: 0.2, seed: seed + 1 }); const R = rng(seed + 2); for (let i = 0; i < dur * 22; i++) { const x = R(); bloop(o, at + 0.05 + x * (dur - 0.15), (f0 + (f1 - f0) * x) * (0.55 + R() * 0.5), amp * (0.18 + R() * 0.3), 0.022 + R() * 0.025); } }
function flute(o, at, m, dur, amp, from) { const f = hz(m); glide(o, at, from ? hz(from) : f * 0.985, f, dur, amp, { att: 0.05, rel: Math.min(0.25, dur * 0.5), h2: 0.16, h3: 0.05, vib: 0.0035, vf: 5, pow: 0.12 }); hiss(o, at, dur, f * 2, f * 2, amp * 0.14, { q: 2, att: 0.03, rel: dur * 0.5, seed: 34 }); }

function cue(name, tone = 'wood', v = 0) {
  const [len, vol, draw] = CUES[name], m = buf(len); draw(m, tone, v);
  const wet = { dayend: 0.24, crystal: 0.3, flip: 0.22, breath: 0.2, rHer: 0.3, gachaRare: 0.18, gacha_rare: 0.18, level: 0.18, achieve: 0.18, boss_down: 0.18, write_in: 0.30, moon: 0.30, lamp_on: 0.2, lamp_off: 0.2, inhale: 0.2, exhale: 0.2, msg_in: 0.24, soft: 0.2, ally: 0.2, fate: 0.22, r_soft: 0.2 }[name] ?? 0.10;
  return finish(m, vol, tone === 'glass' ? wet + 0.03 : wet, wet > 0.17 ? 1.3 : 0.65, wet > 0.17 ? 0.9 : 0.3);
}

/* ── 說話聲 ─────────────────────────── 同一個字永遠是同一個音 */
const VOW = { a: [820, 1250, 2700], e: [480, 1950, 2650], i: [310, 2350, 3050], o: [520, 900, 2500], u: [340, 760, 2350] };
function vowel(out, at, f0, f1, dur, v, amp, o = {}) { // 用泛音堆出母音
  const n0 = S(at), n = Math.min(out.length - n0, S(dur)), F = VOW[v], sh = o.shift || 1, H = Math.min(o.h || 14, Math.floor(6500 / f0)), A = [];
  for (let k = 1; k <= H; k++) { const f = f0 * k; let g = 0.05; F.forEach((c, i) => { const x = (f - c * sh) / ([110, 150, 240][i] * (o.bw || 1)); g += [1, 0.62, 0.22][i] / (1 + x * x); }); A.push(g / Math.pow(k, o.tilt || 0.55)); }
  const na = S(o.att || 0.012), nr = S(o.rel || dur * 0.55), pow = o.pow || 1; let ph = 0;
  for (let i = 0; i < n; i++) { const t = i / n, bend = o.arch ? 1 + o.arch * Math.sin(Math.PI * t) : 1, f = f0 * Math.pow(f1 / f0, Math.pow(t, pow)) * bend * (1 + (o.vib || 0) * Math.sin(TAU * 5.5 * i / SR)); ph += TAU * f / SR; let y = 0; for (let k = 0; k < H; k++) y += A[k] * Math.sin((k + 1) * ph); let g = amp; if (i < na) g *= 0.5 - 0.5 * Math.cos(Math.PI * i / na); if (i > n - nr) { const z = (n - i) / nr; g *= z * z * (3 - 2 * z); } out[n0 + i] += y * g; }
}
const VOICES = {
  lifa: { gap: 0.066, wet: 0.08, vol: 0.085, scale: [0, 2, 4, 7, 9], base: 72, syl: (o, a, m, h, q) => { vowel(o, a, hz(m), hz(m + (q ? 5 : -0.6)), 0.075, 'aeie'[h % 4], 0.5, { att: 0.008, tilt: 0.7, shift: 1.25 }); if (h % 3 === 0) hiss(o, a, 0.012, 3200, 2600, 0.10, { q: 1, att: 0.002 }); } },
  her: { gap: 0.128, wet: 0.30, vol: 0.075, scale: [0, 2, 4, 7, 9, 12], base: 62, syl: (o, a, m, h, q, prev) => { const f = hz(m); glide(o, a, hz(prev ?? m), hz(m + (q ? 3 : 0)), 0.21, 0.55, { att: 0.028, rel: 0.13, h2: 0.13, h3: 0.03, pow: 0.35, vib: 0.004, vf: 5 }); hiss(o, a, 0.17, 1500 + (h % 5) * 160, 1250, 0.075, { q: 1.1, att: 0.03, rel: 0.12, seed: h + 1 }); if (h % 4 === 0) bloop(o, a + 0.05, f * 1.5, 0.07, 0.05); } },
  king: { gap: 0.104, wet: 0.10, vol: 0.095, scale: [0, 2, 4, 7, 9], base: 48, syl: (o, a, m, h, q) => { vowel(o, a, hz(m), hz(m + (q ? 4 : -1)), 0.115, 'ouoa'[h % 4], 0.6, { att: 0.016, h: 12, tilt: 0.55, vib: 0.012 }); } },
  bell: { gap: 0.082, wet: 0.14, vol: 0.080, scale: [0, 2, 4, 7, 9], base: 84, syl: (o, a, m) => play(o, 'glass', a, m, 0.8, 0.16) },
  log: { gap: 0.078, wet: 0.08, vol: 0.085, scale: [0, 2, 4, 7, 9], base: 67, syl: (o, a, m) => play(o, 'wood', a, m, 0.9, 0.26) },
  bubble: { gap: 0.080, wet: 0.10, vol: 0.080, scale: [0, 3, 5, 7, 10], base: 65, syl: (o, a, m, h, q) => { glide(o, a, hz(m), hz(m) * (q ? 2.8 : 1.9), 0.062, 0.7, { att: 0.006, rel: 0.035, pow: 1.5 }); } },
  flute: { gap: 0.108, wet: 0.18, vol: 0.078, scale: [0, 2, 4, 7, 9], base: 74, syl: (o, a, m, h, q, prev) => flute(o, a, m + (q ? 2 : 0), 0.135, 0.6, prev) },
  cat: { gap: 0.112, wet: 0.10, vol: 0.082, scale: [0, 2, 3, 5, 7], base: 72, syl: (o, a, m, h, q) => vowel(o, a, hz(m), hz(m + (q ? 6 : -2)), 0.13, 'aiea'[h % 4], 0.5, { att: 0.022, arch: 0.13, tilt: 0.8, shift: 1.18, bw: 0.8 }) },
  wind: { gap: 0.112, wet: 0.26, vol: 0.070, scale: [0, 2, 4, 7, 9], base: 74, syl: (o, a, m, h, q) => { const f = hz(m); hiss(o, a, 0.19, f, f * (q ? 1.3 : 0.94), 1.6, { q: 20, att: 0.05, rel: 0.12, seed: h + 3 }); glide(o, a, f, f * 0.97, 0.18, 0.12, { att: 0.05, rel: 0.12 }); } },
};
const hash = c => { let h = 2166136261; for (const x of c) h = Math.imul(h ^ x.codePointAt(0), 16777619); return h >>> 8; };
function syllable(who, k, q = false) { // App 用的：每個人十二個音，打一個字挑一個
  const V = VOICES[who], n = V.scale.length, m = buf(0.55), mid = V.base + V.scale[(k * 2 + (k >> 2)) % n]; V.syl(m, 0.004, mid, k * 5 + (k >> 1), q, mid); return finish(m, V.vol, V.wet, V.wet > 0.2 ? 1.1 : 0.5, 0.2);
}
function say(who, text) {
  const V = VOICES[who], ch = [...text], times = []; let a = 0.01, prev; const plan = [];
  ch.forEach((c, i) => { times.push(a); const next = ch.slice(i + 1).find(x => !/[」）\s]/.test(x)); if (/[，、,]/.test(c)) a += V.gap * 2.2; else if (/[。！？!?…]/.test(c)) a += V.gap * 3.4; else if (/[\s「」（）]/.test(c)) a += V.gap * 0.4; else { const h = hash(c), q = next === '？' || next === '?', end = /[。！!…]/.test(next || '。'); let k = (h ^ (h >>> 7)) % V.scale.length; if (end && !q) k = Math.min(k, 1); let m = V.base + V.scale[k] + (next === '！' ? 2 : 0); if (m === prev) { k = (k + (h & 64 ? 1 : V.scale.length - 1)) % V.scale.length; m = V.base + V.scale[k]; } plan.push([a, m, h, q, prev]); prev = m; a += V.gap * (0.92 + (h % 7) * 0.028); } });
  const m = buf(a + 0.5); plan.forEach(p => V.syl(m, ...p)); const b = finish(m, V.vol, V.wet, V.wet > 0.2 ? 1.2 : 0.6, 0.35); return { ...b, times };
}

/* ── 島上的音樂 ─────────────────────────── 自己寫的三段，繞一圈接得起來 */
function soft(m, len) { // 伴奏：很軟的撥弦
  const key = 'soft' + m + '/' + len; let b = cache.get(key); if (b) return b; const f = hz(m), t = clamp(1.5 * Math.pow(262 / f, 0.4), 0.5, 2.2) * len; b = buf(t * 1.3);
  [0.8, 0.34, 0.12, 0.05].forEach((A, k) => ring(b, 0, f * (k + 1), A * clamp(1700 / (f * (k + 1)), 0.1, 1), t / (1 + k * 0.55), 0.010, k * 0.7)); cache.set(key, b); return b;
}
function bass(m, len) { const key = 'bass' + m + '/' + len; let b = cache.get(key); if (b) return b; const f = hz(m); b = buf(len * 1.35 + 0.05); ring(b, 0, f, 0.9, len * 1.1, 0.012); ring(b, 0, f * 2, 0.42, len * 0.8, 0.010, 0.4); ring(b, 0, f * 3, 0.14, len * 0.5, 0.008, 0.8); cache.set(key, b); return b; }
const CH = { // 和弦的配置（中音區，不擠在一起）
  Cmaj7: [36, 55, 59, 64], C6: [36, 55, 57, 64], Am7: [45, 55, 60, 64], Dm7: [38, 53, 57, 60], G7: [43, 53, 59, 62], Gsus: [43, 53, 57, 60], Em7: [40, 55, 59, 62], Fmaj7: [41, 57, 60, 64], FM7hi: [41, 55, 57, 64], CoverE: [40, 55, 60, 64], Bbmaj7: [46, 53, 57, 62], FoverA: [45, 53, 60, 65], Gm7: [43, 53, 58, 62], Csus: [36, 55, 58, 65], C7: [36, 55, 58, 64], Am9: [45, 55, 59, 64], Fmaj9: [41, 55, 60, 64], Cmaj9: [36, 55, 59, 62], G6: [43, 54, 59, 62], Gadd: [43, 57, 59, 62], F6: [41, 53, 57, 62],
};
const PIECES = {
  morning: { name: '晨光', bpm: 98, beats: 4, bars: ['Cmaj7', 'Am7', 'Dm7', 'Gsus', 'Em7', 'Am7', 'Dm7', 'G7', 'Fmaj7', 'Em7', 'Dm7', 'Gsus', 'Fmaj7', 'Em7', 'Dm7', 'C6'], comp: [[0.5, 0.5], [1.5, 0.42], [2.5, 0.5], [3.5, 0.36]], bassAt: [[0, 0, 1.4], [2, 7, 1.2]], shaker: 0.030, swing: 0.10, echo: 0, bass: 0.30,
    tune: [[0, 76, 0.9], [0.5, 79, 0.8], [1, 84, 1], [2.5, 83, 0.7], [3, 79, 0.85], [4, 81, 0.95], [5.5, 79, 0.7], [6, 76, 0.85], [8, 74, 0.85], [8.5, 77, 0.8], [9, 81, 1], [10.5, 79, 0.7], [11, 77, 0.8], [12, 79, 0.9], [13.5, 74, 0.7], [14, 76, 0.85],
      [16, 79, 0.9], [16.5, 83, 0.8], [17, 86, 1], [18.5, 83, 0.7], [19, 79, 0.8], [20, 84, 0.95], [21.5, 83, 0.7], [22, 81, 0.8], [23, 76, 0.8], [24, 77, 0.85], [24.5, 81, 0.8], [25, 84, 0.95], [26, 83, 0.8], [26.5, 81, 0.7], [27, 79, 0.8], [28, 81, 0.85], [28.5, 79, 0.7], [29, 77, 0.75], [30, 74, 0.8],
      [32, 81, 0.9], [33.5, 84, 0.8], [34, 81, 0.75], [36, 79, 0.9], [37.5, 83, 0.8], [38, 79, 0.75], [40, 77, 0.85], [40.5, 81, 0.7], [41, 84, 0.85], [42, 81, 0.75], [43, 77, 0.7], [44, 79, 0.85], [46, 74, 0.75], [47, 76, 0.7],
      [48, 81, 0.9], [48.5, 84, 0.8], [49, 88, 0.95], [50.5, 86, 0.75], [51, 84, 0.8], [52, 83, 0.85], [53.5, 79, 0.75], [54, 76, 0.8], [56, 77, 0.8], [56.5, 76, 0.65], [57, 74, 0.75], [58, 71, 0.7], [59, 74, 0.7], [60, 72, 0.9], [61.5, 76, 0.55], [62, 79, 0.6]] },
  afternoon: { name: '午後的窗邊', bpm: 84, beats: 3, bars: ['Fmaj7', 'CoverE', 'Dm7', 'Am7', 'Bbmaj7', 'FoverA', 'Gm7', 'Csus', 'Fmaj7', 'CoverE', 'Dm7', 'Am7', 'Bbmaj7', 'FoverA', 'Gm7', 'C7'], comp: [[1, 0.5], [2, 0.42]], bassAt: [[0, 0, 1.7]], shaker: 0, swing: 0, echo: 1.5, bass: 0.27,
    tune: [[0, 81, 0.9], [2, 79, 0.7], [3, 76, 0.85], [5, 79, 0.7], [6, 77, 0.9], [7, 74, 0.7], [8, 77, 0.7], [9, 76, 0.85], [12, 74, 0.85], [13, 77, 0.75], [14, 81, 0.8], [15, 84, 0.95], [17, 81, 0.7], [18, 82, 0.85], [19, 79, 0.7], [20, 74, 0.7], [21, 79, 0.85],
      [24, 81, 0.9], [25, 84, 0.75], [26, 86, 0.8], [27, 84, 0.9], [29, 79, 0.7], [30, 81, 0.85], [31, 77, 0.7], [32, 74, 0.7], [33, 76, 0.8], [36, 77, 0.85], [37, 81, 0.75], [38, 86, 0.85], [39, 84, 0.9], [41, 81, 0.7], [42, 82, 0.85], [43, 81, 0.7], [44, 79, 0.75], [45, 76, 0.8], [47, 79, 0.6]] },
  night: { name: '夜裡的小屋', bpm: 62, beats: 4, bars: ['Am9', 'Fmaj9', 'Cmaj9', 'Gadd', 'Am9', 'Fmaj9', 'Dm7', 'Gadd'], comp: [[1, 0.42], [2, 0.36], [3, 0.30]], bassAt: [[0, 0, 2.6]], shaker: 0, swing: 0, pad: 0.045, roll: true, echo: 0.75, bass: 0.20,
    tune: [[0, 76, 0.7], [1.5, 79, 0.6], [2, 83, 0.7], [4, 81, 0.7], [6, 79, 0.55], [7, 76, 0.55], [8, 79, 0.7], [9.5, 76, 0.55], [10, 74, 0.65], [12, 74, 0.6], [14, 71, 0.55], [15, 74, 0.5], [16, 76, 0.7], [17.5, 83, 0.6], [18, 84, 0.7], [20, 81, 0.65], [21, 79, 0.55], [22, 76, 0.6], [24, 77, 0.65], [25.5, 76, 0.5], [26, 74, 0.6], [28, 71, 0.6], [30, 74, 0.5]] },
};
// 其餘的用簡譜寫：一格是半拍，- 是延長，0 是休息，' 高八度，, 低八度。k 是「1」的音高
function jp(s, k) {
  const D = { 1: 0, 2: 2, 3: 4, 4: 5, 5: 7, 6: 9, 7: 11 }, out = []; let t = 0, bar = 0;
  for (const b of s.split('|')) { const c = b.trim().match(/[0-7][',]*|-/g) || []; c.forEach((x, i) => { if (/[1-7]/.test(x[0])) out.push([t + i / 2, k + D[x[0]] + 12 * ((x.match(/'/g) || []).length - (x.match(/,/g) || []).length), i % 8 === 0 ? 0.92 : i % 4 === 0 ? 0.8 : 0.68]); }); t += c.length / 2; bar++; }
  return out;
}
const W = (name, bpm, beats, bars, k, tune, o) => ({ name, bpm, beats, bars: bars.split(' '), comp: [[1, 0.44], [2, 0.38], [3, 0.32]].slice(0, beats - 1), bassAt: [[0, 0, beats * 0.6]], shaker: 0, swing: 0, echo: 0, bass: 0.24, tune: jp(tune, k), ...o });
const SLOW = { roll: true, pad: 0.045, slow: true, echo: 0.75, bass: 0.2 };
Object.assign(PIECES, {
  dawn: W('天快亮了', 64, 4, 'Cmaj9 Am9 Fmaj9 Gadd Cmaj9 Em7 Dm7 Gsus', 72, '3---5---|6---5-3-|1\'---6---|5-------|3---5---|7---5-3-|4---3-2-|2---5,---', { ...SLOW, bass: 0.18 }),
  late: W('曬被子', 108, 4, 'Fmaj7 Dm7 Gm7 C7 Fmaj7 Dm7 Bbmaj7 Csus Bbmaj7 FoverA Gm7 C7 Bbmaj7 Am7 Gm7 C7', 77, '5-3-5-6-|5-3-1---|2-4-6-5-|4-2-----|5-3-5-6-|1\'-6-5---|6-5-3-2-|1-2-5---|6---1\'-6-|5-3-1-3-|4-6-1\'-6-|5---7,-2-|6---1\'-6-|5-3-6-5-|4-2-1-2-|5,---7,-2-', { comp: [[0.5, 0.48], [1.5, 0.42], [2.5, 0.48], [3.5, 0.36]], bassAt: [[0, 0, 1.3], [2, 7, 1.1]], shaker: 0.028, swing: 0.11, bass: 0.29 }),
  road: W('回家的路', 88, 4, 'C6 Em7 Fmaj7 G7 C6 Am7 Dm7 Gsus Fmaj7 Em7 Am7 Dm7 Fmaj7 Gsus C6 C6', 72, '3-5-1\'---|7-5-3---|6-5-6-3-|2---5,---|3-5-1\'-2\'-|1\'-6-5---|4-3-2-1-|2-------|6---1\'-6-|5---7-5-|3-5-6---|4-3-2---|6-1\'-6-5-|4-2-5---|3-2-1---|0-------', { comp: [[1, 0.46], [2.5, 0.38], [3, 0.3]], bassAt: [[0, 0, 1.5], [2, 7, 1.3]], swing: 0.06, echo: 0.75, bass: 0.27 }),
  supper: W('晚飯香', 96, 3, 'Fmaj7 Am7 Bbmaj7 FoverA Gm7 C7 Fmaj7 Csus Bbmaj7 FoverA Gm7 Am7 Bbmaj7 C7 F6 F6', 77, '3---5-|7---5-|6---5-|5---3-|2-4-6-|5---2-|3-----|5-----|6---1\'-|5---3-|4-2-4-|3---5-|6-5-3-|2---7,-|1-----|0-----', { comp: [[1, 0.48], [2, 0.4]], bassAt: [[0, 0, 1.6]], bass: 0.27 }),
  moon: W('月亮掛好了', 54, 4, 'Am9 Fmaj9 Cmaj9 Em7 Dm7 Am7 Fmaj9 Gadd', 72, '6,---3---|1---5---|3-----2-|7,-------|4---3-2-|1---6,---|1---3---|2-------', { ...SLOW, bass: 0.17, echo: 1 }),
  eaves: W('屋簷下', 76, 4, 'Am7 Dm7 Gsus Cmaj7 Fmaj7 Dm7 Em7 Am7', 72, '6-3-6-3-|5-4-2---|1\'-5-4-2-|3-------|6-1\'-6-3-|3-4-2---|7-5-3-2-|1---6,---', { echo: 0.75, bass: 0.22, comp: [[1, 0.4], [2, 0.34], [3.5, 0.3]] }),
  teahouse: W('角落的茶', 70, 4, 'C6 Am7 Dm7 Gadd Fmaj9 Am9 Dm7 C6', 72, '5-6-1\'---|2\'-1\'-6---|5-3-2-3-|5-------|6-1\'-2\'-1\'-|6-5-3---|2-3-5-2-|1-------', { ...SLOW, pad: 0.03, echo: 1 }),
  paper: W('一張紙', 72, 4, 'Fmaj9 Cmaj9 Dm7 Am7 Fmaj9 Cmaj9 Gadd Gadd', 72, '5-------|0---3---|0-------|2---1---|5-------|0---3---|2-------|0-------', { ...SLOW, lead: 0.7, echo: 1.5, bass: 0.16 }),
  slime: W('史萊姆來了', 126, 4, 'Am7 Dm7 Em7 Am7 Fmaj7 G7 Em7 Am7 Am7 Dm7 Em7 Am7 Fmaj7 G7 Em7 Am7', 72, '6,-6,6,0-1-|2-0-4-3-|2-0-7,-0-|6,-1-3-0-|6-0-6-5-|4-0-2-0-|3-5-7-5-|6---0---|1\'-6-1\'-6-|4-0-6-4-|3-0-5-3-|1-3-6-0-|1\'-0-6-3-|2-4-5-7-|5-3-2-7,-|6,---0---', { comp: [[0.5, 0.5], [1.5, 0.5], [2.5, 0.5], [3.5, 0.5]], bassAt: [[0, 0, 0.7], [1, 7, 0.6], [2, 0, 0.7], [3, 7, 0.6]], shaker: 0.04, swing: 0.05, bass: 0.32 }),
});
function piece(name, tone = 'wood') {
  const p = PIECES[name], spb = 60 / p.bpm, N = S(p.bars.length * p.beats * spb), L = new Float32Array(N), R = new Float32Array(N), sw = b => { const f = b % 1; return (b + (Math.abs(f - 0.5) < 0.01 ? p.swing : 0)) * spb; };
  const put = (b, t, g, pan) => { let k = S(t) % N; const gl = g * Math.cos((pan + 1) * Math.PI / 4) * 1.2, gr = g * Math.sin((pan + 1) * Math.PI / 4) * 1.2; for (let i = 0; i < b.length; i++) { L[k] += b[i] * gl; R[k] += b[i] * gr; if (++k >= N) k = 0; } };
  const J = rng(77), hum = () => (J() - 0.5) * 0.012; // 一點點手感：不完全準
  p.bars.forEach((c, i) => {
    const [r, ...up] = CH[c], b0 = i * p.beats;
    p.bassAt.forEach(([b, iv, len]) => put(bass(r + (iv && r + iv > 47 ? iv - 12 : iv), len * spb), sw(b0 + b) + hum() * 0.5 + 0.006, p.bass, 0));
    p.comp.forEach(([b, g], j) => { if (p.roll) put(soft(up[j % up.length] + (j === 2 ? 12 : 0), 1.3), sw(b0 + b) + hum() + 0.006, g * 0.42, -0.25 + j * 0.2); else up.forEach((m, k) => put(soft(m, 0.62), sw(b0 + b) + k * 0.011 + hum() + 0.006, g * 0.26 * (1 - k * 0.08), -0.28 + k * 0.12)); });
    if (p.pad) up.forEach((m, k) => { const d = p.beats * spb * 1.25, x = buf(d); glide(x, 0, hz(m), hz(m), d, p.pad, { att: d * 0.35, rel: d * 0.5, h2: 0.1 }); glide(x, 0, hz(m) * 1.004, hz(m) * 1.004, d, p.pad * 0.7, { att: d * 0.35, rel: d * 0.5 }); put(x, b0 * spb, 1, k % 2 ? 0.4 : -0.4); });
    if (p.shaker) for (let e = 0; e < p.beats * 2; e++) { const x = buf(0.07); hiss(x, 0, e % 2 ? 0.035 : 0.055, 5200, 4300, e % 4 === 2 ? 1 : 0.55, { q: 0.9, att: 0.006, rel: 0.03, seed: 200 + e }); put(x, sw(b0 + e / 2) + 0.004, p.shaker, 0.35); }
  });
  const lead = (tone === 'wood' ? 0.40 : tone === 'glass' ? 0.36 : 0.46) * (p.lead || 1);
  p.tune.forEach(([b, m, v]) => { const x = note(tone, m, 1, p.slow || name === 'night' ? 1.5 : 1.1), t = sw(b) + hum() + 0.008; put(x, t, lead * v, 0.12); if (p.echo) { put(x, t + p.echo * spb, lead * v * 0.20, -0.45); put(x, t + p.echo * 2 * spb, lead * v * 0.08, 0.5); } });
  const far = p.slow || name === 'night'; room(L, R, far ? 0.42 : 0.26, far ? 1.9 : 1.2, 0.42, true);
  const n = normLoop(L, R, 0.080); return { ...n, name: p.name };
}
function normLoop(L, R, target) { const mono = new Float32Array(L.length); let pk = 0; for (let i = 0; i < L.length; i++) { mono[i] = (L[i] + R[i]) / 2; pk = Math.max(pk, Math.abs(L[i]), Math.abs(R[i])); } const g = Math.min(target / loud(mono), 0.7 / pk); for (let i = 0; i < L.length; i++) { L[i] *= g; R[i] *= g; } return { l: L, r: R }; }

/* ── 環境音 ─────────────────────────── */
const AMB = {
  rain(len = 14) { return loopable(len, (L, R) => { for (const [ch, s] of [[L, 1], [R, 2]]) { hiss(ch, 0, ch.length / SR, 1500, 1500, 0.16, { q: 0.4, att: 0.01, rel: 0.01, seed: 300 + s }); hiss(ch, 0, ch.length / SR, 420, 420, 0.10, { q: 0.5, att: 0.01, rel: 0.01, seed: 310 + s }); const Q = rng(320 + s); for (let i = 0; i < len * 26; i++) { const a = Q() * (len - 0.1), f = 1100 + Q() * 2600; ring(ch, a, f, 0.03 + 0.07 * Q() * Q(), 0.02 + Q() * 0.03, 0.001); } } }, 0.020); },
  birds(len = 16) { return loopable(len, (L, R) => { const Q = rng(400); for (const [t0, f, pan, n, k] of [[0.8, 3300, 0.6, 3, 0], [3.4, 2700, -0.5, 5, 1], [6.1, 3600, 0.2, 2, 0], [8.0, 2850, -0.7, 4, 2], [10.9, 3250, 0.5, 3, 0], [13.2, 2600, -0.2, 6, 1]]) for (let i = 0; i < n; i++) { const m = buf(0.2), d = [0.10, 0.055, 0.14][k], u = f * (1 + (Q() - 0.5) * 0.1); glide(m, 0, u * [0.86, 1.12, 0.94][k], u * [1.14, 0.88, 1.03][k], d, 0.4, { att: d * 0.3, rel: d * 0.5, vib: k === 2 ? 0.05 : 0, vf: 28 }); const a = t0 + i * [0.19, 0.095, 0.24][k]; add(L, m, a, 0.7 - pan * 0.5); add(R, m, a, 0.7 + pan * 0.5); } for (const [ch, s] of [[L, 1], [R, 2]]) hiss(ch, 0, len + 1, 620, 620, 0.045, { q: 0.5, att: 0.01, rel: 0.01, seed: 410 + s }); }, 0.042, 0.3); },
  crickets(len = 12) { return loopable(len, (L, R) => { const Q = rng(500); for (const [f, pan, per, off, g] of [[4150, -0.6, 1.02, 0.1, 0.30], [3720, 0.55, 1.34, 0.5, 0.24], [4480, 0.1, 1.71, 0.9, 0.14]]) for (let t = off; t < len; t += per * (0.94 + Q() * 0.12)) for (let i = 0; i < 4; i++) { const m = buf(0.04); glide(m, 0, f, f * 0.985, 0.03, g, { att: 0.009, rel: 0.014 }); add(L, m, t + i * 0.052, 0.7 - pan * 0.5); add(R, m, t + i * 0.052, 0.7 + pan * 0.5); } for (const [ch, s] of [[L, 1], [R, 2]]) hiss(ch, 0, len + 1, 380, 380, 0.06, { q: 0.5, att: 0.01, rel: 0.01, seed: 510 + s }); }, 0.034, 0.22); },
};
Object.assign(AMB, {
  // 市集：很遠的風鈴和一點點人走過的空氣
  market(len = 16) { return loopable(len, (L, R) => { const Q = rng(700), P = [79, 81, 84, 86, 88, 91]; for (let t = 0.6; t < len; t += 1.1 + Q() * 1.9) { const m = buf(1.6), f = hz(P[Math.floor(Q() * P.length)]), pan = Q() * 1.6 - 0.8; ring(m, 0, f, 0.20, 1.1, 0.002); ring(m, 0, f * 2.76, 0.07, 0.5, 0.002); add(L, m, t, 0.7 - pan * 0.5); add(R, m, t, 0.7 + pan * 0.5); } for (const [ch, s] of [[L, 1], [R, 2]]) hiss(ch, 0, len + 1, 480, 480, 0.09, { q: 0.4, att: 0.01, rel: 0.01, seed: 710 + s }); }, 0.028, 0.4); },
  // 工坊：鉛筆沙沙、偶爾放下一塊木頭
  studio(len = 15) { return loopable(len, (L, R) => { const Q = rng(720); for (let t = 0.5; t < len - 0.8; t += 1.6 + Q() * 1.5) { const n = 2 + Math.floor(Q() * 4), pan = Q() * 0.8 - 0.4; for (let i = 0; i < n; i++) { const m = buf(0.16); hiss(m, 0, 0.10 + Q() * 0.04, 3300, 2500 + Q() * 900, 0.32, { q: 1.1, att: 0.03, rel: 0.05, seed: 730 + i }); add(L, m, t + i * 0.15, 0.7 - pan * 0.5); add(R, m, t + i * 0.15, 0.7 + pan * 0.5); } } for (const t of [4.2, 11.7]) { const m = buf(0.3); ring(m, 0, 262, 0.30, 0.09, 0.002); ring(m, 0, 640, 0.12, 0.05, 0.002); add(L, m, t, 0.4); add(R, m, t, 0.7); } for (const [ch, s] of [[L, 1], [R, 2]]) hiss(ch, 0, len + 1, 300, 300, 0.05, { q: 0.5, att: 0.01, rel: 0.01, seed: 740 + s }); }, 0.026, 0.12); },
  // 安全屋：像很慢的呼吸，一進一出
  haven(len = 16) { return loopable(len, (L, R) => { for (const [ch, s] of [[L, 1], [R, 2]]) for (let t = 0; t < len + 1; t += 8) { hiss(ch, t, 4.4, 300, 520, 0.16, { q: 0.5, att: 1.9, rel: 2.2, seed: 750 + s }); hiss(ch, t + 3.9, 4.3, 520, 260, 0.13, { q: 0.5, att: 1.4, rel: 2.6, seed: 760 + s }); } }, 0.022, 0.2); },
  // 冬天的晚上：窗外的風
  wind(len = 18) { return loopable(len, (L, R) => { const Q = rng(770); for (const [ch, s] of [[L, 1], [R, 2]]) { hiss(ch, 0, len + 1, 260, 260, 0.10, { q: 0.5, att: 0.01, rel: 0.01, seed: 780 + s }); for (let t = 0.4 * s; t < len - 3; t += 3.4 + Q() * 1.8) hiss(ch, t, 3.2, 420 + Q() * 160, 560 + Q() * 260, 0.13, { q: 2.2, att: 1.2, rel: 1.6, seed: 790 + Math.floor(t) }); } }, 0.022, 0.25); },
});
function loopable(len, draw, target, wet = 0) { // 尾巴疊回開頭，繞圈聽不出接縫
  const X = 1, L = buf(len + X), R = buf(len + X); draw(L, R); const n = S(len), x = S(X), l = new Float32Array(n), r = new Float32Array(n);
  for (let i = 0; i < n; i++) { if (i < x) { const k = i / x, a = Math.sin(k * Math.PI / 2), b = Math.cos(k * Math.PI / 2); l[i] = L[i] * a + L[n + i] * b; r[i] = R[i] * a + R[n + i] * b; } else { l[i] = L[i]; r[i] = R[i]; } }
  if (wet) room(l, r, wet, 1.4, 0.4, true); return normLoop(l, r, target);
}

const key = (tone, m) => { const b = note(tone, m, 1, 1); return finish(b, 0.115, 0.10, 0.7, 0.25); };
const api = { SR, key, cue, say, syllable, piece, amb: n => AMB[n](), AMB, CUES, VOICES, PIECES, CH, note, hz, clear: () => cache.clear() };
if (typeof module !== 'undefined' && module.exports) module.exports = api; else root.Syn = api;
})(typeof window !== 'undefined' ? window : globalThis);
