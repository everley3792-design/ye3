"""茶話插畫的零件（原創，720×720）。"""
import random
from math import sin,cos,pi
_id=[0]
def nid(): _id[0]+=1; return f'i{_id[0]}'
def P(d,f='none',s=None,w=0,x=''): return f'<path d="{d}" fill="{f}"'+(f' stroke="{s}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"' if s else '')+f' {x}/>'
def L(d,c,w,x=''): return P(d,'none',c,w,x)
def C(x,y,r,f,x_=''): return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{f}" {x_}/>'
def E(x,y,a,b,f,x_=''): return f'<ellipse cx="{x}" cy="{y}" rx="{a}" ry="{b}" fill="{f}" {x_}/>'
def R(x,y,w,h,r,f,x_=''): return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{f}" {x_}/>'
def G(b,x=0,y=0,s=1,r=0,o=1,sx=None): return f'<g transform="translate({x} {y}) rotate({r}) scale({sx if sx is not None else s} {s})" opacity="{o}">{b}</g>'
def grad(c1,c2,x=0,y=0,w=720,h=720,r=0,mid=None):
    i=nid(); m=f'<stop offset=".55" stop-color="{mid}"/>' if mid else ''
    return f'<defs><linearGradient id="{i}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{c1}"/>{m}<stop offset="1" stop-color="{c2}"/></linearGradient></defs><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="url(#{i})"/>'
def glow(x,y,r,c,o=.6):
    i=nid(); return f'<defs><radialGradient id="{i}"><stop offset="0" stop-color="{c}" stop-opacity="{o}"/><stop offset="1" stop-color="{c}" stop-opacity="0"/></radialGradient></defs><circle cx="{x}" cy="{y}" r="{r}" fill="url(#{i})"/>'
def clip(shape,body):
    i=nid(); return f'<defs><clipPath id="{i}">{shape}</clipPath></defs><g clip-path="url(#{i})">{body}</g>'
SKY={'dawn':('#FFD9B8','#FFF1DC','#FBD8DF'),'day':('#BFE3F2','#F4FAEC','#DDF1F3'),'dusk':('#C5AEE6','#FFD3A8','#F9B3B4'),'night':('#26305A','#6E74A8','#434C82'),'rain':('#A9BFCB','#DFE8E6','#C6D5DA'),'snow':('#CBDCEA','#F7F9FA','#E3ECF3')}
def sky(t): a,b,m=SKY[t]; return grad(a,b,mid=m)
def rnd(seed): return random.Random(seed)
def cloud(x,y,s=1,c='#FFFFFF',o=.9): return G(C(-60,8,34,c)+C(-18,-12,46,c)+C(36,-4,38,c)+C(72,14,24,c)+R(-94,4,190,38,19,c),x,y,s,0,o)
def sun(x,y,r=52,c='#FFE08A'): return glow(x,y,r*3.2,'#FFF0C0',.8)+C(x,y,r,c)
def moon(x,y,r=60,c='#FFF3CF'): return glow(x,y,r*3,'#FFF3CF',.45)+C(x,y,r,c)+C(x-r*.3,y-r*.2,r*.16,'#F3DFA8')+C(x+r*.28,y+r*.25,r*.22,'#F3DFA8')+C(x+r*.1,y-r*.45,r*.1,'#F3DFA8')
def crescent(x,y,r=54,c='#FFF3CF'): return glow(x,y,r*2.6,'#FFF3CF',.4)+P(f'M{x+r*.25} {y-r}A{r} {r} 0 1 0 {x+r*.9} {y+r*.5} {r*.82} {r*.82} 0 0 1 {x+r*.25} {y-r}z',c)
def stars(n,seed,h=420,c='#FFF6DC'):
    q=rnd(seed); return ''.join(C(q.randint(10,710),q.randint(10,h),q.choice([1.6,2.2,3,4]),c,f'opacity="{q.uniform(.45,1):.2f}"') for _ in range(n))
def rain(n=70,seed=1,c='#FFFFFF',o=.55,h=720):
    q=rnd(seed); o_=''
    for _ in range(n):
        x,y,l=q.randint(-20,740),q.randint(-20,h),q.randint(18,46); o_+=L(f'M{x} {y}l{-l*.22:.0f} {l}',c,3,f'opacity="{o}"')
    return o_
