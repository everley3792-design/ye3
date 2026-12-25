#!/usr/bin/env python3
"""產生 assets/next/N.json：之後每一批新內容都用原生資料表的欄位寫，App 啟動時只補沒有的 id。"""
import json, os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '../../../app/src/main/assets/next')
os.makedirs(OUT, exist_ok=True)
W = {'N': 12, 'R': 8, 'SR': 5, 'SSR': 2}
DRINK = ()

def rows(name):
    for ln in open(os.path.join(HERE, name), encoding='utf-8'):
        ln = ln.rstrip('\n')
        if ln.strip() and not ln.startswith('#'):
            yield ln.split('|')

def pack1():
    prizes, shop = [], []
    for i, (m, r, t, d) in enumerate(rows('free_rewards.txt'), 1):
        if m == 'S':
            shop.append(dict(id=f'shop11_{i:03d}', title=t, category='不用錢的', description=d, costBells=int(r), realMoneyTwd=0, sortOrder=200 + i))
        else:
            prizes.append(dict(id=f'gc11_{i:03d}', machineId='small_joys' if m == 'G' else 'reality_reward', title=t, detail=d, rarity=r, weight=W[r], kind='reward', budgetTwd=0))
    return {'gacha_prizes': prizes, 'shop_items': shop}

if __name__ == '__main__':
    sys.path.insert(0, HERE); import next12, next123
    PACKS = {1: pack1, 2: next12.pack2, 3: next12.pack3, 4: next123.pack4}
    for n, f in PACKS.items():
        p = f(); json.dump(p, open(os.path.join(OUT, f'{n}.json'), 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
        print(n, {k: len(v) for k, v in p.items()})
