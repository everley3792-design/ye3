#!/usr/bin/env python3
"""
把網頁版 v6 內容包（CONTENT_V6，由 tools/content_v6_web.json 匯出）轉成原生版的資料表欄位格式，
輸出 app/src/main/assets/content_v6.json。原生版啟動時由 ContentPackV6 依 id 合併進 Room。
用法：python3 tools/gen_content_v6.py
"""
import json, os
HERE = os.path.dirname(os.path.abspath(__file__))
src = json.load(open(os.path.join(HERE, 'content_v6_web.json'), encoding='utf-8'))
C = src['C']
MACHINE_MAP = {'universe_hint': 'gm_hint', 'reality_reward': 'gm_reward'}
NEW_FRAGS = ['fr_ink', 'fr_coin', 'fr_page', 'fr_moss', 'fr_mint', 'fr_moon', 'fr_shell', 'fr_thread']

def reward(r):
    if not r: return None
    return {'type': r.get('type', 'bells'), 'amount': r.get('amount', 0), 'fragmentId': r.get('fragmentId', ''), 'text': r.get('text', ''),
            'label': r.get('label', ''), 'partKind': r.get('partKind', 'prefix'), 'itemId': r.get('itemId', '')}

def perks(ps):
    return [{'lv': p['lv'], 'name': p['name'], 'fx': p['fx'], 'v': p.get('v', 1), 'text': p.get('text', ''), 'tag': p.get('tag', ''), 'reward': reward(p.get('reward'))} for p in ps]

def energy(q):
    fit = q.get('energyFit') or []
    if q['tier'] == 'low' or ('low' in fit and len(fit) <= 3 and q['tier'] == 'daily'): return 'low'
    if set(q.get('tags') or []) & {'art', 'write', 'commission'} and q['tier'] in ('weekly', 'main', 'monthly'): return 'surge'
    return 'steady'

out = {}
frags = [{'id': f['id'], 'name': f['name'], 'icon': f['icon'], 'colorHex': f['color'], 'count': f.get('count', 0), 'desc': f.get('desc', '')} for f in C['fragments']]
if src.get('scroll'):
    s = src['scroll']; frags.append({'id': s['id'], 'name': s['name'], 'icon': s.get('icon', 'scroll'), 'colorHex': s.get('color', '#C9A47A'), 'count': 0, 'desc': s.get('desc', '')})
out['fragments'] = frags
out['items'] = [{'id': i['id'], 'name': i['name'], 'icon': i['icon'], 'colorHex': i['color'], 'fx': i['fx'], 'v': i.get('v', 0), 'hours': i.get('hours', 0),
                 'uses': i.get('uses', -1), 'desc': i['desc'], 'npcId': i.get('npc', ''), 'sortOrder': n} for n, i in enumerate(C['items'])]
out['skillPatch'] = {k: {'tags': v['tags'], 'perks': perks(v['perks'])} for k, v in C['skillPatch'].items()}
out['skills'] = [{'id': s['id'], 'name': s['name'], 'icon': s['icon'], 'colorHex': s['color'], 'level': 1, 'exp': 0, 'desc': s['desc'], 'perk': '', 'linkedOverrideId': '',
                  'keywords': [], 'sortOrder': 20 + n, 'tags': s['tags'], 'perks': perks(s['perks'])} for n, s in enumerate(C['skills'])]