def snowfall(n=70,seed=1,c='#FFFFFF'):
    q=rnd(seed); return ''.join(C(q.randint(0,720),q.randint(0,720),q.choice([3,4,6,8]),c,f'opacity="{q.uniform(.5,1):.2f}"') for _ in range(n))
def hills(y,cs):
    o=''
    for i,c in enumerate(cs):
        yy=y+i*52; k=(-1)**i; o+=P(f'M0 {yy+30*k}Q160 {yy-70*k} 360 {yy+6*k}T720 {yy-20*k}V720H0z',c)
    return o
def grass(y,c='#9CCB7E',c2='#86B96C',seed=2,n=60):
    q=rnd(seed); return P(f'M0 {y}Q200 {y-22} 400 {y+4}T720 {y-8}V720H0z',c)+''.join(L(f'M{(x:=q.randint(0,720))} {(yy:=q.randint(y+12,716))}q{q.randint(-6,6)} -16 {q.randint(-9,9)} -26',c2,4) for _ in range(n))
def blooms(y,n=26,seed=3,cs=('#FFF6DC','#FFD9E2','#FFE28A')):
    q=rnd(seed); o=''
    for _ in range(n):
        x,yy,s=q.randint(10,710),q.randint(y,710),q.uniform(.5,1.1); c=q.choice(cs); o+=G(''.join(C(10*cos(a*pi*2/5),10*sin(a*pi*2/5),7,c) for a in range(5))+C(0,0,5,'#F2B94B'),x,yy,round(s,2))
    return o
def tree(x,y,s=1,c='#7DB77A',c2='#93C98C'): return G(R(-13,-60,26,130,10,'#B48660')+C(0,-120,78,c)+C(-56,-84,52,c)+C(56,-84,54,c)+C(-14,-140,46,c2)+C(34,-106,30,c2),x,y,s)
def pine(x,y,s=1,c='#5E9C86',c2='#76B09A'): return G(R(-10,-10,20,60,6,'#9A7252')+P('M0-220Q30-150 62-124H-62Q-30-150 0-220z',c2)+P('M0-170Q42-84 84-58H-84Q-42-84 0-170z',c)+P('M0-108Q50-20 104 10H-104Q-50-20 0-108z',c),x,y,s)
def reeds(x,y,s=1,c='#7FA56F'): return G(''.join(L(f'M{i*16} 0Q{i*16+d} {-h*.6} {i*16+d*1.6} {-h}',c,6)+E(i*16+d*1.6,-h-14,7,24,'#C79A63') for i,(h,d) in enumerate(((130,8),(170,-6),(110,14),(150,4)))),x,y,s)
def water(y,c1,c2,seed=5):
    q=rnd(seed); return grad(c1,c2,0,y,720,720-y)+''.join(L(f'M{q.randint(0,660)} {q.randint(y+14,712)}q30 -7 60 0','#FFFFFF',4,f'opacity="{q.uniform(.18,.5):.2f}"') for _ in range(26))
def wood(y=0,c='#E4BC8A',c2='#D6A973',h=None):
    h=h or 720-y; return R(0,y,720,h,0,c)+''.join(L(f'M0 {yy}Q180 {yy-8} 360 {yy}T720 {yy-3}',c2,3,'opacity=".55"') for yy in range(y+26,y+h,52))+''.join(R(0,yy,720,4,0,c2,'opacity=".7"') for yy in range(y+130,y+h,130))
