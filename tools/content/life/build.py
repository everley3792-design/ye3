#!/usr/bin/env python3
# 霖蘅的生活資料庫 → assets/life.json
import json,re,os
H=os.path.dirname(os.path.abspath(__file__)); rd=lambda n:[l.rstrip('\n') for l in open(f'{H}/{n}') if l.strip() and not l.startswith('# ') ]
acts=[];key={'=':'say','-':'note','*':'story','+':'post','?':'ask','!':'back'}
for l in rd('acts.txt'):
    if l[0]=='@':
        i,n,ic,art,pl,b,k=l[1:].split('|'); acts.append(dict(id=i,name=n,icon=ic,art=art,place=pl,busy=int(b),kind=k,say=[],note=[],story=[],post=[],ask=[],back=[]))
    elif l[0]!='#': acts[-1][key[l[0]]].append(l[1:])
talk={};cur=None
for l in rd('talk.txt'):
    m=re.match(r'\[(\w+)\]$',l)
    if m: cur=talk.setdefault(m[1],[])
    else: cur.append(l)
chains=[]
for l in rd('chains.txt'):
    if l[0]=='?': chains.append(dict(id=f'c{len(chains)+1}',q=l[1:],a=[]))
    else: chains[-1]['a'].append(l[1:].split('|',1))
inv=[]
F='id name act icon place min ask yes no go done story'.split()
for l in rd('invites.txt'):
    p=l.split('|'); assert len(p)==12,(len(p),l); d=dict(zip(F,p)); d['min']=int(d['min']); inv.append(d)
calls=[]
for l in rd('calls.txt'):
    if l[0]=='@': i,n,s,ic,a,w=l[1:].split('|'); calls.append(dict(id=i,name=n,sub=s,icon=ic,art=a,who=w,lines=[]))
    elif l[0]=='#': continue
    elif l[0]=='>': k,r=l[1:].split('|',1); calls[-1]['lines'][-1]['r'].append([k,r])
    else: calls[-1]['lines'].append(dict(t=l.lstrip('?'),q=int(l[0]=='?'),r=[]))
fans=[];folk=[];com={};her=[];cur=None
for l in rd('fans.txt'):
    if l=='[路人]': cur='folk';continue
    if l=='[回她]': cur='her';continue
    m=re.match(r'\[評 (\w+)\]$',l)
    if m: cur=com.setdefault(m[1],[]);continue
    if l[0]=='#': continue
    if cur is None: a=l.split('|'); fans.append(dict(id=a[0],name=a[1],color=a[2],icon=a[3],tone=a[4]))
    elif cur=='folk': folk.append(l.split('|'))
    elif cur=='her': her.append(l)
    else: cur.append(l)
songs=[l.split('|') for l in rd('songs.txt') if not l.startswith('#')]
# 檢查
ids={a['id'] for a in acts}; art=set(f.split('.')[0] for f in os.listdir(H+'/../../../app/src/main/assets/tea'))
for a in acts: assert a['art'] in art,a['art']; assert a['say'] and a['note'],a['id']
for i in inv: assert i['act'] in ids,i
for c in calls: assert c['art'] in art,c['art']
out=dict(acts=acts,talk=talk,chains=chains,invites=inv,calls=calls,fans=fans,folk=folk,comments=com,her=her,songs=songs)
json.dump(out,open(H+'/../../../app/src/main/assets/life.json','w'),ensure_ascii=False,separators=(',',':'))
print({k:len(v) for k,v in out.items()},'句',sum(len(a[k]) for a in acts for k in key.values())+sum(map(len,talk.values()))+sum(map(len,com.values())))
