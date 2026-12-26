#!/usr/bin/env python3
"""把 synth.js 的聲音做成 App 用的 ogg：python3 tools/sound/build.py。需要 node 和 ffmpeg（libvorbis）。
輸出：app/src/main/assets/snd/*.ogg（音效、說話聲、音樂、環境音）、snd/index.json、res/raw/n_*.ogg（通知鈴聲）。"""
import json, os, shutil, subprocess, sys, tempfile
from concurrent.futures import ThreadPoolExecutor
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(os.path.dirname(HERE))
OUT = os.path.join(ROOT, 'app/src/main/assets/snd'); RAW = os.path.join(ROOT, 'app/src/main/res/raw')
tmp = tempfile.mkdtemp(prefix='lifa-snd-')
def node(what, sr): subprocess.run(['node', os.path.join(HERE, 'build.js'), os.path.join(tmp, what), what], check=True, env={**os.environ, 'LIFA_SR': str(sr)})
def ogg(src, dst, q): subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', src, '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', '-c:a', 'libvorbis', '-q:a', str(q), dst], check=True)
node('cues', 48000); node('voices', 48000); node('loops', 32000)
shutil.rmtree(OUT, ignore_errors=True); os.makedirs(OUT); os.makedirs(RAW, exist_ok=True)
jobs = []
for what, q in (('cues', 3), ('voices', 3), ('loops', 0)):
    for f in sorted(os.listdir(os.path.join(tmp, what))):
        if f.endswith('.wav'): jobs.append((os.path.join(tmp, what, f), os.path.join(OUT, f[:-4] + '.ogg'), q))
# 通知鈴聲：固定用木琴那一套，放在 res/raw 才能給通知頻道用
for n in ('r_pill', 'r_event', 'r_timer', 'r_her', 'r_soft'):
    p = os.path.join(tmp, 'cues', f'w_{n}.wav'); p = p if os.path.exists(p) else os.path.join(tmp, 'cues', f'x_{n}.wav'); jobs.append((p, os.path.join(RAW, 'n_' + n[2:] + '.ogg'), 4))
with ThreadPoolExecutor(8) as ex: list(ex.map(lambda j: ogg(*j), jobs))
cues = json.load(open(os.path.join(tmp, 'cues', '_cues.json'))); loops = json.load(open(os.path.join(tmp, 'loops', '_loops.json')))
json.dump({'cues': cues, 'loops': loops, 'syllables': 12}, open(os.path.join(OUT, 'index.json'), 'w'), separators=(',', ':'))
size = lambda pre: sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT) if f.startswith(pre)) // 1024
print(len(jobs), '個檔', {k: f'{size(k)} KB' for k in ('w_', 'g_', 'f_', 'x_', 'v_', 'm_', 'a_')}, '合計', sum(os.path.getsize(os.path.join(OUT, f)) for f in os.listdir(OUT)) // 1024, 'KB'); shutil.rmtree(tmp)
