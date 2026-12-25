# 居民與玩家：100×130，腳底中心 (50,122)。frame: 0 站 1 眨眼 2/3 走 4 開心 5/6 背面走
from world import el,ci,rc,pa,g
INK='#4A382E'
def shade(h,f):  # f<0 變深
    h=h if len(h)==7 else '#FFFFFF'
    r,gg,b=[int(h[i:i+2],16) for i in(1,3,5)]
    t=(255,255,255) if f>0 else (60,40,60); a=abs(f)
    return '#%02X%02X%02X'%tuple(round(c+(k-c)*a) for c,k in zip((r,gg,b),t))
def legs(fr,col,shoe):
    dl,dr={2:(-5,3),3:(3,-5),5:(-5,3),6:(3,-5)}.get(fr,(0,0))
    s=''
    for x,d in((41,dl),(59,dr)): s+=rc(x-4.5,98+min(0,d),9,20,col,4)+el(x,118+d,8,5.5,shoe)
    return s
def arm(x,col,hand,rot,sl=16): return g(rc(-5,-3,10,sl+4,col,5)+ci(0,sl+3,5,hand),f'translate({x} 78) rotate({rot})')
def arms(fr,col,hand):
    a={0:(14,-14),1:(14,-14),2:(38,8),3:(-8,-38),4:(150,-150),5:(38,8),6:(-8,-38)}[fr]
    return arm(35,col,hand,a[0])+arm(65,col,hand,a[1])
def face(fr,dx=3,muzzle=None,blush='#FF9FA8',eye=INK,y=0):
    s=''
    if fr in(1,4): 
        k=-1 if fr==4 else 1
        for x in(38,62): s+=pa(f'M{x+dx-5} {50+y}q5 {5*k} 10 0',s=eye,w=2.8)
    else:
        for x in(38,62): s+=el(x+dx,50+y,3.7,5.4,eye)+ci(x+dx+1.2,48+y,1.6,'#fff')
    s+=el(30+dx,59+y,5.4,3.4,blush,.75)+el(70+dx,59+y,5.4,3.4,blush,.75)
    if muzzle is None:
        s+=(pa(f'M{45+dx} {58+y}q5 7 10 0z','#C4524F') if fr==4 else pa(f'M{46+dx} {58+y}q4 4 8 0',s=eye,w=2.4))
    return s
def muzzle(dx,c,nose=INK,fr=0,w=13):
    return el(50+dx,58,w,9.5,c)+el(50+dx,54,4,3,nose)+(pa(f'M{44+dx} 60q6 8 12 0z','#C4524F') if fr==4 else pa(f'M{45+dx} 60q2.5 3 5 0q2.500 3 5 0'.replace('.500','.5'),s=nose,w=2))
SH=el(50,121,25,5.5,'#3B4A2A',.2)
# 衣服
def outfit(kind,c,back=False):
    d=shade(c,-.18); l=shade(c,.45)
    base=pa('M36 74q14-6 28 0l5 30q-19 8-38 0z',c)
    if kind=='dress': return pa('M37 74q13-6 26 0l11 34q-24 9-48 0z',c)+pa('M27 104q23 8 46 0l1 4q-24 9-48 0z',l)+pa('M38 88q12 5 24 0',s=d,w=3)
    if kind=='overall': return pa('M36 74q14-6 28 0l5 30q-19 8-38 0z','#FFF6E4')+pa('M38 86h24l6 19q-18 7-36 0z',c)+pa('M41 74v14M59 74v14',s=c,w=5)+ci(41,87,2,'#FFE07A')+ci(59,87,2,'#FFE07A')
    if kind=='sweater': return base+pa('M34 84q16 6 32 0M32 93q18 7 36 0',s=l,w=4)+pa('M38 74q12 6 24 0',s=d,w=5)
    if kind=='cape': return pa('M34 74q16-8 32 0l12 34q-28 10-56 0z',d)+pa('M38 76q12-5 24 0l5 28q-17 7-34 0z',c)+(''if back else ci(50,79,4,'#FFE07A'))
    if kind=='shirt': return base+pa('M42 73l8 9 8-9',s='#fff',w=4)+pa('M50 84v18',s=d,w=2)+ci(50,90,1.8,'#fff')+ci(50,98,1.8,'#fff')
    if kind=='apron': return pa('M36 74q14-6 28 0l5 30q-19 8-38 0z','#FFF6E4')+pa('M41 80h18l5 25q-14 5-28 0z',c)+pa('M42 80l-3-7M58 80l3-7',s=c,w=3.500)+rc(45,91,10,8,l,3)
    if kind=='vest': return pa('M36 74q14-6 28 0l5 30q-19 8-38 0z','#FFF6E4')+pa('M36 74q4-3 8-3l1 35q-8 0-14-2zM64 74q-4-3-8-3l-1 35q8 0 14-2z',c)
    if kind=='hoodie': return base+pa('M34 74q16 12 32 0q-4 12-16 12t-16-12z',l)+pa('M42 92h16l3 9h-22z',d,None,0,.5)
    return base
