"""五本手札的插畫（原創，360×360，透明底）。用法：python3 dex_art.py 輸出資料夾 [id…]"""
import sys, os, asyncio
from math import sin, cos, pi
from tea_parts import P, L, C, E, R, G, grad, glow, clip, rnd, nid

W = 360
INK = '#3B2E1E'

def body_clip(b): return clip('<ellipse cx="0" cy="22" rx="76" ry="58" transform="rotate(-14 0 22)"/><circle cx="46" cy="-42" r="45"/><path d="M-46-6Q-6-56 14-74L90-24Q88 34 52 62z"/>', b)
def head_clip(b): return clip('<circle cx="46" cy="-42" r="45"/>', b)
def branch(leaf='#7DB77A', y=98):
    lf = lambda x, yy, r, s=1: G(P('M0 0Q-13-16 0-38 13-16 0 0z', leaf) + L('M0-4V-30', '#5E9A62', 2), x, yy, s, r)
    return L(f'M-146 {y+6}Q-20 {y-12} 146 {y+2}', '#9A6B47', 13) + L(f'M-146 {y+3}Q-20 {y-15} 146 {y-1}', '#B58560', 4) + lf(-118, y, -30) + lf(-104, y + 6, 160, .8) + lf(122, y - 4, 34) 
TAILS = {
    'short': 'M-52 26L-112 52-118 72-100 84-44 62z', 'med': 'M-50 20L-128 62-136 84-116 94-42 62z',
    'long': 'M-50 22L-146 104-150 128-128 134-36 64z', 'fork': 'M-50 20L-124 58-160 118-114 98-98 138-84 84-40 62z', 'up': 'M-54 26L-118-22-134-14-128 10-54 62z',
}
def perch(body, belly, wing=None, tail='med', tc=None, head=None, beak='#E9A23B', bt='short', eye=INK, ring=None, legs='#8E6240', cheek='#F6B7A8', feat='', bellyshape=None, over='', under='', br=True, wl=None, high='#FFFFFF', scale=1.0, tailx=''):
    wing = wing or body; tc = tc or wing
    b = {'short': P('M86-54L116-42 86-30Q80-42 86-54z', beak) + L('M88-42L108-42', '#00000033', 2),
         'thick': P('M82-60Q122-58 122-36 104-34 84-26 78-42 82-60z', beak) + L('M86-42Q104-46 118-38', '#00000033', 2),
         'thin': P('M86-50L124-38 87-34z', beak), 'hook': P('M84-58Q116-58 114-26 104-38 84-32z', beak),
         'long': P('M84-56L160-34 84-30z', beak) + L('M88-43L146-37', '#00000033', 2), 'cone': P('M82-60L118-42 82-24Q74-42 82-60z', beak) + L('M86-42L110-42', '#00000033', 2)}[bt]
    s = under + P(TAILS[tail], tc) + tailx
    s += E(0, 22, 76, 58, body, 'transform="rotate(-14 0 22)"') + P('M-46-6Q-6-56 14-74L90-24Q88 34 52 62z', body) + C(46, -42, 45, head or body)
    s += body_clip((bellyshape or E(36, 62, 74, 50, belly)))
    s += head_clip(feat)
    s += P('M-62 14Q-34-36 26-10 40 32-14 56-66 66-104 50-76 40-62 14z', wing) + L('M-52 26Q-26 12 8 14M-64 40Q-30 32 2 32M-60 52Q-32 50-12 46', wl or '#00000022', 4)
    s += L('M-4 78v20M24 76v20', legs, 6) + b
    s += (C(58, -48, 13, ring) if ring else '') + C(58, -48, 7.5, eye) + C(60.6, -50.8, 2.6, high)
    s += (C(38, -26, 8, cheek, 'opacity=".55"') if cheek else '') + over
    return G((branch() if br else '') + s, 184, 186, scale)

def owl():
    b = '#8D7257'
    s = P('M-60-96L-70-150-26-116zM60-96L70-150 26-116z', b) + P('M-74-40Q-78-126 0-126T74-40Q88 104 0 108T-74-40z', b)
    s += P('M-46 0Q-48-34 0-34T46 0Q54 92 0 98T-46 0z', '#EAD9BD') + ''.join(L(f'M{x} {y}q7 8 14 0', '#B79C79', 4) for y in (12, 36, 60) for x in ((-32, -7, 18) if y != 36 else (-20, 6)))
    s += P('M-74-34Q-98 40-58 86-44 30-60-34zM74-34Q98 40 58 86 44 30 60-34z', '#77604A') + E(-30, -72, 33, 34, '#F6EBD6') + E(30, -72, 33, 34, '#F6EBD6')
    s += C(-28, -70, 17, '#8E4F2A') + C(28, -70, 17, '#8E4F2A') + C(-28, -70, 10, '#2B221B') + C(28, -70, 10, '#2B221B') + C(-24, -74, 3.6, '#fff') + C(32, -74, 3.6, '#fff')
    s += P('M-8-62h16L0-40z', '#E3B25A') + P('M-40-100Q-10-104 0-84 10-104 40-100 20-118 0-104-20-118-40-100z', '#6E5842') + L('M-20 104v14M-8 106v14M8 106v14M20 104v14', '#E3B25A', 6)
    return G(branch(y=120) + s, 180, 172, .95)