out['chains'] = [{'id': c['id'], 'name': c['name'], 'icon': c['icon'], 'colorHex': c['color'], 'doneText': c['done'], 'rewards': [reward(r) for r in c['rewards']]} for c in C['chains']]
qs = []
for n, q in enumerate(C['quests']):
    tr = q.get('track') or {}
    rv = q.get('reveal') or {}
    qs.append({'id': q['id'], 'title': q['title'], 'tier': q['tier'], 'category': q['category'], 'note': q.get('note', ''), 'durationMin': q.get('durationMin', 0),
               'rewardBells': q['rewardBells'], 'rewardTickets': q.get('rewardTickets', 0), 'rewardSeals': 0, 'energy': energy(q), 'status': 'todo',
               'subtasks': [{'id': s['id'], 'text': s['text'], 'done': False} for s in q.get('subtasks', [])], 'target': q.get('target', 1), 'progress': 0,
               'moon': q.get('moon', 'any'), 'season': q.get('season', ''), 'rolling': q.get('rolling', False), 'skillId': q.get('skillId', ''),
               'dropFragmentId': q.get('dropFragmentId', ''), 'dropQty': q.get('dropQty', 1), 'sortOrder': 100 + n,
               'tags': q.get('tags', []), 'chainId': q.get('chain', ''), 'chainStep': q.get('chainStep', 0), 'afterId': q.get('after', ''), 'needSkill': q.get('needSkill', ''),
               'trackStat': tr.get('stat', ''), 'trackPer': tr.get('per', 1), 'hidden': q.get('hidden', False),
               'revealStat': rv.get('stat', ''), 'revealGte': rv.get('gte', 0), 'revealHint': q.get('revealHint', '')})
out['quests'] = qs
out['shop'] = [{'id': s['id'], 'title': s['title'], 'category': s['category'], 'description': s['description'], 'costBells': s['costBells'], 'costSeals': 0,
                'realMoneyTwd': s['realMoneyCostTWD'], 'requiresDepositTwd': s.get('requiresDepositGoalTWD', 0), 'needsCooling': s['needsCoolingLock'],
                'coolingHours': s.get('coolingHours', 24), 'isFood': s['category'] in ('日常快樂券', '美食與收藏券'), 'sortOrder': 100 + n} for n, s in enumerate(C['shop'])]
KIND = {'hint': 'affirmation', 'english': 'affirmation', 'tarot': 'affirmation', 'oc_spark': 'affirmation', 'reward': 'reward', 'joy': 'reward',
        'loot': 'loot', 'title': 'loot', 'memory': 'memory', 'oc_new': 'oc', 'shift_new': 'shift_new'}
def prize(p, mid):
    rw = p.get('reward')
    rewards = [{'type': 'fragment', 'amount': rw.get('amount', 2), 'fragmentId': f, 'text': '', 'label': '', 'partKind': 'prefix', 'itemId': ''} for f in NEW_FRAGS] if rw and rw.get('type') == 'pack' else ([reward(rw)] if rw else [])
    return {'id': p['id'], 'machineId': MACHINE_MAP.get(mid, mid), 'title': p['title'], 'detail': p.get('detail', ''), 'rarity': p['rarity'], 'weight': p['weight'],
            'kind': KIND.get(p['kind'], 'affirmation'), 'budgetTwd': p.get('budgetTWD', 0), 'rewards': rewards, 'memorySrc': p.get('src', ''), 'noDup': p.get('noDup', False)}
machines, prizes = [], []
for m in C['machines']:
    machines.append({'id': m['id'], 'name': m['name'], 'track': 'reward' if m['id'] == 'small_joys' else 'hint', 'costType': m['costType'], 'cost': m['cost'],
                     'freeDaily': m.get('freeDaily', 0), 'pityEvery': m['pityEvery'], 'pityRarity': m['pityRarity'], 'colorHex': m['color'],
                     'shortName': m.get('short', ''), 'icon': m.get('icon', 'gacha'), 'desc': m.get('desc', '')})
    prizes += [prize(p, m['id']) for p in m['pool']]