SLEEVE={'overall':'#FFF6E4','apron':'#FFF6E4','vest':'#FFF6E4'}
# 髮型
def hair(kind,c,back=False):
    d=shade(c,-.2); l=shade(c,.35)
    cap=pa('M19 48Q16 16 50 15Q84 16 81 48Q76 36 64 33Q50 40 34 33Q24 38 19 48z',c)+pa('M34 23q12-6 24-2',s=l,w=4,o=.8)
    full=el(50,43,32,29,c)
    if kind=='short': return ('',full+pa('M34 24q12-6 24-2',s=l,w=4,o=.8) if back else cap)
    if kind=='bob': return (pa('M17 46Q16 13 50 13T83 46V64Q80 72 72 70V46H28V70Q20 72 17 64z',c)+el(50,56,30,16,d),(full+pa('M18 44h64v20q-32 12-64 0z',c)+pa('M34 24q12-6 24-2',s=l,w=4,o=.8)) if back else pa('M19 50Q17 15 50 15T81 50Q80 38 72 33Q48 42 28 33Q20 38 19 50z',c)+pa('M34 23q12-6 24-2',s=l,w=4,o=.8))
    if kind=='long': return (pa('M16 46Q14 12 50 12T84 46V88Q80 98 70 92H30Q20 98 16 88z',c)+pa('M28 60h44v32H28z',d),(full+pa('M17 44h66v46q-10 8-16 2q-8 6-17 1q-8 5-17-1q-8 5-16-2z',c)+pa('M34 24q12-6 24-2',s=l,w=4,o=.8)) if back else cap)
    if kind=='twin': return (ci(14,56,11,c)+ci(86,56,11,c)+el(12,68,8,12,c)+el(88,68,8,12,c),(full+pa('M34 24q12-6 24-2',s=l,w=4,o=.8) if back else cap)+ci(20,46,4,'#FF9CB6')+ci(80,46,4,'#FF9CB6'))
    if kind=='bun': return (ci(50,12,12,c)+ci(47,9,3,l,.8),full if back else cap)
    if kind=='curly':
        bl=''.join(ci(x,y,11,c) for x,y in((22,34),(32,21),(46,15),(60,16),(72,24),(80,38)))
        return (ci(20,52,11,c)+ci(80,52,11,c)+ci(24,64,9,c)+ci(76,64,9,c),(full+bl+ci(34,60,11,c)+ci(50,63,11,c)+ci(66,60,11,c)) if back else bl+ci(36,29,8,c)+ci(52,28,8,c)+ci(66,31,7,c)+ci(38,18,3,l,.8))
    return ('','')
def hat(kind,c):
    d=shade(c,-.2)
    if kind=='catear': return pa('M22 26L20 2L42 16zM78 26L80 2L58 16z',c)+pa('M25 20L24 8L35 15zM75 20L76 8L65 15z','#FFC2CE')
    if kind=='bunny': return el(36,4,7,20,c,1,' transform="rotate(-10 36 4)"')+el(64,4,7,20,c,1,' transform="rotate(10 64 4)"')+el(36,5,3.4,14,'#FFC2CE',1,' transform="rotate(-10 36 5)"')+el(64,5,3.4,14,'#FFC2CE',1,' transform="rotate(10 64 5)"')
    if kind=='straw': return el(50,26,42,9,'#D9AE5F')+el(50,24,42,8.500,'#F0CB7E')+pa('M28 23q0-22 22-22t22 22q-22 8-44 0z','#F0CB7E')+pa('M28 20q22 8 44 0v5q-22 8-44 0z',c)
    if kind=='beret': return pa('M18 26Q18 4 50 5T84 24Q80 32 50 30T18 26z',c)+rc(48,0,5,8,d,2)+pa('M24 27q26 8 54-1',s=d,w=4)
    if kind=='witch': return el(50,25,42,8,d)+pa('M30 24Q38 2 62-18Q58 0 70 24Q50 32 30 24z',c)+pa('M31 20q19 8 38 0l1 5q-20 8-40 0z','#FFE07A')
    if kind=='flower': return ''.join(ci(x,y,6.500,k)+ci(x,y,2.4,'#FFE48A') for x,y,k in((24,28,'#FF9CB6'),(37,20,'#fff'),(50,17,'#FFD84D'),(63,20,'#fff'),(76,28,'#FF9CB6')))+pa('M30 25l-3-5M44 18l0-6M57 18l2-6M70 24l4-5',s='#6DB653',w=3)
    if kind=='phone': return pa('M18 48Q16 10 50 10T82 48',s=d,w=5)+rc(11,40,13,22,c,6)+rc(76,40,13,22,c,6)
    if kind=='leaf': return pa('M50 16V4',s='#6DB653',w=4)+pa('M50 6Q34 4 32-10Q50-12 50 6zM50 6Q66 2 70-10Q52-14 50 6z','#7CCB5E')
    return ''
