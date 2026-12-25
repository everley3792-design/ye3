from world import el,ci,rc,pa,g
from folk import shade
E_='#3B3036'
def eye(x,y,r=4): return ci(x,y,r+1.6,'#fff')+ci(x,y,r,E_)+ci(x-1.2,y-1.4,r*.35,'#fff')
def fish(c,b='#FFF6E6',L=74,H=34,tail='fork',pat='',c2=None,fin=None,snout=0):
    x0=60-L/2-6; x1=60+L/2-6; y=42; d=c2 or shade(c,-.2); f=fin or d
    t={'fork':f'M{x1-6} {y}L{x1+16} {y-16}Q{x1+9} {y} {x1+16} {y+16}z','round':f'M{x1-8} {y}Q{x1+4} {y-15} {x1+15} {y-10}Q{x1+19} {y} {x1+15} {y+10}Q{x1+4} {y+15} {x1-8} {y}z','moon':f'M{x1-6} {y}Q{x1+8} {y-8} {x1+15} {y-24}Q{x1+6} {y} {x1+15} {y+24}Q{x1+8} {y+8} {x1-6} {y}z'}[tail]
    s=pa(t,f)+pa(f'M{60-L*.2:.0f} {y-H*.42:.0f}Q60 {y-H*.95:.0f} {60+L*.26:.0f} {y-H*.3:.0f}z',f)+pa(f'M58 {y+H*.4:.0f}Q66 {y+H*.86:.0f} {60+L*.2:.0f} {y+H*.28:.0f}z',f)
    body=f'M{x0-snout} {y+1}Q{x0+L*.22:.0f} {y-H*.62:.0f} {60:.0f} {y-H/2:.0f}Q{x1-8:.0f} {y-H*.36:.0f} {x1:.0f} {y}Q{x1-8:.0f} {y+H*.36:.0f} 58 {y+H/2:.0f}Q{x0+L*.2:.0f} {y+H*.58:.0f} {x0-snout} {y+1}z'
    s+=pa(body,c)+pa(f'M{x0+4} {y+5}Q{60} {y+H*.2:.0f} {x1-8:.0f} {y+4}Q{x1-16:.0f} {y+H*.36:.0f} 58 {y+H/2:.0f}Q{x0+L*.2:.0f} {y+H*.56:.0f} {x0+4} {y+5}z',b)
    if pat=='stripe': s+=''.join(pa(f'M{x} {y-H*.4:.0f}Q{x+5} {y} {x} {y+H*.34:.0f}',s=d,w=5,o=.75) for x in(48,60,72))
    if pat=='line': s+=pa(f'M{x0+18:.0f} {y-2}Q60 {y-6} {x1-4:.0f} {y}',s=d,w=4)
    if pat=='spots': s+=''.join(ci(x,yy,2.6,d) for x,yy in((46,33),(56,30),(66,33),(75,37),(52,38),(63,39)))
    if pat=='clown': s+=''.join(pa(f'M{x} {y-H*.46:.0f}Q{x+7} {y} {x} {y+H*.44:.0f}',s=E_,w=12)+pa(f'M{x} {y-H*.46:.0f}Q{x+7} {y} {x} {y+H*.44:.0f}',s='#fff',w=8) for x in(43,66))
    if pat=='scale': s+=''.join(pa(f'M{x} {yy}q4 5 0 9',s=d,w=2,o=.7) for x,yy in((48,30),(56,28),(64,30),(72,33),(52,38),(60,37),(68,39)))
    ex=x0+L*.17
    return s+pa(f'M{ex+10:.0f} {y-H*.28:.0f}q6 {H*.26:.0f} 0 {H*.52:.0f}',s=d,w=2.6)+eye(ex,y-5)+pa(f'M{x0+2-snout:.0f} {y+5}q5 3 9 0',s=E_,w=2)+el(ex+4,y+6,3.6,2.2,'#FF9FA8',.8)+pa(f'M{60-L*.08:.0f} {y+3}q10-3 13 6q-9 4-13-6z',f)
