// 把 synth.js 算好的聲音存成 wav，再由 build.py 壓成 ogg 放進 App。
// 用法：LIFA_SR=48000 node build.js <輸出資料夾> cues｜voices　／　LIFA_SR=32000 node build.js <輸出資料夾> loops
const fs = require('fs'), path = require('path'), X = require('./synth.js');
const [, , out, what] = process.argv; fs.mkdirSync(out, { recursive: true });
const SKIP = new Set(['gacha', 'gachaRare', 'wheel', 'breath']); // 試聽頁用的整段版本，App 裡拆開放
const snake = s => s.replace(/[A-Z]/g, c => '_' + c.toLowerCase()).replace(/^dayend$/, 'day_end').replace(/^ship$/, 'ship_back');
function wav(file, l, r) {
  const ch = r ? 2 : 1, n = l.length, d = Buffer.alloc(44 + n * 2 * ch); d.write('RIFF', 0); d.writeUInt32LE(36 + n * 2 * ch, 4); d.write('WAVEfmt ', 8); d.writeUInt32LE(16, 16); d.writeUInt16LE(1, 20); d.writeUInt16LE(ch, 22);
  d.writeUInt32LE(X.SR, 24); d.writeUInt32LE(X.SR * 2 * ch, 28); d.writeUInt16LE(2 * ch, 32); d.writeUInt16LE(16, 34); d.write('data', 36); d.writeUInt32LE(n * 2 * ch, 40);
  const q = v => Math.max(-32768, Math.min(32767, Math.round(v * 32767)));
  for (let i = 0; i < n; i++) { d.writeInt16LE(q(l[i]), 44 + i * 2 * ch); if (r) d.writeInt16LE(q(r[i]), 46 + i * 4); } fs.writeFileSync(path.join(out, file), d);
}
const mono = b => { const m = new Float32Array(b.l.length); for (let i = 0; i < m.length; i++) m[i] = (b.l[i] + b.r[i]) / 2; return m; };
// 尾巴安靜的部分剪掉
const trim = m => { let e = m.length - 1; while (e > 400 && Math.abs(m[e]) < 0.0006) e--; const n = Math.min(m.length, e + Math.round(X.SR * 0.02)), o = m.slice(0, n), f = Math.min(n, Math.round(X.SR * 0.015)); for (let i = 0; i < f; i++) o[n - 1 - i] *= i / f; return o; };
const index = {};
if (what === 'cues') {
  const VAR = { tap: 3, tab: 2, type: 3 }; // 沒用到音色的（倒水、翻書……）三套共用一份
  for (const c of Object.keys(X.CUES)) if (!SKIP.has(c)) for (let v = 0; v < (VAR[c] || 1); v++) {
    const name = snake(c) + (VAR[c] ? v + 1 : ''), t = ['wood', 'glass', 'felt'].map(k => trim(mono(X.cue(c, k, v))));
    if (X.CUES[c][2].length === 1) { wav(`x_${name}.wav`, t[0]); index[name] = 'x'; } else { ['w', 'g', 'f'].forEach((k, i) => wav(`${k}_${name}.wav`, t[i])); index[name] = 'wgf'; }
  }
}
if (what === 'voices') for (const w of Object.keys(X.VOICES)) for (let k = 0; k < 12; k++) wav(`v_${w}_${k}.wav`, trim(mono(X.syllable(w, k))));
if (what === 'loops') { // 前後各多留一點，App 循環時在接縫上淡接
  const PRE = Math.round(X.SR * 0.1), POST = Math.round(X.SR * 0.2);
  const put = (name, b) => { const n = b.l.length, w = x => { const o = new Float32Array(PRE + n + POST); for (let i = 0; i < o.length; i++) o[i] = x[(i - PRE + n) % n]; return o; }; wav(name + '.wav', w(b.l), w(b.r)); index[name] = { pre: PRE, len: n, sr: X.SR }; };
  for (const p of Object.keys(X.PIECES)) for (const [k, t] of [['w', 'wood'], ['g', 'glass'], ['f', 'felt']]) put(`m_${p}_${k}`, X.piece(p, t));
  for (const a of Object.keys(X.AMB)) put(`a_${a}`, X.AMB[a]());
}
fs.writeFileSync(path.join(out, `_${what}.json`), JSON.stringify(index));