def person(fr,skin='#FFE3CC',hk='bob',hc='#6B4A3A',ok='overall',oc='#5FB7E8',hat_='none',htc='#F6A5C0',leg='#FFF6E4',shoe='#B9784B'):
    back=fr>=5; bh,fh=hair(hk,hc,back)
    sl=SLEEVE.get(ok,oc)
    s=SH+('' if back else bh)+legs(fr,leg,shoe)+outfit(ok,oc,back)+arms(fr,sl,skin)
    s+=el(50,48,31,28,skin)+('' if back else el(20,52,4,6,skin)+el(80,52,4,6,skin)+face(fr))
    s+=(bh if back and hk in('twin','bun') else '')+fh
    return s+g(hat(hat_,htc or '#F6A5C0'),'')
def animal(fr,kind,c,c2,ok,oc,acc=''):
    back=fr>=5; d=shade(c,-.18); s=SH; dx=0 if back else 3
    tail={'cat':pa('M66 100q24 2 20-24',s=d,w=9),'bear':ci(72,100,6,d),'deer':el(70,98,7,5,'#fff'),'bird':pa('M58 96Q84 104 88 122Q66 122 52 106z',c2),'pango':pa('M62 98Q90 98 92 118Q70 122 54 108z',d),'civet':pa('M66 100q28 0 24-28',s=c2,w=10),'spirit':''}[kind]
    ears={'cat':pa('M22 34L18 6L44 20zM78 34L82 6L56 20z',c)+pa('M26 27L24 14L36 21zM74 27L76 14L64 21z','#FFC9C9'),
     'bear':ci(24,24,11,c)+ci(76,24,11,c)+ci(24,25,5.500,c2)+ci(76,25,5.500,c2),
     'deer':pa('M34 20Q28 6 18 2M28 9Q20 12 15 10M66 20Q72 6 82 2M72 9Q80 12 85 10',s='#A87B4F',w=5)+el(17,38,12,7,c,1,' transform="rotate(20 17 38)"')+el(83,38,12,7,c,1,' transform="rotate(-20 83 38)"')+el(17,38,7,4,'#FFD0C4',1,' transform="rotate(20 17 38)"')+el(83,38,7,4,'#FFD0C4',1,' transform="rotate(-20 83 38)"'),
     'bird':pa('M50 22Q44 4 34 4Q42 10 40 22zM52 22Q56 2 66 4Q58 10 60 22z',c),
     'pango':el(22,34,6,8,c)+el(78,34,6,8,c),'civet':ci(24,24,9,c)+ci(76,24,9,c)+ci(24,25,4.500,'#FFC9C9')+ci(76,25,4.500,'#FFC9C9'),
     'spirit':pa('M38 22Q20 14 18-6Q42-4 44 20zM62 22Q80 14 82-6Q58-4 56 20z','#9ADF9C')+pa('M40 20Q30 10 24 2M60 20Q70 10 76 2',s='#6CC27A',w=3)}[kind]
    s+=tail+legs(fr,c if kind!='bird' else '#F2A24B',d if kind!='bird' else '#E08A34')+outfit(ok,oc,back)+arms(fr,SLEEVE.get(ok,oc),c)
    s+=ears+el(50,48,32,28,c)
    if kind=='pango': s+=''.join(pa(f'M{x} {y}q7 8 14 0',s=d,w=3) for x,y in((30,24),(44,20),(58,24),(36,32),(51,32)))
    if back: return s+acc
    if kind=='cat': s+=pa('M40 21q-2 8 1 14M60 21q2 8-1 14',s='#fff',w=5)+pa('M50 20v13',s=d,w=5)+pa('M19 44q7 1 9 4M81 44q-7 1-9 4M20 55q7-1 9 0M80 55q-7-1-9 0',s=d,w=3)
    if kind=='civet': s+=pa(f'M{44+dx} 22h12l3 32h-18z','#fff')+el(38+dx,49,9,9,c2,.9)+el(62+dx,49,9,9,c2,.9)
    if kind=='deer': s+=''.join(ci(x,y,2.8,'#FFF3DF') for x,y in((40,26),(50,23),(60,26),(33,33),(67,33)))
    if kind=='bird':
        s+=el(50+dx,60,20,13,'#fff' if c2!='#8A5B3C' else '#F6E6CF')+face(fr,dx,1)+(pa(f'M{40+dx} 57q10-7 20 0q-4 11-10 11t-10-11z','#EE6A50')+pa(f'M{41+dx} 59q9 4 18 0',s='#C24E38',w=2))
    elif kind=='spirit': s+=face(fr,dx)+pa(f'M{50+dx} 27l2.600 5.400 6 .8-4.300 4.200 1 6-5.300-2.900-5.300 2.900 1-6-4.300-4.200 6-.8z'.replace('00 ','00 '),'#FFD75E')
    else: s+=muzzle(dx,'#FFF3E2' if kind!='pango' else '#F7DFC2',INK,fr)+face(fr,dx,1,eye='#fff' if False else INK)
    return s+acc