def cloth(c='#F7ECD2',c2='#EADBB6',step=60): return R(0,0,720,720,0,c)+''.join(R(i,0,step/2,720,0,c2,'opacity=".28"') for i in range(0,720,step))+''.join(R(0,i,720,step/2,0,c2,'opacity=".28"') for i in range(0,720,step))
def shade(x,y,a,b,o=.16): return E(x,y,a,b,'#5B4636',f'opacity="{o}"')
def steam(x,y,s=1,o=.75): return G(L('M-34 0q-22 -30 0 -62t0 -62M4 -8q-22 -30 0 -62t0 -66M42 0q-22 -30 0 -62t0 -62','#FFFFFF',11,'opacity=".8"'),x,y,s,0,o)
def cup(x,y,s=1,c='#F9F5E7',band='#8FCFC2',tea='#C98F4E',flower=False):
    return shade(x,y+86*s,112*s,20*s)+G(P('M-88-50H88L74 52Q66 84 34 84H-34Q-66 84-74 52z',c)+P('M-80 6H80L74 52Q66 84 34 84H-34Q-66 84-74 52z',band,x='opacity=".55"')+E(0,-50,88,22,'#FFFDF4')+E(0,-48,76,17,tea)+E(-18,-52,30,5,'#FFFFFF','opacity=".35"')+(G(''.join(C(8*cos(a),4*sin(a),4.5,'#FFC94A') for a in (0,1.57,3.14,4.71)),12,-48)+G(''.join(C(8*cos(a),4*sin(a),4.5,'#FFD770') for a in (0,1.57,3.14,4.71)),-26,-44)+G(''.join(C(8*cos(a),4*sin(a),4.5,'#FFC94A') for a in (0,1.57,3.14,4.71)),44,-43) if flower else P('M-20 36q20-18 40 0-18 22-40 0z','#6FAE8E'))+R(-40,82,80,9,4,'#E9E1C8'),x,y,s)
def topcup(x,y,s=1,c='#FFFDF4',tea='#D19A55',rim='#CFE6DE'): return shade(x+8*s,y+14*s,104*s,100*s,.14)+C(x,y,98*s,rim)+C(x,y,90*s,c)+C(x,y,74*s,tea)+E(x-20*s,y-26*s,26*s,12*s,'#FFFFFF','opacity=".3"')
def teapot(x,y,s=1,c='#6FB7A8',c2='#5AA394'): return shade(x,y+104*s,150*s,24*s)+G(P('M-120-8Q-196-30-182 40-172 88-112 70','none',c2,20)+P('M112-20Q160-20 178-78L204-66Q194 34 112 50z',c)+P('M-124 10Q-124-78 0-78T124 10Q124 104 0 104T-124 10z',c)+P('M-104 60Q0 92 104 60 78 104 0 104T-104 60z',c2)+E(0,-74,62,17,c2)+E(0,-80,58,15,c)+C(0,-100,16,'#C98F4E')+E(-52,-22,18,34,'#FFFFFF','opacity=".18"'),x,y,s)
def canister(x,y,s=1,c='#C9866B',lab='#FFF6DC'): return G(R(-56,-90,112,190,18,c)+R(-62,-104,124,40,16,'#8E6240')+R(-36,-30,72,84,12,lab)+P('M-14 12q14-18 30-2-10 22-30 2z','#6FAE8E'),x,y,s)
def heron(x,y,s=1,sx=None,leg='#4A5A5F'): return G(L('M-16 86v92M14 84v96',leg,7)+L('M-16 178l-18 6M14 180l-18 6',leg,6)+P('M-96 58Q-88-14-14-14 34-14 40 18 44 84-20 96-70 100-96 58z','#FFFFFF')+P('M-92 60Q-128 86-140 96-100 104-70 92z','#F2F5F4')+P('M8 4Q56-34 40-86 28-128 58-142 84-148 90-126','none','#FFFFFF',24)+C(74,-138,20,'#FFFFFF')+P('M88-144L146-130 88-124z','#F0B552')+C(80,-142,4,'#3B4A4F')+L('M62-150q-22-10-38 2','#FFFFFF',6)+P('M-66 34Q-24 14 20 34-10 66-66 60z','#E6EDEC'),x,y,s,0,1,sx if sx is not None else s)
def bird(x,y,s=1,body='#B98A62',belly='#FBEEDB',head=None,beak='#E9A23B',flip=1,cheek='#F9C9B8'):
    head=head or body; return G(L('M-6 44v22M12 44v22','#8E6240',5)+P('M-50 6L-104 34-94 4-108-8z',body)+E(0,8,56,42,body)+P('M-34 22Q8 56 44 18 30 52-2 50-26 48-34 22z',belly)+C(38,-24,32,head)+P('M66-28L92-20 66-12z',beak)+C(46,-28,5,'#3B2E1E')+C(30,-12,7,cheek)+P('M-36 0Q0-16 22 12-16 34-36 0z','#000000',x='opacity=".12"'),x,y,s,0,1,s*flip)