prizes += [prize(p, 'universe_hint') for p in C['hintAdd']] + [prize(p, 'reality_reward') for p in C['rewardAdd']]
out['machines'], out['prizes'] = machines, prizes
out['machinePatch'] = {MACHINE_MAP[k]: {'shortName': v['short'], 'icon': v['icon'], 'desc': v['desc']} for k, v in C['machinePatch'].items()}
out['recipes'] = [{'id': r['id'], 'name': r['name'], 'desc': r['desc'], 'inputs': r['inputs'], 'outType': r['outType'], 'outTitle': r.get('outTitle', ''),
                   'outAmount': r.get('outAmount', 1), 'outFragmentId': r.get('outFragmentId', ''), 'outItemId': r.get('outItemId', ''),
                   'needSkill': r.get('needSkill', ''), 'skillId': r.get('skillId', '')} for r in C['recipes']]
out['expeditions'] = [{'id': e['id'], 'name': e['name'], 'place': e['place'], 'minutes': e['minutes'], 'colorHex': e['color'], 'postcards': e['postcards'],
                       'ocPrompts': e['ocPrompts'], 'words': e['words'], 'fragmentId': e['fragId'], 'fragMin': e['fragMin'], 'fragMax': e['fragMax'],
                       'fragChance': e['fragChance'], 'skillId': e['skillId']} for e in C['expeditions']]
out['fates'] = [{'id': f['id'], 'title': f['title'], 'kind': f['kind'], 'note': f.get('note', ''), 'minutes': f['minutes'], 'rewardBells': f['rewardBells'],
                 'rewardTickets': f.get('rewardTickets', 0), 'dropFragmentId': f.get('dropFragmentId', ''), 'dropQty': f.get('dropQty', 1), 'enabled': True,
                 'tags': f.get('tags', []), 'season': f.get('season', ''), 'energy': f.get('energy', []), 'needSkill': f.get('needSkill', '')} for f in C['fates']]
out['bosses'] = [{'id': b['id'], 'name': b['name'], 'shape': b['shape'], 'colorHex': b['color'], 'desc': b['desc'], 'unit': b['unit'], 'hpMax': b['hpMax'], 'hp': b['hp'],
                  'steps': b.get('steps', []), 'rewardBells': b['rewardBells'], 'rewardTickets': b['rewardTickets'], 'rewardSeals': b['rewardSeals'],
                  'dropFragmentId': b.get('dropFragmentId', ''), 'dropQty': b.get('dropQty', 2), 'realReward': b.get('realReward', ''), 'status': 'active',
                  'weak': b.get('weak', ''), 'phaseLine': b.get('phaseLine', ''), 'elite': b.get('elite', False)} for b in C['bosses']]
out['wheels'] = [{'id': w['id'], 'name': w['name'], 'items': w['items'], 'filterFoods': w['id'] == 'wh_drink', 'spins': 0} for w in C['wheels']]
out['titles'] = [{'id': t['id'], 'kind': 'prefix', 'text': t['text'], 'icon': 'star', 'locked': t['locked'], 'hint': t['hint']} for t in C['prefixes']] + \
                [{'id': t['id'], 'kind': 'suffix', 'text': t['text'], 'icon': 'star', 'locked': t['locked'], 'hint': t['hint']} for t in C['suffixes']]
folders, affs = [], []
for n, f in enumerate(C['affFolders']):
    folders.append({'id': f['id'], 'name': f['name'], 'icon': 'sparkle', 'colorHex': f['color'], 'pushEnabled': True, 'sortOrder': 50 + n})
    affs += [{'id': a['id'], 'folderId': f['id'], 'text': a['text'], 'fav': False} for a in f['items']]
out['affFolders'], out['affirmations'] = folders, affs
out['chest'] = [{'id': c['id'], 'pool': 'daily', 'weight': c['weight'], 'type': c['type'], 'amount': c['amount'], 'fragmentId': c.get('fragmentId', ''), 'label': c['label']}
                for c in C['chestAdd'] if c['type'] == 'fragment']
dst = os.path.join(HERE, '..', 'app', 'src', 'main', 'assets', 'content_v6.json')
json.dump(out, open(dst, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
print({k: len(v) for k, v in out.items()}, os.path.getsize(dst))