GLASS=ci(41,50,9.5,'none')
def glasses(c='#7A4F2D'): return ''.join(f'<circle cx="{x}" cy="50" r="9.5" fill="#fff" fill-opacity=".25" stroke="{c}" stroke-width="2.6"/>' for x in(41,65))+pa('M50.500 50h5',s=c,w=2.6)
def goggles(): return rc(20,24,60,8,'#6E5B4C',4)+''.join(f'<circle cx="{x}" cy="27" r="9" fill="#9BE0EE" stroke="#C98F4E" stroke-width="4"/>' for x in(38,62))
def bag(): return pa('M36 74L68 100',s='#8E5F3A',w=4)+rc(60,94,20,16,'#C98F5B',5)+pa('M60 98q10 8 20 0',s='#8E5F3A',w=2.500)
def book(): return g(rc(-9,-6,18,14,'#5FAFD3',2)+rc(-1,-6,2,14,'#fff'),'translate(36 98) rotate(-10)')
def scarf(c): return pa('M32 72q18 10 36 0l1 8q-19 9-38 0z',c)+pa('M60 78l8 18-9 2-5-17z',shade(c,-.15))
FOLK={
 'lifa':lambda f:animal(f,'spirit','#FFF6E2','#fff','cape','#45C6B2'),
 'wren':lambda f:animal(f,'bird','#A9744B','#8A5B3C','vest','#5E8F6E','' if f>=5 else glasses()+book()),
 'fawn':lambda f:animal(f,'deer','#D9985E','#fff','apron','#7CC86A','' if False else g(hat('straw','#FF9CB6'),'translate(0 -2) scale(1 .96)')if False else ''),
 'bear':lambda f:animal(f,'bear','#4E4650','#6B606C','apron','#E08A4A',goggles()if f<5 else rc(20,24,60,8,'#6E5B4C',4)),
 'leopard':lambda f:animal(f,'cat','#D8A968','#9A6D3E','vest','#6C8FD6'),
 'magpie':lambda f:animal(f,'bird','#3F7FD0','#2D62B0','shirt','#3F7FD0','' if f>=5 else bag()),
 'pango':lambda f:animal(f,'pango','#C49A74','#fff','apron','#66BF75'),
 'civet':lambda f:animal(f,'civet','#8A6A56','#5A4338','sweater','#45C6B2',scarf('#FFB84D')if f<5 else ''),
 'future':lambda f:person(f,'#FFE3CC','long','#C9A9E8','cape','#8189FF','flower','#FFD84D'),
}
# 四腳毛孩：70×56，腳底 (35,50)
def pet(kind,c,fr=0):
    d=shade(c,-.18); l=shade(c,.55); a={0:(0,0,0,0),1:(0,0,0,0),2:(-3,2,2,-3),3:(2,-3,-3,2)}[fr]
    s=el(35,51,25,4,'#3B4A2A',.18)
    if kind=='cat': s+=pa('M13 34Q2 28 7 13',s=c,w=6)
    if kind=='dog': s+=pa('M13 32Q5 26 9 17',s=c,w=7)
    if kind=='rabbit': s+=ci(11,37,6,'#fff')
    for x,k in zip((19,27,40,48),a): s+=rc(x-3.5+k,38,7,13,d if x in(27,40) else c,3.5)
    s+=el(32,35,21,11.500,c)+el(34,40,14,5.500,l,.7)
    hx,hy=50,24
    if kind=='cat': s+=pa(f'M{hx-14} {hy-4}L{hx-13} {hy-20}L{hx-2} {hy-11}zM{hx+14} {hy-4}L{hx+13} {hy-20}L{hx+2} {hy-11}z',c)
    if kind=='rabbit': s+=el(hx-6,hy-20,4.4,12,c,1,f' transform="rotate(-8 {hx-6} {hy-20})"')+el(hx+6,hy-19,4.4,12,c,1,f' transform="rotate(12 {hx+6} {hy-19})"')+el(hx-6,hy-20,2,8,'#FFC2CE',1,f' transform="rotate(-8 {hx-6} {hy-20})"')
    s+=el(hx,hy,15.500,13.500,c)
    if kind=='dog': s+=el(hx-14,hy+1,5,10,d,1,f' transform="rotate(12 {hx-14} {hy})"')+el(hx+14,hy+1,5,10,d,1,f' transform="rotate(-12 {hx+14} {hy})"')
    if kind=='cat': s+=pa(f'M{hx-3} {hy-12}v6M{hx+3} {hy-12}v6',s=d,w=2.500)
    s+=el(hx+2,hy+5.500,6,4,'#FFF6E8')
    if fr==1: s+=pa(f'M{hx-7} {hy}q2.500 2.500 5 0M{hx+5} {hy}q2.500 2.500 5 0',s=INK,w=2)
    else: s+=el(hx-4.500,hy,2.1,3,INK)+el(hx+8,hy,2.1,3,INK)+ci(hx-3.900,hy-1,.9,'#fff')+ci(hx+8.600,hy-1,.9,'#fff')
    return s+el(hx+2,hy+3.500,2,1.400,'#E8848E')+el(hx-8,hy+5,2.600,1.600,'#FF9FA8',.7)+el(hx+11,hy+5,2.200,1.600,'#FF9FA8',.7)
