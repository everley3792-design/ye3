"""把 tools/content 的文字檔合成 assets/tea.json。"""
import json,re,os
os.chdir(os.path.dirname(os.path.abspath(__file__)))
def rd(f): return [l.rstrip('\n') for l in open(f,encoding='utf8')]
def cond(c):
    o={}
    for t in c.split():
        if t=='first': o['first']=1
        elif t.startswith('h'): a,b=t[1:].split('-'); o['h']=[int(a),int(b)]
        elif t.startswith('s='): o['s']=t[2:]
        elif t.startswith('on='): o['on']=t[3:]
        elif t.startswith('moon='): o['moon']=t[5:]
        elif t.startswith('date='): o['date']=t[5:].split(',')
        else: raise SystemExit('cond '+t)
    return o
posts=[];cat=''
for l in rd('tea_posts.txt'):
    if not l or l[0]=='#': continue
    if l[0]=='[': cat=l[1:-1]; continue
    p=l.split('|'); assert len(p)>=4,l
    e={'id':f'p{len(posts)+1:03d}','a':p[0],'t':p[3],'g':[x for x in p[2].split(',') if x],**cond(p[1])}
    n=[[x[0],x[2:]] for x in p[4:] if x]; 
    if n: e['n']=n
    posts.append(e)
stories=[]
for l in rd('tea_stories.txt'):
    if not l or l[0]=='#': continue
    p=l.split('|'); stories.append({'id':f's{len(stories)+1:03d}','a':p[0],'t':p[2],**cond(p[1])})
com={};
for f in('tea_comments.txt','tea_comments2.txt'):
    k=''
    for l in rd(f):
        if not l or l[0]=='#': continue
        if l[0]=='[': k=l[1:-1]; continue
        who='h'; t=l
        if l[:2] in('A=','K='): who=l[0]; t=l[2:]
        com.setdefault(k,[]).append([who,t])
rep={}
for f in('tea_replies.txt','tea_replies2.txt'):
    k=''
    for l in rd(f):
        if not l or l[0]=='#': continue
        if l[0]=='[':
            b=l[1:-1].split('|'); k=b[0]; rep.setdefault(k,{'q':[],'t':[]})
            if len(b)>1: rep[k]['q']+= [x for x in b[1].split(',') if x and not x.startswith('（')]
            continue
        rep[k]['t'].append(l)
mis={};k=''
for l in rd('tea_misc.txt'):
    if not l: continue
    if l[0]=='[': k=l[1:-1]; mis[k]=[]; continue
    mis[k].append(l.split('|') if '|' in l else l)
arts={p['a'] for p in posts}|{s['a'] for s in stories}
for a in arts: assert os.path.exists(f'../../app/src/main/assets/tea/{a}.webp'),a
out={'posts':posts,'stories':stories,'comments':com,'replies':[{'k':k,**v} for k,v in rep.items()],'forms':mis['forms'],'polls':mis['polls'],'asks':mis['asks']}
json.dump(out,open('../../app/src/main/assets/tea.json','w',encoding='utf8'),ensure_ascii=False,separators=(',',':'))
print('貼文',len(posts),'限時',len(stories),'留言',sum(map(len,com.values())),'回覆',sum(len(v['t']) for v in rep.values()),'形象卡',len(mis['forms']),'KB',os.path.getsize('../../app/src/main/assets/tea.json')//1024)
seen={}
for p in posts:
    if p['t'] in seen: print('重複',p['t'])
    seen[p['t']]=1
bad=re.compile('內臟|羊肉|鵝肉|茄子|苦瓜|青豆|芋頭|榴槤|燕麥|皮蛋|香菜|清酒')
for p in posts+stories: 
    if bad.search(p['t']): print('忌口',p['t'])