def kingfisher(x,y,s=1): return G(L('M-4 58v18M14 56v20','#D9764A',6)+P('M-46 44L-78 92-58 88-26 60z','#2F8DB5')+P('M-52 6Q-46-34 0-34 44-30 44 14 40 62 0 62-46 58-52 6z','#3AA6C9')+P('M-8 6Q36-4 42 22 36 60 0 60-22 40-8 6z','#F2A65A')+C(18,-46,36,'#3AA6C9')+P('M46-56L128-40 46-30z','#4A4A55')+C(28,-52,5.5,'#2B2B33')+P('M4-34q16-8 26 4-14 12-26-4z','#FFFFFF')+C(40,-34,8,'#F2A65A')+L('M2-66l4 4M16-74l4 4M-8-52l4 4','#A9E0EF',4),x,y,s)
def pepperbird(x,y,s=1): return G(P('M-52-16Q-62-60-20-58 0-72 22-58 62-60 54-14 50 54 26 70 8 82-4 66-20 82-34 64-52 40-52-16z','#6CB35E')+L('M-20-50Q-30 0-18 56M18-50Q30 0 20 58','#559A4B',4)+P('M-6-62q-2-22 12-30l8 6q-10 10-6 24z','#8A6A3E')+P('M50-24L96-12 50 0z','#F2B94B')+C(22,-22,7,'#3B2E1E')+C(24,-24,2.4,'#fff')+L('M-18 72v16M10 72v16','#E9A23B',5),x,y,s)
def feather(x,y,s=1,r=0,c='#6FA9C9',c2='#4F88A9'): return G(P('M0 130Q-46 60-38-20-28-96 6-140 44-90 40-14 36 64 0 130z',c)+L('M4-130Q8 20 0 176','#F6EBD6',5)+L('M-34 6l34 22M-30 46l30 20M36-10L4 16M36 34L4 58',c2,3,'opacity=".6"'),x,y,s,r)
def leaf(x,y,s=1,r=0,c='#7DB77A',c2='#5E9A62'): return G(P('M0 120Q-80 50-60-40-40-110 0-140 40-110 60-40 80 50 0 120z',c)+L('M0-120V160',c2,6)+L('M0-70L-34-96M0-70L34-96M0-20L-50-52M0-20L50-52M0 32L-52-2M0 32L52-2M0 78L-36 50M0 78L36 50',c2,3.4),x,y,s,r)
def heartleaf(x,y,s=1,r=0,c='#6FAE8E',c2='#4F8F72'): return G(P('M0 80Q-96 30-78-34-62-84-10-60 0-54 0-40 0-54 10-60 62-84 78-34 96 30 0 80z',c)+L('M0-40V130M0 0L-44-30M0 0L44-30M0 34L-44 14M0 34L44 14',c2,4),x,y,s,r)
def osman(x,y,s=1,r=0): 
    q=rnd(int(x+y)); f=''.join(G(''.join(C(9*cos(a*pi/2),9*sin(a*pi/2),7,'#FFC94A') for a in range(4))+C(0,0,4,'#F29B38'),q.randint(-44,44),q.randint(-40,40)) for _ in range(9)); return G(L('M-130 60Q-20 30 90-40','#8E6240',7)+G(P('M0 60Q-26 20 0-50 26 20 0 60z','#6FA567'),-70,0,1,-40)+G(P('M0 60Q-26 20 0-50 26 20 0 60z','#7FB574'),50,-70,1,30)+G(P('M0 60Q-26 20 0-50 26 20 0 60z','#6FA567'),86,0,1,70)+f,x,y,s,r)