def fly(c,c2,body='#4A3B4A',tail=False,pat='#fff',lo=None):
    lo=lo or c
    w=pa('M50 46Q34 8 10 16Q0 30 16 46Q30 56 50 52z',c)+pa('M50 52Q26 52 18 66Q18 84 32 84Q46 78 50 58z',lo)
    if tail: w+=pa('M28 78Q22 92 26 97Q32 98 36 80z',lo)
    w+=pa('M44 44Q34 22 18 22Q14 30 22 40Q32 48 44 44z',c2,None,0,.75)+pa('M44 58Q32 58 26 68Q28 76 34 76Q42 70 44 58z',c2,None,0,.75)
    for x,y in((12,26),(14,36),(24,78),(34,80)): w+=ci(x,y,2.6,pat)
    return w+g(w,'translate(100 0) scale(-1 1)')+pa('M48 36Q44 22 38 20M52 36Q56 22 62 20',s=body,w=2.2)+ci(38,20,2.4,body)+ci(62,20,2.4,body)+el(50,56,4.6,20,body)+ci(50,37,6,body)+ci(48,36,1.3,'#fff')+ci(52.6,36,1.3,'#fff')
def beetle(c,horn='',spots='',c2=None):
    d=c2 or shade(c,-.25)
    s=''.join(pa(f'M{50-14*k} {y}q{-16*k} {dy} {-22*k} {dy*2.2:g}',s=d,w=4) for k in(1,-1) for y,dy in((48,-5),(58,3),(68,7)))
    s+=horn+el(50,36,16,12,d)+el(50,62,23,26,c)+pa('M50 38V88',s=d,w=2.6)+el(41,52,5,10,'#fff',.28,' transform="rotate(16 41 52)"')+ci(43,32,2.4,'#fff')+ci(57,32,2.4,'#fff')
    if spots: s+=''.join(ci(x,y,3.8,spots) for x,y in((40,50),(60,50),(36,64),(64,64),(42,76),(58,76),(50,46)))
    return s
def dragon(c,c2,closed=False):
    if closed: w=el(62,40,7,30,'#CFF2F6',.9,' transform="rotate(48 62 40)"')+el(66,46,6,28,'#DDF8FA',.9,' transform="rotate(58 66 46)"')
    else: w=''.join(el(50+k*22,y,23,6.500,'#CFF2F6',.92,f' transform="rotate({k*a} {50+k*22} {y})"') for k in(1,-1) for y,a in((34,-10),(46,12)))
    return pa('M50 40V90',s=c,w=6)+''.join(pa(f'M47 {y}h6',s=c2,w=2.4) for y in(56,66,76))+w+el(50,38,7,10,c)+ci(43,24,7,c2)+ci(57,24,7,c2)+ci(41,22,2,'#fff')+ci(55,22,2,'#fff')