if __name__=='__main__':
    from playwright.sync_api import sync_playwright
    cells=[(k,f(fr)) for k,f in FOLK.items() for fr in(0,2,4,5)]
    cells+=[('p',person(0,'#FFE3CC',h,c,o,oc,ht,hc)) for h,c,o,oc,ht,hc in(('bob','#6B4A3A','overall','#5FB7E8','none',''),('short','#3A3340','hoodie','#FFB84D','catear','#3A3340'),('long','#F2A3BE','dress','#B9A6F2','flower','#FFFFFF'),('twin','#8FD8C8','sweater','#FF9CB6','beret','#EF6F61'),('bun','#D9A55A','apron','#7CC86A','straw','#FF8F7C'),('curly','#A65A3A','cape','#45C6B2','witch','#6B58C2'),('short','#E9E3F2','shirt','#5E8F6E','bunny','#FFFFFF'),('bob','#5B6BC0','vest','#8E5F3A','phone','#45C6B2'),('bob','#5B6BC0','vest','#8E5F3A','leaf','#45C6B2'))]
    cells+=[('p',person(5,'#FFE3CC',h,c,'dress','#5FB7E8')) for h,c in(('bob','#6B4A3A'),('short','#3A3340'),('long','#F2A3BE'),('twin','#8FD8C8'),('bun','#D9A55A'),('curly','#A65A3A'))]
    h='<body style="margin:0;background:#A3DE7E;display:flex;flex-wrap:wrap;width:1500px">'+''.join(f'<svg width="125" height="195" viewBox="-5 -26 110 156">{s}</svg>' for _,s in cells)
    h+=''.join(f'<svg width="150" height="130" viewBox="0 -8 70 66">{pet(k,c,f)}</svg>' for k,c in(('cat','#F0A860'),('cat','#5A5160'),('dog','#E8C79A'),('rabbit','#FFFFFF'),('rabbit','#C9A58A')) for f in(0,2))
    with sync_playwright() as p:
        b=p.chromium.launch(); pg=b.new_page(viewport={'width':1500,'height':1300}); pg.set_content(h); pg.screenshot(path='folk.png',full_page=True)