def mushroom(x,y,s=1,c='#E58A6B',spots=True,face=True,stem='#FFF2D9'): return G(P('M-30 0H30L38 74Q36 92 0 92T-38 74z',stem)+P('M-88 8Q-84-80 0-80T88 8Q88 24 0 24T-88 8z',c)+((C(-38,-26,14,'#FFF6E6')+C(8,-50,12,'#FFF6E6')+C(46,-16,11,'#FFF6E6')) if spots else '')+((C(-13,46,4.4,'#5B4636')+C(13,46,4.4,'#5B4636')+L('M-7 58q7 6 14 0','#5B4636',3)) if face else ''),x,y,s)
def pot(x,y,s=1,c='#C9764F'): return G(P('M-64 0H64L50 96Q48 104 40 104H-40Q-48 104-50 96z',c)+R(-74,-16,148,32,12,'#DA8C64')+E(0,-14,62,9,'#7A5A44'),x,y,s)
def minister(x,y,s=1,c='#8C8AF0',hat='#5B4636'): return pot(x,y+70*s,s)+G(G(mushroom(0,-32,.9,c,False)[0:],0,0)+R(-24,-116,48,28,6,hat)+R(-40,-94,80,10,5,hat)+L('M-16 24q8 6 14 0q8 6 16 0','#F6EBD6',5),x,y,s)
def king(x,y,s=1): return shade(x,y+232*s,150*s,24*s)+G(P('M-86 40Q-150 220-120 226H120Q150 220 86 40z','#B4475A')+P('M-50 30Q-40 220-30 226H30Q40 220 50 30z','#FFF2D9')+P('M-92 34Q0 74 92 34L84 62Q0 98-84 62z','#FFFDF4')+R(-44,-40,88,92,30,'#FFF2D9')+P('M-150-40Q-140-160 0-160T150-40Q150-14 0-14T-150-40z','#D98C6A')+C(-70,-84,20,'#F6D9BF')+C(16,-116,18,'#F6D9BF')+C(82,-66,18,'#F6D9BF')+P('M-52-150l14-52 26 26 12-40 12 40 26-26 14 52z','#FFCB45')+C(0,-164,7,'#F47C6C')+C(-16,10,5,'#5B4636')+C(16,10,5,'#5B4636')+L('M-9 26q9 8 18 0','#5B4636',4)+C(-30,22,8,'#F9C9B8')+C(30,22,8,'#F9C9B8'),x,y,s)
def notebook(x,y,s=1,r=0,body='',body2=''): return G(shade(6,14,252,186,.18)+R(-248,-176,496,352,20,'#A9795A')+R(-236,-168,234,336,10,'#FFF9E8')+R(2,-168,234,336,10,'#FFF6DF')+R(-3,-168,6,336,0,'#E3D5B4')+''.join(L(f'M-214 {yy}h190','#EADFC2',2) for yy in (100,122,144))+''.join(L(f'M26 {yy}h186','#EADFC2',2) for yy in (60,82,104,126))+G(body,-118,-30)+G(body2,118,-50),x,y,s,r)
def scribble(x,y,w,n=3,c='#A99476',seed=1): 
    q=rnd(seed); return ''.join(L(f'M{x} {y+i*22}'+''.join(f'q{6} {q.choice([-6,6])} 12 0' for _ in range(int(q.uniform(.6,1)*w/12))),c,3) for i in range(n))
def letter(x,y,s=1,r=0,seal='#C9566B'): return G(shade(4,10,170,112,.16)+R(-170,-110,340,220,14,'#FFF6DF')+P('M-164-104L0 22 164-104','none','#E8D8B4',6)+C(0,18,30,seal)+P('M-16 26q-2-24 16-24t16 24zM-6 26h12v12h-12z','#F2A3AE'),x,y,s,r)
def brush(x,y,s=1,r=0): return G(R(-9,-190,18,250,9,'#C9A063')+R(-11,40,22,26,6,'#8E6240')+P('M-12 64H12Q14 110 0 140-14 110-12 64z','#4A4038'),x,y,s,r)
def flute(x,y,s=1,r=0): return G(R(-250,-15,500,30,15,'#B7C77E')+''.join(R(k,-17,9,34,3,'#8FA25C') for k in (-170,-40,110,210))+''.join(C(k,-2,6.5,'#5C6B3C') for k in (-120,-6,26,58,86,140))+P('M250 0q60 20 50 90-20-20-26-50-6 26-24 40-6-50 0-80z','#4FB3A5'),x,y,s,r)
def fan(x,y,s=1,r=0): return G(P('M0 170L-232-10Q-150-168 0-172T232-10z','#4FA396')+P('M0 170L-204 10Q-132-128 0-132T204 10z','#F8F1DC')+L('M0 170L-190 2M0 170L-120-70M0 170L-42-120M0 170L42-120M0 170L120-70M0 170L190 2','#DCCFA8',3)+G(heron(0,0,.72),-14,10)+heartleaf(110,30,.34,20)+P('M0 170L-54 116Q0 76 54 116z','#3F8C80')+C(0,166,9,'#F2B94B')+L('M4 176q26 20 20 74','#4FB3A5',5)+C(24,256,9,'#8FDCCB')+L('M24 264v44M18 264v40M30 264v40','#4FB3A5',4),x,y,s,r)
def paperumb(x,y,s=1,r=0): # 俯視
    seg=''.join(P(f'M0 0L{220*cos(a*pi/8):.1f} {220*sin(a*pi/8):.1f}A220 220 0 0 1 {220*cos((a+1)*pi/8):.1f} {220*sin((a+1)*pi/8):.1f}z','#EAF3EC' if a%2 else '#DCEBE2') for a in range(16)); return G(shade(10,20,226,220,.16)+C(0,0,226,'#7FB9A8')+seg+''.join(L(f'M0 0L{218*cos(a*pi/8):.1f} {218*sin(a*pi/8):.1f}','#B9D4C6',2.4) for a in range(16))+heron(30,60,.86)+heartleaf(-110,60,.5,-30)+heartleaf(-60,-110,.36,40)+C(0,0,14,'#C98F4E'),x,y,s,r)