def raptor(back, chest, bars, crest, eyec='#F2C230', white=False, spots=False):
    s = P('M-30 60L-26 150 26 150 30 60z', back) + L('M-24 124h48M-25 140h50', '#00000033', 6)
    s += P('M-66-30Q-70-86 0-86T66-30Q84 70 0 108-84 70-66-30z', back) + P('M-44-24Q-44-50 0-50T44-24Q56 64 0 92-56 64-44-24z', chest)
    s += ''.join(L(f'M{-34+abs(y-20)*.12:.0f} {y}q{17-abs(y-20)*.06:.0f} 9 {34-abs(y-20)*.12:.0f} 0t{34-abs(y-20)*.12:.0f} 0', bars, 5) for y in range(-10, 78, 17)) if not spots else ''.join(C(x, y, 4.4, bars) for y in range(-14, 80, 16) for x in ((-26, -9, 9, 26) if (y // 16) % 2 else (-18, 0, 18)))
    s += (E(-34, 88, 24, 15, '#FFFFFF') + E(34, 88, 24, 15, '#FFFFFF') if white else '') + L('M-14 100v18M14 100v18', '#F2C230', 9)
    s += E(0, -86, 46, 42, back) + crest + P('M-34-104Q-14-104-8-90L-30-88z M34-104Q14-104 8-90L30-88z', '#00000030')
    s += C(-19, -88, 10, eyec) + C(19, -88, 10, eyec) + C(-18, -88, 5.4, '#231B14') + C(20, -88, 5.4, '#231B14') + P('M-9-80Q0-88 9-80 8-60 0-54-8-60-9-80z', '#4A4550') + P('M-10-82Q0-88 10-82L7-74Q0-78-7-74z', '#F2C230')
    return G(branch(y=120) + s, 180, 178, .92)
def heron(body, neck, leg, beak, plume='', toes=None, pose='tall', wing=None, water=True):
    w = E(6, 142, 118, 15, '#A9DCE4', 'opacity=".75"') + L('M-70 142h44M30 146h52M-14 150h26', '#FFFFFF', 3, 'opacity=".9"') if water else L('M-130 144H130', '#8CBF7A', 9) + ''.join(L(f'M{x} 140q-3-14-{abs(x)%7} -20', '#7DB26B', 4) for x in range(-110, 120, 26))
    t = toes or leg
    legs = L('M-14 62V136M14 60V138', leg, 7) + L('M-14 136l-20 6M-14 136l12 7M14 138l-18 7M14 138l20 5', t, 6)
    if pose == 'tall':
        s = P('M-86 40Q-84-22-14-24 40-24 44 14 46 72-14 82-66 86-120 74-96 62-86 40z', body) + L('M18-6Q66-34 44-78 28-112 56-128', neck, 23) + C(66, -128, 21, neck) + P('M80-136L148-120 80-114z', beak) + C(72, -132, 4.6, '#2F3A3D') + C(73.4, -133.6, 1.7, '#fff') + P('M-58 20Q-18-2 24 18-4 58-72 58z', wing or '#E3EBEA') + plume
        return G(w + legs + s, 176, 194, .98)
    if pose == 'hunch':
        s = P('M-74 66Q-86-32-10-62 58-66 62-10 58 66-8 78-52 82-102 92-86 80-74 66z', body) + E(38, -58, 42, 36, neck) + P('M72-74L134-54 72-44z', beak) + P('M-52 8Q-6-30 32 0 20 54-64 60z', wing or '#00000018') + plume
        return G(w + legs + s, 170, 194, .98)
def dove(body, neckmark, wing, head):
    return perch(body, '#EBD3C8', wing, 'long', wing, head, beak='#6E6660', bt='thin', eye='#5A2E1E', cheek=None, feat='', over=neckmark, legs='#C9566B')

BIRDS = {
 'b01': lambda: perch('#B98A62', '#F6EAD6', '#96694A', 'short', '#7E573C', '#A5714B', '#4A4038', 'cone', feat=E(30, -26, 60, 24, '#F6EAD6') + C(34, -28, 12, '#40352D') + P('M70-22Q86-30 92-20L88 0 66-2z', '#40352D') + P('M-6-52Q46-104 100-60L100-120H-10z', '#96542E'), over=L('M-50 4L-6-6', '#F6EAD6', 6), cheek=None),
 'b02': lambda: perch('#9DAE77', '#F3F2E4', '#8A9C5E', 'med', '#7C8F52', '#3A3A3E', '#33302E', 'thin', feat=P('M-8-34Q-10-90 40-94L74-78Q34-66 14-14z', '#FFFFFF') + C(24, -26, 11, '#F4F1E6') + P('M22-14Q52 6 92-10V20H10z', '#FFFFFF'), cheek=None),
 'b03': lambda: perch('#B9CF5A', '#F6F5DF', '#9DBB45', 'short', '#8AA93C', '#BDD35E', '#4A4A44', 'thin', ring='#FFFFFF', feat=P('M50-14Q74-30 96-14V20H36z', '#F2DA55')),
 'b04': lambda: perch('#35384A', '#3D4155', '#2A2D3D', 'fork', '#2A2D3D', None, '#1F2130', 'hook', eye='#1A1B26', cheek=None, wl='#6A74A033', legs='#22242F', over=C(58, -48, 10, '#565C78', 'opacity=".55"') + C(58, -48, 7.5, '#14151E') + C(60.6, -50.8, 2.6, '#fff')),
 'b05': lambda: dove('#CDB5A6', body_clip(P('M-34-20Q-2-46 22-10 0 14-30 8z', '#2F2B33') + ''.join(C(x, y, 3.6, '#FFFFFF') for x, y in ((-20, -10), (-8, -20), (4, -26), (-16, 2), (-4, -6), (8, -12), (-6, 6), (8, 0)))), '#A98B79', '#D9C6BC'),
 'b06': lambda: dove('#C98474', body_clip(L('M-30 4Q-6-2 14-22', '#2F2B33', 9)), '#B26D5C', '#B3A9AE'),
 'b07': lambda: perch('#2F4A86', '#FBF3E4', '#24396B', 'fork', '#24396B', '#2F4A86', '#2A2A33', 'short', feat=P('M44-22Q74-42 98-26V20H36z', '#C2543A') + P('M80-92L104-62 74-62z', '#C2543A'), over=body_clip(L('M44 2Q70 10 90-8', '#2F4A86', 9)), cheek=None, legs='#4A4038'),
 'b08': lambda: perch('#46618F', '#EADFD0', '#38507A', 'short', '#38507A', '#46618F', '#2A2A33', 'short', feat=P('M30-28Q64-50 98-34V30H20z', '#C97A55') + P('M80-92L104-62 74-62z', '#C97A55'), cheek=None, legs='#4A4038', bellyshape=E(36, 62, 74, 46, '#DCD0C2')),
 'b09': lambda: heron('#8C5E4A', '#9C6A50', '#8FA05C', '#4A4550', pose='hunch', wing='#6F4636', water=False, plume=P('M-6-74Q36-110 76-76 48-70 36-58 8-54-6-74z', '#2F2B33') + C(56, -62, 11, '#8FC3D8') + C(56, -62, 7.4, '#F2C230') + C(57, -62, 4, '#231B14') + L('M10-24q8 26 2 48M26-22q8 26 4 44', '#5B3A2C', 4)),
 'b10': lambda: heron('#FFFFFF', '#FFFFFF', '#3E464B', '#3B4147', toes='#F2C230', plume=L('M48-140q-22-10-40 4M48-132q-20-2-32 12', '#FFFFFF', 5) + L('M-20 4q-20 20-60 34', '#D7E2E1', 4)),
 'b11': lambda: heron('#D9E0E6', '#D9E0E6', '#E3B25A', '#3B4147', pose='hunch', wing='#9FB0BF', plume=P('M-8-66Q34-108 80-74 52-66 40-54 10-46-8-66z', '#33475E') + P('M-68 40Q-66-42-8-56 24-40 20 4-20 40-68 40z', '#4A617B') + L('M-2-70Q-40-60-62-24M-2-66Q-36-50-52-14', '#FFFFFF', 4) + C(58, -62, 9, '#D9434E') + C(59, -62, 4.4, '#231B14')),
 'b12': lambda: heron('#FFFFFF', '#F3B562', '#4A4550', '#F2B437', plume=P('M-50 8Q-10-24 28-6-20 26-60 40z', '#F6C98A') + L('M52-140q-14-16-30-12M50-134q-18-8-30-2', '#F3B562', 5), water=False),
 'b13': lambda: perch('#2C9CC4', '#F0A057', '#1F7FA6', 'short', '#1A6E92', '#2C9CC4', '#3B3B46', 'long', feat=C(24, -26, 17, '#F0A057') + P('M-4-30Q8-6 26-4L10 12-16-6z', '#FFFFFF') + P('M40-14Q74-26 96-8V20H34z', '#FFFFFF'), cheek=None, legs='#D9764A', over=''.join(C(x, y, 3, '#9BE0F2') for x, y in ((10, -68), (24, -76), (40, -80), (56, -78), (14, -54), (-28, 4), (-14, -4), (0, 6))) + L('M-46 2Q-20-14 4-10', '#7FD3EA', 5)),
 'b14': lambda: perch('#58B368', '#8CCB6E', '#3F9A55', 'short', '#358749', '#58B368', '#4A4550', 'thick', feat=P('M-4-50Q46-98 104-56L100-110H-10z', '#F2C230') + P('M30-60Q56-46 96-52L90-34Q50-28 28-44z', '#2F2B33') + P('M10-34Q40-14 90-28V6Q40 14 2-6z', '#4FB6DE') + P('M36 0Q64 4 90-10V20H40z', '#E0594F') + C(88, -58, 9, '#E0594F'), cheek=None),
 'b15': lambda: perch('#B48F70', '#D9C2A8', '#3F3A42', 'long', '#8E8C94', '#A07D62', '#3B3640', 'hook', feat=P('M48-34Q70-94 104-66V6H60z', '#3B3640') + P('M-8-60Q30-104 70-86L30-30z', '#A9A9B4'), cheek=None, over=E(-14, 24, 14, 8, '#FFFFFF') + P('M-128 134L-150 128-140 106-116 114z', '#2F2B33')),
 'b16': lambda: perch('#23283A', '#FFFFFF', '#2B4A86', 'long', '#1E5A6E', '#23283A', '#1F2130', 'short', cheek=None, over=P('M-50 2Q-24-24 14-12 0 8-40 18z', '#FFFFFF') + L('M-70 46Q-40 44-14 34', '#4C86C9', 6), legs='#23283A', bellyshape=E(34, 58, 62, 36, '#FFFFFF')),
 'b17': lambda: perch('#3A3A46', '#4A4A57', '#2C2C36', 'short', '#2C2C36', None, '#F2A93B', 'thin', feat='', cheek=None, legs='#F2A93B', over=P('M82-74Q92-100 82-104 74-96 70-82z M74-80Q80-108 70-110 62-100 60-84z', '#2C2C36') + E(-34, 40, 16, 7, '#FFFFFF') + P('M-100 84L-118 72-114 62-94 74z', '#FFFFFF')),
 'b18': lambda: perch('#23242F', '#FFFFFF', '#1D1E28', 'up', '#1D1E28', None, '#23242F', 'thin', cheek=None, legs='#23242F', over=L('M-56 12Q-24-4 10 8', '#FFFFFF', 11), bellyshape=E(26, 74, 74, 42, '#FFFFFF')),
 'b19': lambda: perch('#26262F', '#30303B', '#1C1C24', 'med', '#1C1C24', None, '#E0503F', 'thin', cheek=None, legs='#E0503F', over=P('M20-78L4-104 26-92 28-114 42-94 54-114 58-90 72-104 74-78Q46-92 20-78z', '#26262F') + C(58, -48, 11, '#4A4A57') + C(58, -48, 7.5, '#15151B') + C(60.6, -50.8, 2.6, '#fff')),
 'b20': owl,
 'b21': lambda: raptor('#7A6350', '#F7EEDF', '#A9714A', P('M-10-124Q-30-140-34-126-20-118-8-112z M10-122Q-6-146-12-136-6-124 2-114z', '#5D4A3B'), white=True),
 'b22': lambda: raptor('#6B4B34', '#8E6748', '#F6EBD6', P('M-40-108Q-60-126-58-104-54-90-40-88zM40-108Q60-126 58-104 54-90 40-88z', '#2F2620') + P('M-40-108Q0-136 40-108 20-118 0-116-20-118-40-108z', '#2F2620'), spots=True),
 'b23': lambda: perch('#2F6FCB', '#5E95DD', '#2259AE', 'long', '#2F6FCB', '#1E2030', '#E0503F', 'thick', eye='#1A1A22', ring='#F2C230', cheek=None, legs='#E0503F', over=P('M-128 134L-150 128-141 108-118 116z', '#FFFFFF') + L('M-60 50Q-34 52-14 46', '#FFFFFF', 5), feat=C(46, -42, 46, '#1E2030')),
 'b24': lambda: perch('#A9774C', '#F6EBD6', '#8E5F3A', 'short', '#7A4F2F', '#9A673F', '#5A5F6E', 'cone', cheek=None, over=body_clip(''.join(P(f'M{x} {y}q7 10 14 0', 'none', '#9A673F', 3.4) for y, xs in ((26, (28, 44, 60)), (40, (14, 30, 46, 62)), (54, (4, 20, 36, 52)), (68, (12, 28, 44))) for x in xs)), feat=''),
}

# ───────── 羽毛 ─────────
def feather(c, c2, tip=None, tipc=None, w=1.0, mark='', shaft='#F6EBD6', down='#FFFFFF', rot=28, soft=False, l=1.0):
    vane = f'M0 120Q{-50*w} 84 {-46*w}-10 {-36*w}-96 6-146 {48*w}-96 {46*w}-10 {42*w} 74 0 120z'
    i = nid()
    s = f'<defs><linearGradient id="{i}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="{c}"/><stop offset=".5" stop-color="{c}"/><stop offset=".5" stop-color="{c2}"/><stop offset="1" stop-color="{c2}"/></linearGradient></defs>' + P(vane, f'url(#{i})')
    inner = (P(f'M-80-150H80V{tip}H-80z', tipc) if tip is not None else '') + mark
    s += clip(f'<path d="{vane}"/>', inner)
    s += clip(f'<path d="{vane}"/>', ''.join(L(f'M2 {y}L{-58*w} {y-40}', '#00000018', 2.6) + L(f'M4 {y}L{58*w} {y-40}', '#00000018', 2.6) for y in range(-110, 140, 15)))
    s += ''.join(L(f'M0 {110+k*6}q{(-1)**k*22}-4 {(-1)**k*30} {10+k}', down, 5, 'opacity=".95"') for k in range(5))
    s += L('M6-140Q8 0 0 168', shaft, 5.5)
    return E(200, 306, 92, 11, '#6B4A2B', 'opacity=".12"') + G(s, 180, 172, .98 * l, rot)
def down():
    q = rnd(5); s = ''
    for k in range(58):
        a = -pi/2 + q.uniform(-1.05, 1.05); r = q.uniform(82, 126) * (1 - .22 * abs(a + pi/2)); s += L(f'M0 46Q{cos(a)*r*.4+q.uniform(-14,14):.0f} {46+sin(a)*r*.5:.0f} {cos(a)*r:.0f} {46+sin(a)*r:.0f}', q.choice(['#FFFFFF', '#FFF6E4', '#F6E3C4', '#EFD5AC']), 6.5)
    return E(190, 300, 80, 10, '#6B4A2B', 'opacity=".12"') + G(s + L('M0 40Q4 84-8 118', '#E3C79C', 5), 180, 176, 1.05, 14)
FEATHERS = {
 'f01': lambda: feather('#FFFFFF', '#F0F5F5', w=.62, shaft='#DDE6E6', l=1.02, mark=''),
 'f02': lambda: feather('#A9A9BC', '#9797AD', mark=P('M-60 30Q0 0 60 30V80Q0 60-60 80z', '#8FBFA8', x='opacity=".75"') + P('M-60 64Q0 40 60 64V110Q0 90-60 110z', '#B59AD0', x='opacity=".7"')),
 'f03': lambda: feather('#A58372', '#927060', -92, '#FFFFFF', .8, mark=P('M-80-92H80V-74H-80z', '#4A3B36')),
 'f04': lambda: feather('#C4DC72', '#AECB54', l=.62, w=1.05),
 'f05': lambda: feather('#3A7BD5', '#2E67B8', -96, '#FFFFFF', .74, mark=P('M-80-96H80V-70H-80z', '#22304E'), l=1.08),
 'f06': lambda: feather('#4CAF50', '#3E9A45', mark=P('M-80 40Q0 14 80 40V150H-80z', '#A9A9A2')),
 'f07': lambda: feather('#E8A53A', '#D98E32', w=.52, mark=P('M-14-150Q4 0 0 130 14 0 20-150z', '#8E4A22', x='opacity=".8"')),
 'f08': lambda: feather('#FF6F61', '#F2564B', mark=P('M-80 0H80V50H-80z', '#FFD25A') + P('M-80 46H80V150H-80z', '#3FA7D6')),
 'f09': lambda: feather('#C2A078', '#AD8A61', mark=''.join(P(f'M-80 {y}Q0 {y-22} 80 {y}V{y+16}Q0 {y-6}-80 {y+16}z', '#7A5C3C', x='opacity=".85"') for y in (-90, -48, -6, 36, 78))),
 'f10': lambda: feather('#3E3E4A', '#31313B', mark=P('M-80-6Q0-26 80-6V44Q0 24-80 44z', '#FFFFFF')),
 'f11': lambda: E(190, 306, 90, 10, '#6B4A2B', 'opacity=".12"') + G(L('M-70 116Q-40-20 76-134', '#C9D3D8', 13) + L('M-70 116Q-40-20 76-134', '#FFFFFF', 9) + L('M-40 130Q0 10 110-80', '#C9D3D8', 13) + L('M-40 130Q0 10 110-80', '#FFFFFF', 9), 172, 178),
 'f12': down,
 'f13': lambda: feather('#C9BFA8', '#B8AC92', mark=''.join(P(d, '#00000000') for d in ())) .replace('</g>', '', 0),
 'f14': lambda: E(196, 306, 92, 11, '#6B4A2B', 'opacity=".12"') + G(P('M0 122L-20 96-34 92-36 58-50 40-42 6-52-20-38-52-40-86-18-110 6-146 28-112 44-84 40-50 52-20 42 10 46 44 30 62 28 94 14 98z', '#FFE3A8') + P('M0 122L14 98 28 94 30 62 46 44 42 10 52-20 40-50 44-84 28-112 6-146z', '#FFD98A') + L('M-36 58L-14 40M-42 6L-16-6M-38-52L-14-58M46 44L18 34M42 10L18-2M40-50L16-56', '#E8B95A', 3.4) + L('M6-140Q8 0 0 160', '#C98F4E', 5, 'stroke-dasharray="12 9"'), 180, 172, .98, 24) + G(C(-14, 14, 13, 'none', 'stroke="#E0594F" stroke-width="7"') + C(14, 14, 13, 'none', 'stroke="#E0594F" stroke-width="7"') + P('M-10 4L16-56 6-58zM10 4L-16-56-6-58z', '#AEB9C4'), 78, 268, 1.0, 40),
}
FEATHERS['f13'] = lambda: E(200, 306, 92, 11, '#6B4A2B', 'opacity=".12"') + G(P('M0 120Q-50 84-46 40L-20 44-47 12Q-46-40-34-66L-10-52-28-84Q-14-120 6-146 30-120 38-84L14-56 42-60Q50-20 45 20L16 30 42 44Q34 90 0 120z', '#CDBFA2') + clip('<path d="M0 120Q-50 84-46 40L-20 44-47 12Q-46-40-34-66L-10-52-28-84Q-14-120 6-146 30-120 38-84L14-56 42-60Q50-20 45 20L16 30 42 44Q34 90 0 120z"/>', P('M4-150H60V140H0z', '#BBAB8B') + ''.join(L(f'M2 {y}L-58 {y-40}', '#00000018', 2.6) + L(f'M4 {y}L58 {y-40}', '#00000018', 2.6) for y in range(-110, 140, 15))) + L('M6-140Q8 0 0 168', '#EADCC0', 5.5), 180, 172, .98, 40)

# ───────── 葉子 ─────────
def sh(rx=84): return E(188, 312, rx, 10, '#4E6B3B', 'opacity=".13"')
def simple(path, c, c2, veins, stem='M0 118V158', rot=16, s=1.0, under='', over=''):
    return sh() + G(under + L(stem, c2, 7) + P(path, c) + clip(f'<path d="{path}"/>', P('M0-170H140V170H0z', '#FFFFFF', x='opacity=".12"')) + L(veins, c2, 4.4) + over, 180, 170, s, rot)
OV = 'M0 120Q-78 56-62-34-46-108 0-144 46-108 62-34 78 56 0 120z'
def lob(n, r1, r2, spread, base=0, sharp=.55):
    """掌狀裂葉：n 個裂片，朝上展開"""
    pts = []; a0 = -90 - spread / 2
    for k in range(n):
        a = a0 + spread * k / (n - 1); st = spread / (n - 1)
        r = r1 * (1 - .16 * abs(k - (n - 1) / 2) / ((n - 1) / 2))
        pts.append((a - st * .30, r * sharp)); pts.append((a, r)); pts.append((a + st * .30, r * sharp))
        if k < n - 1: pts.append((a + st / 2, r2))
    f = lambda a, r: (cos(a * pi / 180) * r, sin(a * pi / 180) * r)
    d = 'M0 34'
    for j, (a, r) in enumerate(pts):
        x, y = f(a, r); d += f'L{x:.0f} {y:.0f}'
    return d + 'z', [f(a0 + spread * k / (n - 1), r1 * .8) for k in range(n)]
def palm(n, r1, r2, spread, c, c2, s=1.0, sharp=.55, oy=0, rot=8):
    d, tips = lob(n, r1, r2, spread, sharp=sharp)
    return sh() + G(L('M0 20Q-4 70-14 116', c2, 7) + f'<path d="{d}" fill="{c}" stroke="{c}" stroke-width="14" stroke-linejoin="round"/>' + ''.join(L(f'M0 26L{x:.0f} {y:.0f}', c2, 4.2) for x, y in tips), 180, 202 + oy, s, rot)
def leaflet(x, y, r, a, b, c, c2=None): return G(P(f'M0 0Q{-a} {-b*.45} 0 {-b} {a} {-b*.45} 0 0z', c) + (L(f'M0-4V{-b*.8:.0f}', c2, 2.2) if c2 else ''), x, y, 1, r)
def pinnate(pairs, a, b, c, c2, ang=62, l=250, top=True, rot=10, taper=True):
    s = L(f'M0 130Q-8 0 0 {130-l}', c2, 6)
    for k in range(pairs):
        t = (k + .6) / pairs; y = 112 - (l - 24) * t; f = (1 - .45 * abs(t - .4) * 1.4) if taper else 1
        s += leaflet(-2, y, -ang, a * f, b * f, c, c2) + leaflet(2, y, ang, a * f, b * f, c, c2)
    return sh() + G(s + (leaflet(0, 134 - l, 0, a * .9, b * .8, c, c2) if top else ''), 180, 178, 1, rot)
def feathery(c, c2, flower=None, sub=9, pairs=7):
    s = L('M0 130Q-10 0 0-120', c2, 6)
    for k in range(pairs):
        y = 92 - 30 * k; r = 88 - abs(k - 2.4) * 11
        for sg in (-1, 1):
            ex, ey = sg * r, y - 34
            s += L(f'M0 {y}Q{ex*.5:.0f} {y-26} {ex:.0f} {ey}', c2, 3)
            for j in range(1, sub):
                t = j / (sub - 1); x = ex * t; yy = y - 40 * t + 6 * t * t
                s += E(x, yy - 6, 4.4, 7.6, c, f'transform="rotate({sg*24} {x:.0f} {yy-6:.0f})"') + E(x, yy + 6, 4.4, 7.6, c, f'transform="rotate({-sg*30} {x:.0f} {yy+6:.0f})"')
    return sh() + G(s + (flower or ''), 180, 184, 1, 8)
def flower5(x, y, r, c, cc, s=1.0): return G(''.join(E(0, -r * .72, r * .46, r * .62, c, f'transform="rotate({72*k})"') for k in range(5)) + C(0, 0, r * .3, cc), x, y, s)
def fern():
    s = L('M-10 140Q-50 0 10-80 60-130 78-78 82-46 54-48 40-54 46-68', '#4E8F45', 10)
    for k in range(9):
        t = k / 9; x = -14 - 26 * sin(t * pi) + 14 * t; y = 120 - 196 * t; r = 74 - 48 * t
        s += leaflet(x, y, -70 + t * 16, 11 - 4 * t, r, '#6BB35A', '#4E8F45') + leaflet(x, y, 66 - t * 10, 11 - 4 * t, r, '#7CC268', '#4E8F45')
    return sh() + G(s, 178, 176)
LEAVES = {
 'l01': lambda: simple('M0 116Q-70 62-60-20-46-92 0-150 46-92 60-20 70 62 0 116z', '#78AE58', '#4C7F3B', 'M0 116V-130M0 86Q-44 30-36-64M0 86Q44 30 36-64M0 0L-30-26M0 0L30-26M0-46L-22-70M0-46L22-70'),
 'l02': lambda: simple('M0 112Q-84 70-74-18-60-92 0-128 60-92 74-18 84 70 0 112z', '#4F8F4C', '#2F6A35', 'M0 112V-112M0 60L-52 22M0 60L52 22M0 14L-56-24M0 14L56-24M0-32L-44-66M0-32L44-66', over=E(-26, -40, 14, 40, '#FFFFFF', 'opacity=".22" transform="rotate(14 -26 -40)"')),
 'l03': lambda: simple('M0-160Q-8-122-24-106-96-84-88-10-82 60-26 84-8 88 0 74 8 88 26 84 82 60 88-10 96-84 24-106 8-122 0-160z', '#8CC152', '#5C9437', 'M0 78V-150M0 62L-60 26M0 62L60 26M0 22L-66-18M0 22L66-18M0-22L-50-58M0-22L50-58', 'M0 74V148', 188),
 'l04': lambda: palm(3, 150, 74, 148, '#E8875E', '#B4532F', .98, .74, 6),
 'l05': lambda: palm(5, 150, 58, 204, '#DB5A62', '#9E2E3E', .96, .5, -6),
 'l06': lambda: pinnate(5, 24, 78, '#8DB255', '#5F8238', 58, 236) + L('M206 96Q250 66 296 104M206 96Q244 92 284 128', '#8E9A5A', 4) + L('M196 70Q140 58 80 96', '#8E9A5A', 4) + G(''.join(P('M0 0Q-16-14 0-30 16-14 0 0z', c) for c in ('#F08A9B',)) + G(P('M0 0Q-16-14 0-30 16-14 0 0z', '#F6A3AE'), 18, 8, 1, 30) + G(P('M0 0Q-16-14 0-30 16-14 0 0z', '#E8748A'), -18, 8, 1, -30), 74, 92, 1.1) + flower5(288, 96, 17, '#FFD24A', '#E0594F') + flower5(306, 132, 14, '#FFD24A', '#E0594F') + flower5(270, 130, 13, '#FFDB6E', '#E0594F'),
 'l07': lambda: sh(60) + G(L('M0 140V-120', '#9A7B5A', 11) + ''.join(E(0, y, w, 21, c) + E(0, y - 8, w * .9, 14, c2) for y, w, c, c2 in ((66, 128, '#7FB35C', '#97C772'), (14, 106, '#86BB62', '#9ECD79'), (-36, 82, '#8DC269', '#A7D482'), (-82, 56, '#95CA70', '#B0DB8C'), (-120, 30, '#9FD27B', '#BBE399'))), 180, 180),
 'l08': lambda: simple('M0 122Q-22 70-66 8-106-60-58-112-20-140 0-132 20-140 58-112 106-60 66 8 22 70 0 122z', '#D0564E', '#8E2C2C', 'M0 122V-116M0 70L-36 30M0 70L36 30M0 26L-58-20M0 26L58-20M0-22L-66-68M0-22L66-68M0-66L-36-104M0-66L36-104', over=P('M-58-112Q-20-140 0-132L0-96Q-34-92-58-112z', '#E8874E', x='opacity=".65"')),
 'l09': lambda: feathery('#6CB35A', '#4A8A3F', G(flower5(0, 0, 38, '#F0503C', '#FFD24A') + L('M0 0L-8-46M0 0L10-48M0 0L30-38', '#FFD24A', 3), 88, -88)),
 'l10': lambda: palm(5, 136, 24, 220, '#7DB35B', '#557F3A', .84, .55, 22) + G(''.join(E(0, -30, 19, 32, '#F0762E', f'transform="rotate({72*k})"') for k in range(5)) + ''.join(L(f'M0 0L{cos(a)*18:.0f} {sin(a)*18:.0f}', '#FFD24A', 4) for a in [k * pi / 6 for k in range(12)]) + C(0, 0, 8, '#FFE08A'), 268, 262, .98),
 'l11': lambda: pinnate(6, 15, 66, '#7FB56A', '#557F47', 56, 236) + ''.join(flower5(x, y, 15, '#CDB6F0', '#7A4FA8') for x, y in ((276, 82), (300, 108), (262, 114), (288, 138), (316, 80))),
 'l12': lambda: sh() + G(L('M0 146V20', '#4F7F42', 7) + leaflet(0, 26, 0, 58, 170, '#6FA85C', '#4F7F42') + leaflet(-4, 30, -74, 48, 134, '#7DB567', '#4F7F42') + leaflet(4, 30, 74, 48, 134, '#63994F', '#4F7F42'), 180, 176),
 'l13': lambda: sh() + G(L('M0 40Q-4 96-22 142', '#C79A2E', 7) + P('M0 44Q-56 10-132-14-138-74-74-104-34-120-8-108L0-66 8-108Q34-120 74-104 138-74 132-14 56 10 0 44z', '#F7C948') + ''.join(L(f'M0 40L{x} {y}', '#DDA82E', 3) for x, y in ((-122, -20), (-116, -56), (-88, -86), (-56, -102), (-26, -106), (26, -106), (56, -102), (88, -86), (116, -56), (122, -20))), 180, 188, 1, 8),
 'l14': lambda: sh() + G(L('M-10 146Q0 20 10-130', '#8E6240', 8) + ''.join(leaflet(x, y, r, 30, 112, c, '#4C7F46') for x, y, r, c in ((-4, 90, -62, '#5F9A57'), (2, 60, 58, '#6CAA62'), (2, 10, -52, '#6CAA62'), (6, -22, 54, '#5F9A57'), (10, -118, 6, '#7ABA6E'))) + ''.join(G(''.join(C(8 * cos(a * pi / 2 + .6), 8 * sin(a * pi / 2 + .6), 6.4, '#FFC445') for a in range(4)) + C(0, 0, 3.4, '#EE932F'), x, y) for x, y in ((14, 34), (-12, 44), (22, 58), (-8, 20), (30, 22), (14, -44), (-10, -34), (24, -58), (6, -66), (32, -36), (-18, 62))), 178, 190, .86),
 'l15': lambda: sh() + G(''.join(leaflet(0, 140, r, 32, h, c, c2) for r, h, c, c2 in ((-44, 214, '#5BA651', '#3D7F39'), (40, 220, '#6AB55E', '#3D7F39'), (-14, 268, '#76C168', '#4C9143'), (16, 262, '#62AD57', '#3D7F39'))) + L('M8 140Q26 60 74 4', '#8E6240', 5) + ''.join(G(P('M0 0Q-18 10-8 34 2 44 12 34 20 10 0 0z', '#FFF6EA') + P('M-6 26Q2 42 12 32L8 22z', '#F28C8C'), x, y, .92, -14) for x, y in ((74, 0), (92, 16), (60, 24), (82, 42))), 176, 170),
 'l16': fern,
 'l17': lambda: sh() + G(L('M0 146V-96', '#5B9A6B', 8) + ''.join(P(d, c) + L(v, '#3F8F68', 3.4) for d, c, v in (
     ('M0 70Q-26 20-86 22-128 34-136 60-104 104-52 98-14 94 0 70z', '#6CC49A', 'M-4 70Q-60 58-126 60M-40 64L-56 40M-40 64L-50 90M-78 60L-92 38M-78 60L-88 86'), ('M0 70Q26 20 86 22 128 34 136 60 104 104 52 98 14 94 0 70z', '#5BB489', 'M4 70Q60 58 126 60M40 64L56 40M40 64L50 90M78 60L92 38M78 60L88 86'),
     ('M0-10Q-22-54-68-60-104-54-114-30-88 6-42 6-12 6 0-10z', '#7ED0A8', 'M-4-10Q-50-24-104-32M-36-18L-48-42M-36-18L-44 2'), ('M0-10Q22-54 68-60 104-54 114-30 88 6 42 6 12 6 0-10z', '#6CC49A', 'M4-10Q50-24 104-32M36-18L48-42M36-18L44 2'),
     ('M0-76Q-46-82-44-116-26-142 0-150 26-142 44-116 46-82 0-76z', '#8ADAB4', 'M0-78V-138M0-96L-20-112M0-96L20-112'))), 180, 176),
 'l18': lambda: sh() + G(L('M0 146Q-6 100 0 66', '#8E6E5A', 7) + ''.join(G(L('M0 0V-150', '#7A9A5C', 4) + ''.join(leaflet(-1, -16 - k * 13, -66, 6.6, 34 - abs(k - 4) * 2.6, '#8CCB8A') + leaflet(1, -16 - k * 13, 66, 6.6, 34 - abs(k - 4) * 2.6, '#9BD798') for k in range(10)), 0, 66, 1, r) for r in (-58, -20, 20, 58)) + G(''.join(L(f'M0 0L{cos(a)*30:.0f} {sin(a)*30:.0f}', '#F49AC1', 3) + C(cos(a) * 30, sin(a) * 30, 2.6, '#FBD3E4') for a in [k * pi / 13 for k in range(26)]) + C(0, 0, 11, '#E87FAE'), 96, 96), 172, 170),
}

# ───────── 茶 ─────────
def steam(x=180, y=92): return ''.join(L(f'M{x+dx} {y+34}q-14-18 0-34t0-34', '#FFFFFF', 7, 'opacity=".85"') for dx in (-30, 2, 34))
def cup(liq, liq2, body='#FFFFFF', band='#BFE3D8', kind='cup', cold=False, mark=''):
    s = E(184, 300, 118, 15, '#6B4A2B', 'opacity=".13"')
    if kind == 'glass':
        s += P('M104 104H256L244 278Q242 294 226 294H134Q118 294 116 278z', '#EAF6F8', x='opacity=".92"') + P('M110 142H250L241 274Q240 284 228 284H132Q120 284 119 274z', liq) + P('M110 142H250L248 164Q180 176 112 164z', liq2)
        s += ''.join(G(R(-20, -20, 40, 40, 9, '#FFFFFF', 'opacity=".62"') + L('M-10-8L6-12', '#FFFFFF', 4), x, y, 1, r) for x, y, r in ((148, 172, -14), (200, 164, 18), (176, 210, 34))) + L('M124 120L134 262', '#FFFFFF', 7, 'opacity=".7"')
        return s + mark
    if kind == 'gaiwan':
        s += E(180, 282, 104, 18, '#EADFCB') + E(180, 278, 96, 14, '#FFFFFF') + P('M96 150H264Q256 262 208 272H152Q104 262 96 150z', body) + P('M101 186Q180 206 259 186L256 208Q180 228 104 208z', band) + E(180, 150, 84, 23, '#EDE6D8') + E(180, 151, 74, 18, liq) + E(172, 148, 40, 8, liq2) + mark
        return s + (steam() if not cold else '')
    if kind == 'mug':
        s += P('M250 158Q306 154 300 206 294 246 238 244', 'none', body, 17) + P('M94 134H258V252Q258 288 222 288H130Q94 288 94 252z', body) + P('M94 212H258V236H94z', band) + E(176, 134, 82, 21, '#F2EADB') + E(176, 135, 71, 16, liq) + E(168, 132, 38, 7, liq2) + mark
        return s + (steam(176, 74) if not cold else '')
    if kind == 'bowl':
        s += P('M72 152H288Q280 256 222 284H138Q80 256 72 152z', body) + P('M80 190Q180 214 280 190 274 214 262 232 180 250 98 232 86 214 80 190z', band) + E(180, 152, 108, 29, '#EFE6D6') + E(180, 154, 96, 23, liq) + E(168, 150, 52, 10, liq2) + mark
        return s + (steam(180, 82) if not cold else '')
    s += E(180, 284, 88, 14, '#EADFCB') + P('M92 142H268L250 252Q246 280 218 280H142Q114 280 110 252z', body) + P('M100 194H260L255 226H105z', band) + E(180, 142, 88, 23, '#F2EADB') + E(180, 143, 77, 18, liq) + E(170, 140, 42, 8, liq2) + mark
    return s + (steam() if not cold else '')
def balls(c, n=11, x=276, y=284, seed=2):
    q = rnd(seed); return ''.join(E(x + q.uniform(-46, 38), y + q.uniform(-9, 16), 9.5, 8, c, f'transform="rotate({q.randint(0,90)} {x} {y})"') if False else C(x + q.uniform(-44, 40), y + q.uniform(-8, 18), q.uniform(7, 9.5), q.choice(c)) for _ in range(n))
def strips(c, n=12, x=276, y=288, seed=3):
    q = rnd(seed); return ''.join(G(P('M-20 0Q-6-7 20 0 6 7-20 0z', q.choice(c)), x + q.uniform(-42, 36), y + q.uniform(-10, 14), 1, q.randint(-40, 40)) for _ in range(n))
def osm(x, y, s=1): return G(''.join(C(8 * cos(a * pi / 2 + .6), 8 * sin(a * pi / 2 + .6), 6.4, '#FFC445') for a in range(4)) + C(0, 0, 3.4, '#EE932F'), x, y, s)
def petal(x, y, r, c, cc, n=5, s=1.0): return G(''.join(E(0, -r * .7, r * .42, r * .6, c, f'transform="rotate({360/n*k})"') for k in range(n)) + C(0, 0, r * .32, cc), x, y, s)
GR = ['#4E5B3A', '#5E6E45', '#3F4A30']; DK = ['#4A3428', '#5B4032', '#3A2920']
TEAS = {
 't01': lambda: cup('#C98F4B', '#DBA967', kind='gaiwan', band='#8FC7B8') + balls(GR),
 't02': lambda: cup('#D9A548', '#E8BE6C', kind='gaiwan', band='#F6DB9A', mark=osm(156, 148, .8) + osm(196, 152, .8) + osm(178, 144, .7)) + ''.join(osm(x, y, 1.1) for x, y in ((250, 290), (276, 280), (300, 294), (268, 302))),
 't03': lambda: cup('#D8DB9A', '#E7E9B8', kind='gaiwan', band='#CFE0A8') + strips(['#5E7A4A', '#486239', '#74905A']),
 't04': lambda: cup('#D98A4E', '#E8A670', band='#F2C9A8', mark='') + strips(['#8E5A3C', '#F2E6CE', '#6B4030', '#C98F5E']) + G(P('M0 0Q-9-10 0-26 9-10 0 0z', '#8CCB6A') + C(0, -26, 5, '#5F9A4A') + L('M-6-14l-10-4M6-14l10-4M-5-6l-10 3M5-6l10 3', '#5F9A4A', 2.6), 92, 298, 1.3, -40),
 't05': lambda: cup('#A5673A', '#BC8052', body='#C98F6B', band='#B4765A', kind='gaiwan') + balls(['#3F2E24', '#54402F', '#2F231B']),
 't06': lambda: cup('#D9D489', '#E8E3A6', kind='gaiwan', band='#A9CBE0') + balls(GR) + P('M54 118a16 16 0 0 1 6-31a22 22 0 0 1 41-5a17 17 0 0 1 22 14a13 13 0 0 1-2 22z', '#FFFFFF', x='opacity=".95"'),
 't07': lambda: cup('#F0E3AE', '#F8F0CC', band='#FFF1D2') + balls(GR) + G(P('M-22-34h44v12l10 16v52q0 10-10 10h-44q-10 0-10-10v-52l10-16z', '#FFFFFF') + R(-32, 6, 64, 24, 0, '#CFE8F5') + R(-22, -44, 44, 12, 4, '#8FC7E8'), 74, 262, .9),
 't08': lambda: cup('#DCE0A2', '#EBEEC2', kind='mug', band='#D6E8B0') + petal(286, 286, 19, '#FFFFFF', '#FFD24A') + petal(312, 270, 14, '#FBD3DE', '#FFD24A'),
 't09': lambda: cup('#B5393F', '#CC5A5C', band='#F2B8B4') + G(P('M0 40Q-34 6 0-36 34 6 0 40z', '#6CC49A') + L('M0 36V-26M0 14L-14 0M0 14L14 0', '#3F8F68', 3), 282, 276, .95, 34) + G(R(-34, -8, 68, 9, 4, '#A9653C') + R(-32, 3, 66, 9, 4, '#8E5230'), 86, 296, 1, -12),
 't10': lambda: cup('#C2623C', '#D98055', band='#F6D08A') + G(P('M0 0Q-9-10 0-26 9-10 0 0z', '#8CCB6A') + L('M-6-14l-10-4M6-14l10-4', '#5F9A4A', 2.6), 90, 300, 1.2, 30) + G(P('M-30-20Q-34 24 0 26T30-20z', '#F2B437') + R(-34, -30, 68, 13, 6, '#C98F4E') + E(-10, -4, 7, 11, '#FFE08A', 'opacity=".7"'), 286, 274),
 't11': lambda: cup('#B98A62', '#D3A97F', kind='mug', band='#E8B98A') + strips(DK) ,
 't12': lambda: cup('#DDA25A', '#EBBC7E', band='#CDB6F0', mark='') + strips(['#7A5A3C', '#5E4530', '#93704C']) + ''.join(C(x, y, 11, c) for x, y, c in ((74, 276, '#9A7BC8'), (92, 270, '#A98BD6'), (66, 294, '#8A6ABB'), (86, 292, '#B79AE0'), (102, 288, '#9A7BC8'))) + L('M82 262v-16', '#8E6240', 4),
 't13': lambda: cup('#9C5A2C', '#B87340', band='#B9C7E6') + G(C(0, 0, 30, '#F2D24A') + C(0, 0, 24, '#FBE98E') + ''.join(L(f'M0 0L{cos(a)*22:.0f} {sin(a)*22:.0f}', '#F2D24A', 3) for a in [k * pi / 4 for k in range(8)]), 282, 278) + G(P('M0 0L-26-13V13zM0 0L26-13V13z', '#4A5578') + C(0, 0, 7, '#36405E'), 180, 246),
 't14': lambda: cup('#8DBB4E', '#AFD372', kind='bowl', body='#5B5048', band='#6B5E54', mark=''.join(C(x, y, 5, '#CBE59C') for x, y in ((140, 156), (212, 150), (196, 164), (160, 166), (228, 158)))) + G(R(-9, -76, 18, 50, 7, '#E6CB92') + ''.join(L(f'M0-28Q{k*7} 6 {k*6} 36', '#D9B972', 3.4) for k in range(-4, 5)) + R(-12, -34, 24, 10, 4, '#4A4038'), 304, 262, .92, 18),
 't15': lambda: cup('#C5D46A', '#D9E48E', body='#E8EFE0', band='#9CC48A') + strips(['#4F8A3C', '#3C6E2E', '#69A552']),
 't16': lambda: cup('#B5743C', '#C98F58', body='#EADBC6', band='#A9795A', kind='mug') + strips(['#8E5F3A', '#7A4F2F', '#A57548']),
 't17': lambda: cup('#CFCB72', '#E0DC94', body='#EFE6D2', band='#B7C77E') + strips(['#5E8A46', '#487034'], 7) + ''.join(E(x, y, 7, 4.4, c, f'transform="rotate({r} {x} {y})"') for x, y, c, r in ((248, 300, '#E3B96A', 20), (262, 306, '#F6E6C2', -10), (300, 302, '#D9A548', 40), (284, 310, '#F6E6C2', 0), (310, 290, '#E3B96A', -30), (236, 290, '#C98F4E', 10))) + G(petal(0, 0, 13, '#FFF6DE', '#F2D9A0'), 276, 278),
 't18': lambda: cup('#DDE3A4', '#ECF0C6', band='#FFFFFF', body='#E3F0E4', mark=petal(168, 146, 15, '#FFFFFF', '#F6E08A') + petal(202, 152, 12, '#FFFFFF', '#F6E08A')) + petal(270, 286, 22, '#FFFFFF', '#F6E08A') + petal(302, 296, 17, '#FFFFFF', '#F6E08A') + G(P('M0 0Q-16-22 0-48 16-22 0 0z', '#7DB77A'), 300, 270, .9, 50),
 't19': lambda: cup('#5E2F20', '#7C4632', kind='bowl', body='#8E5A44', band='#774735') + G(C(0, 0, 42, '#4A3428') + C(0, 0, 42, 'none', 'stroke="#5B4032" stroke-width="6"') + C(0, 0, 14, '#5B4032') + ''.join(L(f'M{cos(a)*18:.0f} {sin(a)*18:.0f}L{cos(a+.3)*36:.0f} {sin(a+.3)*36:.0f}', '#6E4E3C', 3) for a in [k * pi / 5 for k in range(10)]), 292, 264, .9),
 't20': lambda: cup('#EFE6BE', '#F8F2DA', kind='glass').replace('opacity=".62"', 'opacity="0"').replace('M-10-8L6-12', 'M0 0') + ''.join(G(P('M0 0Q-10-26 0-62 10-26 0 0z', '#C5D6B4') + L('M-3-14L-2-48M3-14L2-48', '#F4F8EE', 3), x, y, 1, r) for x, y, r in ((160, 282, -8), (182, 286, 4), (204, 280, 12), (150, 276, -20), (274, 302, 74), (262, 290, 58))),
 't21': lambda: cup('#A9683A', '#BF8350', kind='glass') + ''.join(E(x, y, 11, 6, c, f'transform="rotate({r} {x} {y})"') for x, y, c, r in ((272, 296, '#C98F4E', 20), (296, 288, '#8E5F3A', -20), (288, 304, '#B07A46', 6), (312, 300, '#C98F4E', 44))),
 't22': lambda: cup('#EED36C', '#F8E596', band='#FFF1B8', mark=petal(178, 146, 15, '#FFFFFF', '#F6B93B', 9)) + ''.join(petal(x, y, r, '#FFFFFF', '#F6B93B', 9) for x, y, r in ((276, 282, 24), (306, 298, 17), (84, 292, 19))),
 't23': lambda: cup('#C9263E', '#E04C5E', kind='glass') + G(''.join(P('M0 0Q-18-26 0-58 18-26 0 0z', c, x=f'transform="rotate({r})"') for r, c in ((-56, '#A81C36'), (56, '#A81C36'), (-28, '#C42C46'), (28, '#C42C46'), (0, '#D94058'))) + C(0, 0, 14, '#7E1228'), 284, 296, .95),
 't24': lambda: cup('#7C4A24', '#96602F', kind='glass') + G(P('M-46-24Q0-46 46-24V24Q0 46-46 24z', '#CFE8C2') + E(-46, 0, 12, 24, '#7DB77A') + E(46, 0, 12, 24, '#F4FAEC') + E(46, 0, 6, 14, '#E3F0D6'), 278, 286, .72) + R(70, 278, 30, 24, 6, '#8E5A30') + R(84, 262, 28, 22, 6, '#A56C3C'),
}

# ───────── 天空 ─────────
def frame(inner): return R(27, 33, 306, 306, 66, '#6B4A2B', 'opacity=".13"') + clip('<rect x="27" y="27" width="306" height="306" rx="66"/>', inner)
def cloud(x, y, s=1, c='#FFFFFF', o=1): return G(P('M-70 26a26 26 0 0 1 8-51a36 36 0 0 1 68-10a29 29 0 0 1 40 22a21 21 0 0 1-4 39z', c), x, y, s, 0, o)
def hill(c1, c2, y=262): return P(f'M20 {y+16}Q100 {y-24} 190 {y+10}T340 {y}V340H20z', c1) + P(f'M20 {y+44}Q120 {y+10} 220 {y+42}T340 {y+30}V340H20z', c2)
def rain(n, l, c, w=5, seed=1, dx=-8):
    q = rnd(seed); return ''.join(L(f'M{q.randint(30,336)} {q.randint(110,300)}l{dx} {l}', c, w) for _ in range(n))
def stars(n, seed=4, c='#FFF6D8', big=3.4, y1=300):
    q = rnd(seed); return ''.join(C(q.randint(36, 324), q.randint(36, y1), q.uniform(1.2, big), c) for _ in range(n))
def sky(a, b, m=None): return grad(a, b, 0, 0, 360, 360, 0, m)
def bow(cx, cy, r, w=11, o=.95): return ''.join(f'<circle cx="{cx}" cy="{cy}" r="{r-k*w}" fill="none" stroke="{c}" stroke-width="{w+.6}" opacity="{o}"/>' for k, c in enumerate(('#F47C6C', '#F9A66B', '#FFD96A', '#8CCB7A', '#6FB9E0', '#6E8AD6', '#A98BD6')))
MOONC = '#FFF1C2'
SKYS = {
 's01': lambda: frame(sky('#7FC9EC', '#DDF4F6') + glow(180, 140, 130, '#FFF3B8', .9) + C(180, 140, 56, '#FFD25A') + C(180, 140, 46, '#FFE07E') + hill('#A5D68A', '#8CC772')),
 's02': lambda: frame(sky('#9AD3EC', '#E8F6F6') + C(236, 112, 44, '#FFD96A') + cloud(150, 130, 1.25) + cloud(238, 190, 1.05, '#F4FAFB') + cloud(92, 210, .8, '#FFFFFF') + hill('#A5D68A', '#8CC772', 276)),
 's03': lambda: frame(sky('#B9CDD6', '#E6EEEC') + cloud(180, 98, 1.6, '#E9EFF0') + rain(34, 13, '#8FB9CC', 3.4, 2, -3) + hill('#A9CDA0', '#93BE8C', 276)),
 's04': lambda: frame(sky('#5B6E8C', '#A9B8C2') + cloud(150, 92, 1.9, '#465670') + cloud(230, 110, 1.5, '#53647F') + rain(40, 38, '#D3E6F0', 5, 3, -14) + P('M196 128L150 212h34l-18 66 66-92h-36l24-58z', '#FFE07E') + hill('#6E9A7A', '#5C876A', 284)),
 's05': lambda: frame(sky('#FFE2A6', '#DDF1F0') + glow(108, 104, 110, '#FFF1B8', .95) + C(108, 104, 42, '#FFCF4A') + cloud(232, 116, 1.25) + rain(20, 24, '#6FB5D8', 5, 5, -6) + hill('#A5D68A', '#8CC772', 276)),
 's06': lambda: frame(sky('#A9DBF0', '#F2F9F4') + bow(180, 270, 158, 14) + C(180, 270, 60, '#E9F6F4', 'opacity=".5"') + cloud(66, 262, 1.0) + cloud(300, 262, 1.0) + P('M20 262H340V340H20z', '#A5D68A') + hill('#A5D68A', '#8CC772', 262)),
 's07': lambda: frame(sky('#4A4E78', '#8A86B4') + cloud(180, 96, 2.0, '#363A5E') + cloud(110, 118, 1.3, '#41466E') + P('M206 122L146 214h40l-22 88 84-116h-44l34-64z', '#FFE88A') + P('M96 160L74 200h16l-8 36 32-48H96l12-28z', '#FFF3BC', x='opacity=".8"') + hill('#4C5F66', '#3D4F58', 296)),
 's08': lambda: frame(sky('#D3DDE2', '#F1F4F3') + P('M60 330V190l24-40 24 40v140z', '#B7C8C4', x='opacity=".8"') + P('M210 330V160l30-48 30 48v170z', '#A9BDB9', x='opacity=".75"') + P('M130 330V220l20-34 20 34v110z', '#C5D3D0', x='opacity=".8"') + ''.join(R(x, y, w, 30, 15, '#FFFFFF', f'opacity="{o}"') for x, y, w, o in ((10, 150, 240, .75), (110, 200, 260, .85), (0, 246, 280, .9), (90, 292, 280, .95)))),
 's09': lambda: frame(sky('#C58AC2', '#FFCB7E', '#FF9A7A') + glow(180, 246, 130, '#FFF0B0', .85) + C(180, 250, 50, '#FFDE7A') + cloud(104, 128, 1.15, '#FFB39A') + cloud(258, 168, 1.0, '#FFC6A0') + cloud(200, 96, .7, '#F49AA8') + P('M0 262H360V340H0z', '#7A6A9E') + L('M150 278h60M136 296h88M160 314h40', '#FFD98A', 6)),
 's10': lambda: frame(sky('#2E3F86', '#F3B9A0', '#6F7FC4') + stars(10, 6, y1=130) + C(248, 100, 7, '#FFFFFF') + P('M20 262h40v-34h34v34h30v-56h40v56h26v-28h36v28h30v-46h32v46h52v90H20z', '#2A3260') + ''.join(R(x, y, 9, 11, 2, '#FFDE8A') for x, y in ((74, 238), (138, 220), (150, 240), (208, 244), (268, 230), (268, 250), (138, 250)))),
 's11': lambda: frame(sky('#27325F', '#7A80B4') + stars(24, 7) + glow(180, 160, 140, '#FFF3C2', .7) + C(180, 160, 70, MOONC) + C(156, 142, 13, '#F2DD9C') + C(202, 178, 17, '#F2DD9C') + C(196, 128, 8, '#F2DD9C') + hill('#3E4A78', '#333E68', 280)),
 's12': lambda: frame(sky('#1C2244', '#454C7E') + stars(46, 8) + f'<circle cx="180" cy="160" r="62" fill="#232A52" stroke="#8C93C4" stroke-width="3" stroke-dasharray="7 10"/>' + hill('#2C3560', '#232B50', 280)),
 's13': lambda: frame(sky('#141B40', '#3F4A86') + P('M20 250Q140 90 340 60V130Q170 160 20 330z', '#6E79B8', x='opacity=".35"') + stars(110, 9, big=3.0) + ''.join(G(P('M0-13L3.4-3.4 13 0 3.4 3.4 0 13-3.4 3.4-13 0-3.4-3.4z', '#FFFFFF'), x, y, s) for x, y, s in ((96, 92, 1), (244, 134, 1.2), (160, 200, .8), (286, 78, .8))) + hill('#1E2650', '#181F42', 288)),
 's14': lambda: frame(sky('#2B3768', '#7F8ABC') + f'<circle cx="180" cy="166" r="106" fill="none" stroke="#DCE6F8" stroke-width="13" opacity=".5"/><circle cx="180" cy="166" r="98" fill="none" stroke="#F6CFC0" stroke-width="4" opacity=".5"/>' + glow(180, 166, 90, '#FFFFFF', .5) + C(180, 166, 38, MOONC) + C(168, 158, 7, '#F2DD9C') + C(194, 176, 9, '#F2DD9C') + ''.join(R(x, y, w, 12, 6, '#FFFFFF', 'opacity=".16"') for x, y, w in ((40, 110, 150), (190, 136, 150), (60, 226, 200), (150, 256, 160)))),
 's15': lambda: frame(sky('#7DBFE4', '#DDF0F4') + ''.join(E(48 + c * 40 + (r % 2) * 20, 72 + r * 32, 17 - abs(r - 3) * .6, 9.5, '#FFFFFF', f'opacity="{.95 - r*.04:.2f}" transform="rotate(-12 {48 + c * 40 + (r % 2) * 20} {72 + r * 32})"') for r in range(7) for c in range(8))),
 's16': lambda: frame(sky('#A9C5DE', '#EEF5F8') + ''.join(G(''.join(L(f'M0 0V-22M0-14l-7-7M0-14l7-7', '#FFFFFF', 4, f'transform="rotate({60*k})"') for k in range(6)), x, y, s) for x, y, s in ((96, 92, 1.1), (262, 80, .8), (220, 160, .7), (66, 178, .7), (300, 196, .9))) + G(P('M-86 0Q0 26 86 0V34Q0 60-86 34z', '#E0594F') + P('M36 34L30 104 66 100 70 28z', '#C94A44') + L('M34 104v14M46 104v14M58 102v14', '#E0594F', 6) + L('M-60 14v26M-30 22v26M0 24v26M30 22v26', '#F6A29A', 6), 180, 224)),
 's17': lambda: frame(sky('#9DB9CC', '#E4ECEE') + ''.join(L(d, '#FFFFFF', 10, 'opacity=".95"') for d in ('M30 120H214Q258 120 254 86 246 60 218 72', 'M30 166H270Q314 168 306 206 294 230 268 214', 'M30 212H170Q206 214 200 246 190 264 168 252')) + G(P('M0 0Q-14-18 0-42 14-18 0 0z', '#E8A24E'), 118, 98, 1, 62) + G(P('M0 0Q-14-18 0-42 14-18 0 0z', '#C97A45'), 250, 288, 1, 100) + G(P('M0 0Q-14-18 0-42 14-18 0 0z', '#8CB86A'), 88, 270, .9, 40)),
 's18': lambda: frame(sky('#FFB26B', '#FFE8B8') + glow(180, 128, 150, '#FFF0B0', .9) + C(180, 128, 62, '#FF8A4A') + C(180, 128, 52, '#FFA45E') + ''.join(L(f'M{x} 306q-16-20 0-40t0-40', '#FFFFFF', 9, 'opacity=".7"') for x in (76, 130, 184, 238, 292)) + P('M20 312H340V340H20z', '#E8B06A')),
}
ALL = {**BIRDS, **FEATHERS, **LEAVES, **TEAS, **SKYS}

async def main(out, ids):
    from playwright.async_api import async_playwright
    from PIL import Image
    import io
    os.makedirs(out, exist_ok=True)
    async with async_playwright() as pw:
        b = await pw.chromium.launch(); pg = await b.new_page(viewport={'width': W, 'height': W}, device_scale_factor=1)
        for i in ids:
            await pg.set_content(f'<body style="margin:0;background:transparent"><svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{W}" viewBox="0 0 360 360">{ALL[i]()}</svg></body>')
            raw = await pg.screenshot(omit_background=True, type='png')
            Image.open(io.BytesIO(raw)).save(os.path.join(out, f'{i}.webp'), quality=84, method=6)
        await b.close()

if __name__ == '__main__':
    out = sys.argv[1]; ids = sys.argv[2:] or list(ALL)
    asyncio.run(main(out, ids)); print(len(ids))