F={}
F['f_minnow']=fish('#8FB8C9','#FFF1DE',62,22,'fork','line','#F28C6E'); F['f_kuhua']=fish('#8C9A5B','#F3E9C8',72,28,'fork','scale'); F['f_salmon']=fish('#7E9AA8','#FFE0D0',78,32,'fork','spots','#5A6E80',fin='#E98F7E')
F['f_betta']=fish('#D9785B','#F7C9A2',60,28,'round','stripe','#4C93B5',fin='#E2674F'); F['f_tilapia']=fish('#9AA3AD','#EDEFF2',70,42,'round','stripe','#77818C'); F['f_koi']=fish('#FF9A5B','#FFF6EC',80,38,'fork','scale','#E8743A')
F['f_loach']=pa('M14 44Q34 26 60 42T108 40Q100 54 60 54T14 44z','#B08A5E')+pa('M18 46Q36 36 60 48T100 44',s='#E9D4AE',w=4)+eye(24,42,3)+pa('M14 46q-6 2-8 8M16 48q-4 4-3 9',s='#8A6A44',w=2)
F['f_eel']=pa('M10 40Q30 22 54 40T100 36Q114 34 112 46Q100 58 58 56T10 40z','#6E6A4E')+pa('M16 42Q34 34 56 48T104 46',s='#D9CFA0',w=5)+eye(22,38,3.4)+''.join(ci(x,y,2.4,'#514E38') for x,y in((40,36),(56,43),(72,46),(88,42)))
F['f_catfish']=fish('#6F7684','#E6E2DA',80,32,'round','','#565C69')+pa('M16 44q-10-2-14-12M18 48q-10 4-12 12M22 50q-4 8-2 14',s='#565C69',w=2.4)
F['f_ayu']=fish('#A9B871','#FFFBE8',72,24,'fork','line','#E0B840')
F['f_milk']=fish('#A9C3D3','#FFFFFF',80,32,'moon','','#7D9BB0'); F['f_flying']=pa('M54 38Q60 2 96 8Q88 28 66 40z','#BFE6F6')+fish('#4F8FD0','#EFF8FF',78,22,'fork','','#3A6FB0')+pa('M52 44Q58 74 90 72Q82 52 62 44z','#D9F2FB')
F['f_mahi']=pa('M22 34Q40 6 92 32z','#3F9BC8')+fish('#66C57A','#FFE27A',88,30,'moon','spots','#3F9BC8'); F['f_tuna']=fish('#3E5C8C','#E9EEF5',90,42,'moon','','#2E4670',fin='#F2C44D')
F['f_marlin']=pa('M34 32Q50-2 66 28z','#4C6FC0')+fish('#3F5FA8','#E4EBF7',84,26,'moon','stripe','#5F86D8',snout=20); F['f_ribbon']=pa('M12 40Q30 24 56 36T116 44Q90 50 56 48T12 40z','#D7DEE8')+pa('M28 32Q60 26 100 40',s='#fff',w=3)+eye(24,38,3.6)+pa('M14 42l10 3',s=E_,w=2)
F['f_mullet']=fish('#8894A6','#F4F6F8',82,30,'fork','line','#6A7588'); F['f_clown']=fish('#FF8F3F','#FFA65F',64,36,'round','clown','#E8742A')
F['f_seahorse']=pa('M62 16Q82 18 78 40Q74 54 64 60Q58 66 64 72Q70 74 70 68',s='#F2C14E',w=13)+pa('M60 18Q48 20 36 26',s='#F2C14E',w=8)+ci(62,18,11,'#F2C14E')+pa('M58 8l4-6 4 6 6-3-2 8z','#E8A02E')+pa('M82 34q12 4 8 16q-8 0-12-6z','#FFE4A0')+eye(58,18,3)+pa('M68 32h12M66 42h12M62 52h10',s='#D99A2B',w=2.6)
F['f_puffer']=''.join(pa(f'M{60+30*__import__("math").cos(a):.0f} {42+28*__import__("math").sin(a):.0f}L{60+40*__import__("math").cos(a):.0f} {42+37*__import__("math").sin(a):.0f}',s='#C99A3A',w=4) for a in[i*.524 for i in range(12)])+pa('M86 42l18-10v20z','#E8B84A')+ci(60,42,30,'#F6CF6A')+pa('M32 50Q60 62 88 50Q80 72 60 72T32 50z','#FFF8E6')+''.join(ci(x,y,3,'#C99A3A') for x,y in((58,22),(70,26),(78,36),(66,34)))+eye(42,36,4.6)+eye(62,38,0)+pa('M34 48q5 5 10 0',s=E_,w=2.4)+el(48,48,4,2.4,'#FF9FA8',.8)
F['f_sunfish']=pa('M62 20Q66 0 78-4Q82 8 76 24zM62 62Q66 80 78 84Q82 74 76 58z','#8FA3B5')+pa('M20 42Q24 14 62 14Q92 16 94 42Q92 68 62 70Q24 70 20 42z','#B4C5D3')+pa('M88 22q12 20 0 40q-6-20 0-40z','#8FA3B5')+pa('M24 50Q40 66 66 64Q46 72 34 62z','#EFF4F8')+eye(38,36,4.4)+pa('M22 44q5 3 8 0',s=E_,w=2.4)+el(42,46,4,2.4,'#FF9FA8',.8)+''.join(ci(x,y,3,'#DCE7EF') for x,y in((58,28),(70,34),(62,42),(76,48)))
F['f_whale']=fish('#4F7F9F','#F1F7FA',98,44,'moon','spots','#3C6582')+''.join(ci(x,y,2,'#CFE6F2') for x,y in((40,30),(50,26),(60,27),(70,30),(80,34),(48,34),(58,35),(68,37)))
F['f_parrot']=fish('#3FB8B0','#F9B4C6',76,40,'round','scale','#F28FB0')+pa('M16 42q6-5 10 0q-2 7-7 7z','#FFE9A8'); F['f_ray']=pa('M60 14Q92 16 106 42Q84 60 60 60T14 42Q28 16 60 14z','#8C7E92')+pa('M60 58Q62 74 84 80',s='#6E6275',w=4)+pa('M30 44Q60 56 90 44',s='#B5A8BA',w=3)+eye(50,28,3)+eye(70,28,3)+pa('M56 38q4 3 8 0',s=E_,w=2)
B={}
B['b_lime']=fly('#4A3F3F','#F7E7A8',lo='#4A3F3F',pat='#F28C5E'); B['b_memnon']=fly('#3E4A6E','#7E95D8',tail=False,pat='#EF6F61'); B['b_crow']=fly('#5B4A8E','#8E7BE0',pat='#fff'); B['b_birdwing']=fly('#3A3438','#5A5258',lo='#FFC83D',pat='#FFE27A'); B['b_swallow']=fly('#4A3A3E','#8E6A66',tail=True,lo='#6B3A44',pat='#FF7F87'); B['b_white']=fly('#FFFFFF','#F3F1DE',pat='#6B6468'); B['b_atlas']=fly('#C9713F','#F2B36A',pat='#FFF1C9',lo='#B8602F',body='#8E4A2A'); B['b_moth']=fly('#C9BFA8','#E5DECB',pat='#8E836B',body='#9A8E74')
B['b_bee']=el(34,34,14,20,'#DDF3FA',.95,' transform="rotate(-38 34 34)"')+el(66,34,14,20,'#DDF3FA',.95,' transform="rotate(38 66 34)"')+el(50,60,20,25,'#FFD04A')+pa('M33 52h34M31 64h38M36 76h28',s='#5A4338',w=7)+ci(50,34,14,'#FFE08A')+ci(45,33,2.6,E_)+ci(55,33,2.6,E_)+pa('M44 22q-4-8-9-8M56 22q4-8 9-8',s='#5A4338',w=2.6)
B['b_lady']=beetle('#EF5B4F','',E_,'#3B3036'); B['b_dragon']=dragon('#E8574A','#C23F3A'); B['b_damsel']=dragon('#3FB8C8','#2B8FA8',True)
B['b_rhino']=beetle('#7A4A34',pa('M50 30V10M50 12L38 2M50 12L62 2',s='#5A3426',w=6),'','#5A3426'); B['b_stag']=beetle('#4E3A36',pa('M44 28Q26 18 36 4M56 28Q74 18 64 4M36 14l8 0M64 14l-8 0',s='#3A2A28',w=5.500),'','#3A2A28'); B['b_longarm']=pa('M38 40Q8 34 12 6M62 40Q92 34 88 6',s='#5E4A2A',w=6)+beetle('#7E9A4A','','','#5E6E34')
B['b_firefly']=ci(50,74,24,'#F5F78A',.45)+beetle('#4A4048','','','#E8705F')+el(50,80,14,9,'#F9FF8F'); B['b_cicada']=el(34,62,13,32,'#D7EFE8',.95,' transform="rotate(14 34 62)"')+el(66,62,13,32,'#D7EFE8',.95,' transform="rotate(-14 66 62)"')+el(50,58,13,26,'#6E8A5A')+el(50,32,19,11,'#87A56C')+ci(33,30,5,'#C2574A')+ci(67,30,5,'#C2574A')+pa('M41 56h18M42 66h16M44 76h12',s='#526B42',w=3)
B['b_mantis']=pa('M50 40Q54 70 72 92',s='#6DB653',w=12)+pa('M46 46Q24 44 22 24Q34 26 34 40M54 46Q76 44 78 24Q66 26 66 40',s='#7CCB5E',w=6)+pa('M54 62L38 90M58 70L84 78',s='#5A9E45',w=4)+pa('M34 20h32L50 40z','#8FD66B')+ci(35,21,6,'#C9F0A8')+ci(65,21,6,'#C9F0A8')+ci(35,21,2.4,E_)+ci(65,21,2.4,E_)
B['b_stick']=pa('M22 14L78 88',s='#A9875A',w=7)+pa('M34 30L12 42M34 30L52 12M48 48L26 66M48 48L72 34M62 66L44 90M62 66L88 58M22 14L14 2M22 14L28 0',s='#8E6F46',w=3.4)+ci(24,16,1.8,E_)
B['b_cricket']=pa('M66 60L88 30L92 78M36 62L14 34L10 78',s='#6B4632',w=5)+el(50,60,20,28,'#8A5A3C')+el(50,32,15,12,'#6B4632')+pa('M44 22Q34 4 16 6M56 22Q66 4 84 6',s='#6B4632',w=2.4)+pa('M38 54h24M37 64h26M40 74h20',s='#B98457',w=3)+ci(44,30,2.4,'#fff')+ci(56,30,2.4,'#fff')
B['b_longhorn']=pa('M44 24Q24 10 4 30M56 24Q76 10 96 30',s='#3B3A44',w=4)+beetle('#3F414E','','#fff','#2E2F3A'); B['b_snail']=pa('M10 82Q6 60 20 54Q24 74 60 74H92Q92 84 80 86H20Q12 88 10 82z','#F0CFA0')+pa('M16 56L10 36M24 54L26 34',s='#F0CFA0',w=4)+ci(10,34,4,E_)+ci(26,32,4,E_)+ci(60,52,26,'#C98F5B')+pa('M60 52a7 7 0 1 1-8 8a14 14 0 1 1 22-6a20 20 0 0 1-32 14',s='#8E5F3A',w=4.500)+pa('M16 72q4 3 7 0',s=E_,w=2)
S={}
S['s_cherry']=pa('M50 22Q84 26 88 58Q70 78 50 78T12 58Q16 26 50 22z','#FFC4D2')+pa('M50 30V74M34 34L26 68M66 34L74 68',s='#FF9FB6',w=3)+el(38,36,9,4,'#fff',.7,' transform="rotate(-24 38 36)"')
S['s_urchin']=ci(50,52,32,'#B9A6D8')+''.join(g(''.join(ci(50,24+i*7,2.6,'#F1EAFB') for i in range(4)),f'rotate({a} 50 52)') for a in range(0,360,45))+ci(50,52,6,'#8E7BB8')
S['s_star']=pa('M50 12L61 38L89 40L68 58L75 86L50 71L25 86L32 58L11 40L39 38z','#FFAE6B',s='#FFAE6B',w=10)+''.join(ci(x,y,3,'#FFE0BF') for x,y in((50,26),(74,46),(66,74),(34,74),(26,46),(50,52),(50,40),(60,58),(40,58)))
S['s_conch']=pa('M26 30Q48 10 66 24Q90 40 82 64Q72 88 48 84Q20 78 22 56z','#F2C49A')+pa('M52 40Q76 44 72 64Q64 80 48 76Q52 58 52 40z','#FF9F8F')+pa('M28 34q18 10 34-8M24 48q20 10 28-8',s='#D99E6C',w=4)
S['s_cowrie']=el(50,52,28,36,'#E7C79A')+el(50,52,10,30,'#FFF6E6')+''.join(pa(f'M42 {y}h5M53 {y}h5',s='#A87B4F',w=2.6) for y in range(30,78,8))+''.join(ci(x,y,3.4,'#B9824F') for x,y in((30,40),(28,56),(34,72),(70,40),(72,56),(66,72)))
S['s_scallop']=pa('M50 82Q14 66 10 40Q18 16 34 22Q42 8 50 18Q58 8 66 22Q82 16 90 40Q86 66 50 82z','#F28C7E')+pa('M50 78V26M50 78L30 30M50 78L70 30M50 78L18 44M50 78L82 44',s='#FFC2B4',w=4)+rc(38,76,24,10,'#D96F60',4)
S['s_glass']=pa('M28 34Q46 20 70 28Q84 40 78 62Q62 80 38 74Q20 60 28 34z','#8FE0CF',None,0,.9)+pa('M36 38Q50 28 66 34',s='#E9FFF9',w=6)+el(62,60,8,4,'#C9F5EA',1,' transform="rotate(-30 62 60)"')
S['s_coral']=pa('M50 88V52M50 66L30 46V26M50 60L70 40V20M30 46L16 38M70 40L84 36M50 52V22',s='#FF8F8F',w=9)+pa('M48 84V56',s='#FFC2BC',w=3)
S['s_nautilus']=pa('M20 60Q10 22 50 16Q88 18 88 54Q86 86 54 86Q36 84 36 66Q28 74 20 60z','#FFF1DC')+pa('M52 52a8 8 0 1 0-8-8a16 16 0 0 0 30 10a26 26 0 0 0-50-12',s='#D9835B',w=6)+pa('M66 22q-2 12-10 16M84 44q-10 2-14 8M80 72q-8-8-14-10',s='#E9A27C',w=4)
S['s_bottle']=g(rc(34,30,32,54,'#A8E0D6',12,.9)+rc(42,12,16,22,'#A8E0D6',4,.9)+rc(41,6,18,10,'#C98F5B',3)+rc(41,42,18,32,'#FFF6E0',4)+pa('M45 50h10M45 57h10M45 64h6',s='#C9A878',w=2.6)+pa('M39 40v32',s='#E9FFF9',w=4),'rotate(18 50 50)')
if __name__=='__main__':
    from playwright.sync_api import sync_playwright
    h='<body style="margin:0;background:#FDF6E3;display:flex;flex-wrap:wrap;width:1320px">'+''.join(f'<svg width="165" height="120" viewBox="-6 -8 132 96">{s}</svg>' for s in F.values())+''.join(f'<svg width="120" height="120" viewBox="-2 -2 104 104">{s}</svg>' for s in list(B.values())+list(S.values()))
    with sync_playwright() as p:
        b=p.chromium.launch(); pg=b.new_page(viewport={'width':1320,'height':800}); pg.set_content(h); pg.screenshot(path='crit.png',full_page=True)