def umbside(x,y,s=1,r=0,c='#8CC5B4',c2='#79B4A3'): return G(R(-5,-20,10,230,5,'#B98A5A')+P('M-190 0Q-160-130 0-138 160-130 190 0 150-18 126-2 90-20 62-2 30-20 0-2-30-20-62-2-90-20-126-2-150-18-190 0z',c)+P('M-62-2Q-50-100 0-138 50-100 62-2 30-20 0-2-30-20-62-2z',c2)+R(-5,-156,10,24,5,'#8E6240')+P('M0 206q0 24 22 24t22-20','none','#8E6240',10),x,y,s,r)
def umbclosed(x,y,s=1,r=0,c='#8CC5B4'): return G(R(-4,-10,8,60,4,'#8E6240')+P('M0-250L34 0Q0 14-34 0z',c)+L('M0-240L-12 4M0-240L12 4','#79B4A3',3)+R(-26,-40,52,12,6,'#F2D3A2')+P('M0 46q0 26 20 26','none','#8E6240',9),x,y,s,r)
def lantern(x,y,s=1,c='#F9A66B'): return glow(x,y,150*s,'#FFE0A0',.6)+G(L('M0-110v40','#8E6240',5)+R(-26,-78,52,14,6,'#8E6240')+E(0,0,62,70,c)+L('M-34-56Q-54 0-34 56M34-56Q54 0 34 56M0-70V70','#E58A4E',3,'opacity=".6"')+R(-26,64,52,14,6,'#8E6240')+L('M0 78v40M-8 78v34M8 78v34','#E0594F',4),x,y,s)
def lamp(x,y,s=1): return glow(x,y-40*s,300*s,'#FFE6A8',.75)+G(P('M-64-110H64L104 10H-104z','#FFE4A0')+P('M-64-110H64L74-80H-74z','#FFF1CC')+R(-9,10,18,96,6,'#B9784B')+R(-62,100,124,20,10,'#B9784B'),x,y,s)
def cat(x,y,s=1,c='#4C4552'): return shade(x,y+112*s,110*s,18*s)+G(P('M70 90Q150 90 140 10','none',c,22)+P('M-70 110Q-84-10 0-30 84-10 70 110z',c)+C(0,-58,52,c)+P('M-48-78L-46-128-10-104zM48-78L46-128 10-104z',c),x,y,s)
def catface(x,y,s=1,c='#4C4552'): return cat(x,y,s,c)+G(C(-18,-58,8,'#FFD770')+C(18,-58,8,'#FFD770')+R(-20,-64,4,12,2,'#2B2630')+R(16,-64,4,12,2,'#2B2630')+P('M-4-42h8l-4 5z','#F2A3BE')+L('M0-37q-4 7-12 4M0-37q4 7 12 4','#CFC8DA',2.6),x,y,s)
def rabbit(x,y,s=1,c='#F6EBDC',ear='#F9C9CF'): return shade(x,y+84*s,100*s,16*s)+G(E(0,30,86,58,c)+C(84,40,20,'#FFFFFF')+C(-62,-18,42,c)+G(E(0,-46,14,46,c)+E(0,-44,7,32,ear),-70,-46,1,-12)+G(E(0,-46,14,46,c)+E(0,-44,7,32,ear),-46,-48,1,14)+C(-78,-22,5,'#4A3A2E')+E(-101,-10,5,4,'#F2A3AE')+C(-72,-4,8,'#FBD3DE')+E(-40,82,30,12,c)+E(38,84,36,13,c),x,y,s)
ROBE,ROBE2,HAIR='#9ED3C4','#84BFAF','#2F2B33'
def rainne(x,y,s=1,bun=True,umb=False): # 背影
    return G((umbside(0,-250,1.15) if umb else '')+P('M-96-20Q-150 210-166 330H166Q150 210 96-20 60-60 0-60T-96-20z',ROBE)+P('M-96-20Q-150 90-176 190-140 214-104 200L-70 40z',ROBE2)+P('M96-20Q150 90 176 190 140 214 104 200L70 40z',ROBE2)+R(-100,120,200,34,12,'#4F8F86')+P('M-34-64Q0-36 34-64L26-30Q0-14-26-30z','#F8F4E6')+E(0,-120,62,70,HAIR)+P('M-54-130Q-72 60-46 150-10 176 0 150 14 178 46 150 72 60 54-130z',HAIR)+(C(0,-190,34,HAIR)+L('M-58-206L58-178','#8FA25C',9)+C(-60,-207,7,'#B7C77E') if bun else '')+L('M-20-90Q-30 30-18 130M18-90Q30 30 18 130','#4A4452',4,'opacity=".7"'),x,y,s)
