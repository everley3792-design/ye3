import sys,json,re; sys.path.insert(0,'../isl')
from world import *
def spr(n,x,y,k,snow=False):
    a,w,h,ax,ay=SPR[n]; return f'<g transform="translate({x} {y}) scale({k}) translate({-ax} {-ay})">{a}{SNOW.get(n,"") if snow else ""}</g>'
def body(sn):
    s='<path d="M-10 78Q60 48 140 74T290 62T370 60V130H-10z" fill="$hill1"/><path d="M-10 96Q70 70 170 94T370 80V130H-10z" fill="$g1"/><path d="M-10 110Q110 94 220 110T370 104V130H-10z" fill="$g2"/>'
    s+=''.join(f'<path d="M{x} {y}q2-6 4 0q2-7 4 0q2-6 4 0" fill="$gs"/>' for x,y in((142,113),(190,106),(300,116),(96,107)))
    for x,y,c in((120,104,'$fl1'),(172,116,'$fl2'),(206,103,'$fl3'),(28,112,'$fl2')): s+=f'<g transform="translate({x} {y}) scale(.55)">{flowers(0,0,c)}</g>'
    return s+spr('treeA',50,104,.42,sn)+spr('tree',314,106,.44,sn)+spr('treeB',342,111,.36,sn)+spr('home',262,108,.30,sn)+spr('bush',218,112,.36,sn)
mini=lambda s:re.sub(r'(\d+\.\d)\d+',r'\1',s)
fx={k:FIX[k] for k in('win','win2')}
json.dump({'seasons':SEASONS,'fix':fx,'body':mini(body(False)),'bodySnow':mini(body(True))},open('/home/claude/lifa-android/app/src/main/assets/hero.json','w'),separators=(',',':'))
