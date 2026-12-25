"""綠蔭禮儀學堂的九個房間（原創，480×360）：修好的樣子與還沒修的樣子，加上屋頂和霖蘅坐在窗邊。"""
import sys, os, asyncio, io
from math import sin, cos, pi
from tea_parts import *
import tea_parts as T

W, H = 480, 360
WOOD, WOOD2, CREAM, TEAL = '#C49A6C', '#A87B4E', '#FBF1DA', '#5AA394'
def room(wall, wall2, floor, floor2, body, plank=True):
    s = R(0, 0, W, 250, 0, wall) + R(0, 206, W, 44, 0, wall2) + R(0, 200, W, 8, 0, '#00000014')
    s += R(0, 250, W, 110, 0, floor) + (''.join(L(f'M0 {y}H{W}', floor2, 3) for y in (276, 306, 338)) + ''.join(L(f'M{x} {y}v{h}', floor2, 3) for x, y, h in ((90, 250, 26), (300, 250, 26), (190, 276, 30), (400, 276, 30), (60, 306, 32), (270, 306, 32), (360, 338, 22), (150, 338, 22))) if plank else '')
    return s + R(0, 244, W, 10, 0, '#FFFFFF', 'opacity=".55"') + body
def win(x, y, w, h, kind='day'):
    c = {'day': ('#BFE3F2', '#EAF7F0'), 'dusk': ('#F6C9A0', '#FBE6C4'), 'night': ('#3A4680', '#7079B0')}[kind]
    inner = grad(c[0], c[1], x, y, w, h) + (E(x + w * .3, y + h * 1.02, w * .5, h * .34, '#A9D08E') + E(x + w * .86, y + h * 1.06, w * .5, h * .36, '#93C07C') if kind != 'night' else C(x + w * .7, y + h * .34, h * .16, '#FFF1C2') + ''.join(C(x + w * a, y + h * b, 2, '#fff') for a, b in ((.2, .2), (.36, .5), (.5, .24), (.16, .66), (.86, .7))))
    return R(x - 9, y - 9, w + 18, h + 18, 12, WOOD2) + clip(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="6"/>', inner) + R(x + w / 2 - 3, y, 6, h, 0, WOOD2) + R(x, y + h / 2 - 3, w, 6, 0, WOOD2) + R(x - 16, y + h + 8, w + 32, 10, 5, WOOD)
def sh(x, y, a, b=9): return E(x, y, a, b, '#4A3524', 'opacity=".16"')
def pl(x, y, s=1, c='#7DB77A'): return G(P('M-26 0h52l-7 40q-1 8-9 8h-20q-8 0-9-8z', '#D98C64') + ''.join(G(P('M0 0Q-15-26 0-58 15-26 0 0z', c), 0, 2, 1, r) for r in (-44, -16, 14, 42)), x, y, s)
def table(x, y, w, h=70, c=WOOD, t=16): return sh(x, y + h, w * .54) + R(x - w / 2 + 12, y, 12, h, 4, WOOD2) + R(x + w / 2 - 24, y, 12, h, 4, WOOD2) + R(x - w / 2, y - t, w, t + 4, 8, c)
def papers(): return ''

def gate():
    b = R(150, 58, 180, 196, 18, WOOD2) + R(162, 70, 76, 184, 8, '#6FB09E') + R(242, 70, 76, 184, 8, '#6FB09E') + ''.join(R(x, y, 52, 62, 6, '#5AA394') for x in (174, 254) for y in (84, 166)) + C(229, 166, 5, '#F2C35A') + C(251, 166, 5, '#F2C35A')
    b += R(120, 14, 240, 40, 12, '#8E6240') + G(P('M0 26Q-20 10 0-20 20 10 0 26z', '#A9D08E'), 240, 32, .62) + L('M170 34h38M272 34h38', '#F6EBD6', 7)
    b += lantern(96, 104, .42) + lantern(384, 104, .42) + sh(82, 318, 34) + R(58, 256, 48, 60, 8, '#8C6BB0') + G(umbclosed(0, 0, .52, 6), 78, 262) + G(umbclosed(0, 0, .5, -10, '#E8A0AE'), 92, 262)
    b += E(240, 318, 112, 20, '#E9C9A0') + E(240, 316, 96, 14, '#F6E3C2') + pl(410, 268, 1)
    return room('#F7EACB', '#EBD9B2', '#D9B78A', '#C9A373', b)
def classroom():
    b = R(96, 44, 288, 130, 10, WOOD2) + R(106, 54, 268, 110, 5, '#4F7F70') + C(166, 104, 24, '#F2C35A') + R(156, 94, 20, 20, 3, '#4F7F70') + L('M206 104h26', '#F6EBD6', 6) + G(P('M0 42Q-26 18 0-34 26 18 0 42z', '#E8A24E') + L('M0 36V-22', '#B4743A', 4), 268, 102, .7, 40) + L('M302 88l28 30M330 88l-28 30', '#F6B9C4', 6) + R(96, 172, 288, 9, 4, WOOD)
    b += win(24, 60, 48, 84) + win(410, 60, 48, 84)
    for x, c in ((96, '#E58A6B'), (240, '#8C8AF0'), (384, '#7DB77A')):
        b += table(x, 268, 108, 62) + G(mushroom(0, 0, .42, c, True, True), x, 224)
    return room('#F6E8C8', '#E9D6AE', '#D6B081', '#C59C6B', b)
def teahouse():
    b = R(300, 40, 150, 170, 10, WOOD2) + R(309, 49, 64, 152, 3, '#FFFDF2') + R(377, 49, 64, 152, 3, '#FFFDF2') + ''.join(L(f'M{x} 49v152', '#D9B98A', 3) for x in (330, 352, 398, 420)) + ''.join(L(f'M309 {y}h132', '#D9B98A', 3) for y in (86, 124, 162))
    b += R(96, 26, 88, 156, 4, '#FFFBEA') + R(86, 20, 108, 12, 6, WOOD2) + R(86, 178, 108, 12, 6, WOOD2) + G(heron(0, 0, .36), 140, 118)
    b += R(0, 262, W, 98, 0, '#C9D6A0') + ''.join(R(x, 262, 5, 98, 0, '#8FA25C') for x in (0, 158, 317, 475)) + R(0, 256, W, 10, 0, WOOD)
    b += E(92, 326, 48, 16, '#E8A0AE') + E(388, 326, 48, 16, '#8CC5B4') + sh(240, 336, 120, 12) + R(146, 276, 188, 18, 9, '#A9744A') + R(166, 292, 14, 42, 5, '#8E5E38') + R(300, 292, 14, 42, 5, '#8E5E38')
    b += G(teapot(0, 0, .30), 214, 244) + ''.join(G(P('M-16-10H16L11 14H-11z', '#FFFFFF') + E(0, -10, 16, 5, '#D9B35A'), x, 262) for x in (274, 306)) + ''.join(L(f'M{x} 240q-6-9 0-18', '#FFFFFF', 4, 'opacity=".9"') for x in (274, 306)) + lantern(240, 70, .4)
    return room('#F4E7CB', '#E6D3AB', '#C9D6A0', '#B7C77E', b, False)
def library():
    b = ''
    q = T.rnd(3)
    for x0 in (18, 318):
        b += R(x0, 22, 144, 240, 10, WOOD2)
        for r in range(4):
            y = 32 + r * 57; b += R(x0 + 10, y, 124, 48, 3, '#7A5636'); x = x0 + 14
            while x < x0 + 120:
                w = q.choice([10, 12, 14]); h = q.choice([32, 36, 40]); b += R(x, y + 48 - h, w, h, 2, q.choice(['#E58A6B', '#5AA394', '#F2C35A', '#8C8AF0', '#E8A0AE', '#7FA9B9', '#FBEFD6'])); x += w + 2
    b += win(196, 48, 90, 110, 'dusk') + G(L('M-22 0L-34 204M22 0L34 204', WOOD, 9) + ''.join(L(f'M{-23-k*1.4:.0f} {24+k*28}H{23+k*1.4:.0f}', WOOD, 7) for k in range(7)), 330, 62)
    b += sh(238, 330, 92) + E(238, 316, 84, 24, '#8CC5B4') + E(238, 306, 74, 18, '#A5D6C6') + R(206, 262, 58, 12, 3, '#E58A6B') + R(212, 274, 54, 12, 3, '#F2C35A') + R(202, 286, 62, 14, 3, '#5AA394') + sh(120, 336, 22) + R(116, 196, 7, 138, 3, '#8E6240') + P('M92 196L104 150H136L148 196z', '#FFE4A0') + T.glow(120, 184, 80, '#FFE6A8', .5)
    return room('#EFE0C2', '#E0CBA2', '#C99F6E', '#B78B5A', b)
def kitchen():
    b = R(30, 46, 190, 12, 6, WOOD2) + R(30, 104, 190, 12, 6, WOOD2) + ''.join(P(f'M{x} {y}h34q-2 22-17 22t-17-22z', c) for x, y, c in ((44, 24, '#7FA9B9'), (88, 24, '#E8A0AE'), (132, 24, '#8CC5B4'), (176, 24, '#F2C35A'))) + ''.join(R(x, 72, 24, 32, 6, c) + R(x - 2, 66, 28, 9, 4, '#8E6240') for x, c in ((48, '#C9866B'), (84, '#FFF6DC'), (120, '#A9D08E'), (156, '#E8C98A'), (190, '#D9A6C4')))
    b += win(286, 44, 150, 86)
    b += R(14, 196, 452, 18, 8, '#F2E3C6') + R(22, 212, 436, 120, 8, '#8CC5B4') + ''.join(R(x, 226, 92, 92, 8, '#79B4A3') + C(x + 80, 272, 4, '#F2C35A') for x in (34, 136, 252, 354)) + sh(240, 334, 226)
    b += R(286, 182, 116, 16, 6, '#5B5563') + P('M300 118H388V170Q388 186 372 186H316Q300 186 300 170z', '#E0705A') + R(292, 108, 104, 14, 7, '#C95A48') + C(344, 102, 7, '#5B4636') + ''.join(L(f'M{x} 92q-9-12 0-24t0-24', '#FFFFFF', 6, 'opacity=".85"') for x in (324, 346, 368))
    b += P('M58 160h96l-10 38H68z', '#C98F4E') + G(mushroom(0, 0, .3, '#E58A6B', True, False), 82, 150) + G(mushroom(0, 0, .34, '#D9A548', False, False), 114, 146) + G(mushroom(0, 0, .26, '#C9866B', True, False), 138, 154)
    b += L('M230 60v44', '#8E6240', 5) + E(230, 116, 13, 15, '#C98F4E') + L('M254 60v40', '#8E6240', 5) + R(244, 98, 20, 30, 4, '#C98F4E')
    return room('#FBF1DA', '#EFE0BE', '#E3CDB0', '#D3B892', b)
def studio():
    b = win(30, 46, 120, 116) + ''.join(L(d, '#8E6240', 3) for d in ('M176 40Q300 66 460 40',)) + ''.join(G(R(-22, 0, 44, 56, 3, '#FFFDF2') + inn + R(-5, -8, 10, 16, 3, c), x, y, 1, r) for x, y, r, c, inn in (
        (212, 52, -4, '#E58A6B', G(P('M0 20Q-13 8 0-14 13 8 0 20z', '#7DB77A'), 0, 28)), (272, 60, 3, '#5AA394', C(0, 28, 11, '#F2C35A')), (332, 60, -2, '#8C8AF0', P('M-14 40q8-24 14-10t14-10v20z', '#9ED8E6')), (392, 56, 4, '#F2C35A', G(mushroom(0, 0, .16, '#E0705A', True, False), 0, 26)), (440, 48, 6, '#E8A0AE', C(0, 28, 9, '#E8A0AE'))))
    b += sh(250, 330, 88) + L('M250 124L190 330M250 124L310 330M250 150V322', WOOD2, 11) + R(176, 150, 148, 116, 5, '#FFFFFF') + clip('<rect x="182" y="156" width="136" height="104" rx="3"/>', R(182, 156, 136, 104, 0, '#CDE9EF') + E(214, 262, 70, 40, '#A9D08E') + E(296, 266, 60, 40, '#8CC27A') + C(288, 182, 13, '#FFD96A') + G(heron(0, 0, .28), 244, 224)) + R(170, 264, 160, 12, 5, WOOD2)
    b += table(404, 262, 118, 68) + R(366, 214, 26, 34, 5, '#7FA9B9') + ''.join(L(f'M{x} 216L{x2} 176', '#8E6240', 5) + C(x2, 172, 6, c) for x, x2, c in ((372, 362, '#E0705A'), (380, 380, '#5AA394'), (388, 398, '#F2C35A'))) + ''.join(R(x, 226, 16, 21, 4, c) for x, c in ((404, '#E0705A'), (424, '#F2C35A'), (444, '#6FB9E0')))
    b += E(88, 322, 58, 15, '#E8C9C4') + sh(88, 334, 40) + R(62, 270, 52, 14, 7, '#E58A6B') + L('M70 284L62 326M106 284L114 326', WOOD2, 8)
    return room('#F3EBD8', '#E4D6B8', '#D9B78A', '#C9A373', b)
def deck():
    s = grad('#A9DBF0', '#F6F4DC', 0, 0, W, 270) + P('M0 214Q90 150 190 206T480 170V270H0z', '#9CCB88') + P('M0 246Q130 196 260 238T480 214V280H0z', '#7FB873') + G(P('M-40 14a15 15 0 0 1 5-29a21 21 0 0 1 39-6a17 17 0 0 1 23 13a12 12 0 0 1-2 22z', '#FFFFFF'), 112, 62, 1.1) + G(P('M-40 14a15 15 0 0 1 5-29a21 21 0 0 1 39-6a17 17 0 0 1 23 13a12 12 0 0 1-2 22z', '#FFFFFF'), 356, 46, .8)
    s += R(0, 262, W, 98, 0, '#D6B081') + ''.join(L(f'M0 {y}H{W}', '#C59C6B', 3) for y in (284, 310, 336)) + R(0, 194, W, 13, 6, WOOD) + ''.join(R(x, 204, 11, 62, 4, WOOD2) for x in range(14, 480, 46)) + R(0, 258, W, 10, 4, WOOD)
    s += R(18, 0, 16, 266, 5, WOOD2) + R(446, 0, 16, 266, 5, WOOD2) + R(0, 0, W, 18, 0, WOOD)
    s += G(bird(0, 0, .42, '#3AA6C9', '#F2A65A', None, '#4A4A55'), 120, 170) + G(bird(0, 0, .36, '#B98A62'), 364, 174, 1, 0, 1, -1)
    s += L('M250 18v34', '#8E6240', 4) + G(P('M-44 10L0-34 44 10z', '#E0705A') + R(-34, 8, 68, 62, 8, '#F2D3A2') + C(0, 34, 13, '#6B4A2B') + R(-14, 54, 28, 5, 2, '#8E6240'), 250, 80)
    s += sh(240, 338, 62) + L('M240 250L196 334M240 250L284 334M240 250V330', '#5B5563', 9) + G(R(-66, -16, 112, 32, 12, '#5AA394') + R(40, -20, 28, 40, 8, '#4A8A7D') + R(-84, -11, 24, 22, 6, '#F2C35A'), 240, 240, 1, -14)
    return s + pl(420, 276, .9, '#6CAE72')
def greenhouse():
    s = grad('#CDEBF0', '#F4FAE8', 0, 0, W, 262) + E(90, 262, 130, 70, '#B7DBA0') + E(360, 266, 160, 84, '#A5D08E') + R(0, 262, W, 98, 0, '#D9C4A0') + ''.join(L(f'M0 {y}H{W}', '#C9B088', 3) for y in (292, 326)) + ''.join(L(f'M{x} 262v{98}', '#C9B088', 3) for x in range(40, 480, 80))
    s += ''.join(R(x, 0, 9, 262, 0, '#FFFFFF') for x in (0, 116, 235, 354, 471)) + ''.join(R(0, y, W, 8, 0, '#FFFFFF') for y in (0, 84, 170, 256)) + ''.join(L(f'M{x} {y}l28-34', '#FFFFFF', 6, 'opacity=".7"') for x, y in ((24, 60), (150, 140), (268, 58), (390, 150)))
    s += L('M240 0v28', '#8E6240', 4) + G(P('M-34 0h68l-8 26q-2 8-10 8h-32q-8 0-10-8z', '#FFFFFF') + ''.join(L(f'M{x} 4q{dx} 26 {dx*.7:.0f} {h}', '#6CAE72', 5) + C(x + dx * .7, h + 6, 7, '#8CC98A') for x, dx, h in ((-28, -16, 62), (-10, -6, 78), (12, 8, 70), (28, 18, 56))), 240, 30)
    s += table(110, 258, 190, 74, '#E3C79C') + pl(48, 194, 1.0, '#6CAE72') + G(P('M-20 0h40l-6 32q-1 7-8 7h-12q-7 0-8-7z', '#8CC5B4') + L('M0 0V-30', '#6CAE72', 5) + ''.join(C(11 * cos(a * 2 * pi / 6), -38 + 11 * sin(a * 2 * pi / 6), 8, '#F6B3C4') for a in range(6)) + C(0, -38, 7, '#FFD96A'), 112, 203) + G(P('M-20 0h40l-6 32q-1 7-8 7h-12q-7 0-8-7z', '#F2C35A') + ''.join(G(P('M0 0Q-9-18 0-40 9-18 0 0z', '#8FBF6A'), 0, 2, 1, r) for r in (-34, 0, 34)), 168, 203)
    s += sh(372, 338, 92) + P('M300 268H444L428 330Q426 338 416 338H328Q318 338 316 330z', '#B9784B') + R(292, 256, 160, 18, 9, '#CF8F60') + ''.join(G(P('M0 0Q-20-40 0-92 20-40 0 0z', c), 372, 262, h, r) for r, h, c in ((-58, .9, '#5B9A5F'), (-30, 1.15, '#7DB77A'), (0, 1.35, '#6CAE72'), (30, 1.15, '#7DB77A'), (58, .9, '#5B9A5F'))) + ''.join(osman(x, y, .34) for x, y in ((348, 176), (398, 190)))
    s += sh(226, 334, 34) + G(P('M-30-18h56v44q0 8-8 8h-40q-8 0-8-8z', '#6FB9E0') + L('M26-8q30-6 34-30', '#6FB9E0', 9) + L('M-26-18q24-32 48 0', '#4F9AC4', 7), 226, 300)
    return s
def belltower():
    b = ''
    for x in (22, 366):
        b += P(f'M{x} 206V92Q{x} 40 {x+46} 40T{x+92} 92V206z', '#3A4680') + ''.join(C(x + a, b_, 2.3, '#FFF6D8') for a, b_ in ((22, 90), (48, 66), (70, 112), (30, 140), (62, 168))) + L(f'M{x} 206V92Q{x} 40 {x+46} 40T{x+92} 92V206', WOOD2, 11)
    b += C(424, 92, 17, '#FFF1C2') + R(128, 0, 224, 26, 0, WOOD2) + R(222, 20, 36, 26, 8, '#8E6240') + T.glow(240, 130, 140, '#FFE6A8', .5)
    b += P('M240 42Q188 48 182 120 178 168 154 188H326Q302 168 298 120 292 48 240 42z', '#F2C35A') + P('M240 42Q214 48 208 120 204 168 190 188H154Q178 168 182 120 188 48 240 42z', '#E0A93E', x='opacity=".7"') + R(146, 184, 188, 17, 8, '#D99B34') + G(P('M0 34Q-24 14 0-26 24 14 0 34z', '#E0A93E'), 246, 120) + C(240, 208, 15, '#8E6240')
    b += L('M240 220V322', '#E8D3A8', 8) + P('M228 318h24l8 34h-40z', '#E0705A') + R(300, 262, 118, 16, 6, WOOD) + R(300, 278, 118, 16, 6, WOOD2) + R(326, 246, 92, 16, 6, WOOD) + R(352, 230, 66, 16, 6, WOOD2) + sh(92, 338, 50) + G(R(-44, -36, 88, 72, 8, '#C98F4E') + R(-44, -8, 88, 14, 0, '#A87449') + C(0, -1, 7, '#F2C35A'), 92, 300)
    return room('#D8CBB4', '#C6B698', '#B98F63', '#A67C50', b)

ROOMS = {'gate': gate, 'class': classroom, 'tea': teahouse, 'library': library, 'kitchen': kitchen, 'studio': studio, 'deck': deck, 'green': greenhouse, 'bell': belltower}
def ruin(name, k):
    q = T.rnd(40 + k)
    web = G(''.join(L(f'M0 0L{cos(a)*92:.0f} {sin(a)*92:.0f}', '#FFFFFF', 2.4, 'opacity=".75"') for a in (0.02, .4, .8, 1.2, 1.55)) + ''.join(L('M' + 'L'.join(f'{cos(a)*r:.0f} {sin(a)*r:.0f}' for a in (0.02, .4, .8, 1.2, 1.55)), '#FFFFFF', 2, 'opacity=".7"') for r in (26, 50, 74)), 0, 0)
    planks = ''.join(G(R(-w / 2, -13, w, 26, 4, c) + ''.join(C(sx * (w / 2 - 14), 0, 3, '#5B4636') for sx in (-1, 1)) + L(f'M{-w/2+26} -4h{w*.4:.0f}M{-w/2+50} 5h{w*.3:.0f}', '#00000022', 2.4), x, y, 1, r) for x, y, w, r, c in ((q.randint(150, 330), 96, 250, q.randint(-22, -8), '#A98E72'), (q.randint(150, 330), 160, 230, q.randint(8, 24), '#96795E')))
    leaves = ''.join(G(P('M0 12Q-11 4 0-14 11 4 0 12z', q.choice(['#B98A4E', '#A9743E', '#8E9A5A', '#C9A45E'])), q.randint(16, 464), q.randint(292, 350), q.uniform(.8, 1.3), q.randint(0, 180)) for _ in range(17))
    ivy = G(L('M0 0Q26 60 6 116T22 218', '#6E8A5A', 6) + ''.join(G(P('M0 0Q-15-10-10-22-3-28 0-20 3-28 10-22 15-10 0 0z', c), x, y, 1.1, r) for x, y, r, c in ((14, 34, 80, '#7F9C68'), (12, 62, -70, '#8CA874'), (10, 96, 70, '#7F9C68'), (6, 126, -80, '#8CA874'), (14, 160, 84, '#7F9C68'), (20, 196, -60, '#8CA874'))), 452, 0, 1, 0, 1, -1 if k % 2 else 1)
    crack = L('M70 0l12 30-16 22 18 34-10 26', '#6B5A48', 4, 'opacity=".6"') + L('M300 0l-10 24 14 22-8 20', '#6B5A48', 3.4, 'opacity=".5"')
    return f'<g style="filter:grayscale(.62) sepia(.20) brightness(.84) contrast(.80)">{ROOMS[name]()}</g>' + R(0, 0, W, H, 0, '#7E8372', 'opacity=".16"') + crack + web + planks + ivy + leaves + ''.join(C(q.randint(20, 460), q.randint(30, 240), q.uniform(1.5, 3), '#FFFFFF', 'opacity=".5"') for _ in range(16))

def roof(done):
    w, h = 1440, 340
    c = ('#6FAE9C', '#5C9988', '#84C0AE') if done else ('#8A978C', '#77847A', '#9AA79B')
    s = P(f'M40 {h}L210 96Q220 80 240 80H1200Q1220 80 1230 96L1400 {h}z', c[0])
    for r in range(6):
        y = 104 + r * 40
        for k in range(-1, 32):
            x = 60 + k * 46 + (r % 2) * 23; lo = 210 - (y - 96) * .70 + 8; hi = 1230 + (y - 96) * .70 - 8
            if lo < x < hi - 30: s += P(f'M{x} {y}h42v18q0 20-21 20t-21-20z', c[1] if (k + r) % 3 else c[2])
    s += R(190, 66, 1060, 26, 13, '#8E6240' if done else '#7A6A58') + R(20, h - 22, 1400, 22, 11, '#A87449' if done else '#86796A')
    s += G(R(-70, -70, 140, 120, 10, '#F7EACB' if done else '#A9A290') + P('M-96-66L0-140 96-66z', c[1]) + C(0, -8, 34, '#FFFDF2' if done else '#8E8A7C') + (L('M0-8V-28M0-8L14 0', '#6B4A2B', 6) if done else L('M-20-24L20 10', '#6B6A5E', 6)), 720, 122)
    if done: s += G(heron(0, 0, .5), 1050, 10) + R(330, 20, 54, 70, 8, '#C98F6B') + ''.join(C(357 + d, 4 - i * 20, 14 + i * 4, '#FFFFFF', 'opacity=".75"') for i, d in enumerate((0, 10, -4)))
    else: s += R(330, 34, 54, 56, 8, '#97887A') + P('M620 200l60-20 20 50-50 30-40-20z', '#4F5A54') + P('M980 150l50 10 6 44-60 8z', '#4F5A54')
    return w, h + 78, G(s, 0, 78)

def sit():
    """霖蘅坐在窗邊的背影，旁邊一杯茶。"""
    R1, R2, HA = T.ROBE, T.ROBE2, T.HAIR
    s = E(0, 196, 190, 24, '#4A3524', 'opacity=".16"') + E(0, 176, 168, 34, '#E8A0AE') + E(0, 166, 158, 28, '#F2B8C4')
    s += P('M-92-24Q-128 84-152 150-120 182 0 182T152 150Q128 84 92-24 58-62 0-62T-92-24z', R1) + P('M-92-24Q-134 52-140 128-116 146-84 132L-62 30z', R2) + P('M92-24Q134 52 140 128 116 146 84 132L62 30z', R2) + R(-88, 84, 176, 28, 11, '#4F8F86') + P('M-20 84h40l8 60h-56z', '#4F8F86') + P('M-34-64Q0-36 34-64L26-32Q0-16-26-32z', '#F8F4E6')
    s += E(0, -122, 60, 68, HA) + P('M-46-138Q-58 0-30 112-6 140 6 112 10 138 32 108 58 0 48-138z', HA) + C(6, -192, 32, HA) + L('M-48-214L66-172', '#8FA25C', 9) + C(-50, -215, 7, '#B7C77E') + L('M-14-96Q-22 10-10 96M18-96Q28 10 14 96', '#4A4452', 4, 'opacity=".7"')
    s += G(E(0, 34, 40, 9, '#4A3524', 'opacity=".16"') + R(-34, 20, 68, 13, 6, WOOD) + P('M-20-14H20L14 20H-14z', '#FFFFFF') + E(0, -14, 20, 6, '#D9B35A') + L('M-6-28q-7-10 0-20M8-28q-7-10 0-20', '#FFFFFF', 5, 'opacity=".95"'), 196, 152)
    return s

async def main(out):
    from playwright.async_api import async_playwright
    from PIL import Image
    os.makedirs(out, exist_ok=True)
    jobs = []
    for k, n in enumerate(ROOMS):
        jobs.append((n, W, H, ROOMS[n](), 1)); jobs.append((n + '_old', W, H, ruin(n, k), 1))
    for d in (0, 1):
        w, h, s = roof(d); jobs.append(('roof' if d else 'roof_old', w, h, s, .75))
    jobs.append(('sit', 460, 480, G(sit(), 200, 250), 1))
    only = sys.argv[2:]
    async with async_playwright() as pw:
        b = await pw.chromium.launch(); pg = await b.new_page(viewport={'width': 1440, 'height': 480})
        for n, w, h, s, k in jobs:
            if only and n not in only: continue
            await pg.set_viewport_size({'width': w, 'height': h})
            await pg.set_content(f'<body style="margin:0;background:transparent"><svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w} {h}">{s}</svg></body>')
            im = Image.open(io.BytesIO(await pg.screenshot(omit_background=True)))
            if k != 1: im = im.resize((int(w * k), int(h * k)), Image.LANCZOS)
            if n not in ('roof', 'roof_old', 'sit'): im = im.convert('RGB')
            im.save(os.path.join(out, n + '.webp'), quality=82, method=6)
        await b.close()
asyncio.run(main(sys.argv[1]))