def hands(x,y,s=1): return G(P('M-300 260Q-220 90-96 44L-58 96Q-110 160-120 260z',ROBE)+P('M300 260Q220 90 96 44L58 96Q110 160 120 260z',ROBE)+P('M-104 36L-56 104-40 92-86 22z','#F8F4E6')+P('M104 36L56 104 40 92 86 22z','#F8F4E6')+P('M-84 40Q-92-10-66-30-46-40-40-20L-34 60Q-46 90-70 76z','#F8DCC6')+P('M84 40Q92-10 66-30 46-40 40-20L34 60Q46 90 70 76z','#F8DCC6'),x,y,s)
def book(x,y,s=1,r=0,c='#C9866B'): return G(R(-110,-24,220,48,10,c)+R(-100,-14,206,28,4,'#FFF6DF')+R(-110,-24,18,48,6,'#8E5A44'),x,y,s,r)
def window(x,y,w,h,inner,fr='#B9855A',cross=True):
    return R(x-16,y-16,w+32,h+32,18,fr)+clip(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="8"/>',inner)+((R(x+w/2-6,y,12,h,0,fr)+R(x,y+h*.45,w,12,0,fr)) if cross else '')+R(x-34,y+h+14,w+68,26,10,'#A87449')
def bowl(x,y,s=1,c='#7FA9B9',c2='#6896A7'): return shade(x+4,y+150*s,170*s,26*s)+G(P('M-190-30H190Q176 130 70 146H-70Q-176 130-190-30z',c)+P('M-178 30Q0 66 178 30 150 134 70 146H-70Q-150 134-178 30z',c2)+E(0,-30,190,50,'#FFFDF4')+R(-62,142,124,16,6,c2),x,y,s)
def plate(x,y,a=280,b=190,c='#F4F7F2',rim='#BFD9D2'): return shade(x+8,y+20,a,b,.16)+E(x,y,a,b,rim)+E(x,y,a-12,b-10,c)+E(x,y,a-50,b-38,'#FFFFFF','opacity=".7"')
def house(x,y,s=1,wall='#FBEED2',roof='#D9785F'): return G(R(-120,-90,240,170,14,wall)+P('M-150-84L0-200 150-84Q150-70 136-70H-136Q-150-70-150-84z',roof)+R(-28,-10,56,90,10,'#B9784B')+C(14,36,5,'#F2C35A')+R(-96,-44,48,48,10,'#FFE9A8')+R(48,-44,48,48,10,'#FFE9A8')+L('M-72-44v48M-96-20h48M72-44v48M48-20h48','#C98F4E',4)+R(70,-180,30,60,6,'#C98F6B'),x,y,s)
