import pathlib
root = pathlib.Path(__file__).parent
src = root / 'src'
css = (src / 'style.css').read_text(encoding='utf-8') + '\n' + (src / 'flat.css').read_text(encoding='utf-8') + '\n' + (src / 'rpg.css').read_text(encoding='utf-8')
js = '\n'.join((src / f).read_text(encoding='utf-8') for f in ['data.js', 'data_rpg.js', 'content_v6.js', 'persist.js', 'core.js', 'motion.js', 'views_home.js', 'views_manifest.js', 'views_shop.js', 'views_life.js', 'views_self.js', 'rpg_core.js', 'views_rpg.js', 'depth.js', 'links.js', 'hubs.js', 'guide.js', 'notify.js', 'app.js', 'android.js'])
fredoka = 'https://fonts.googleapis.com/css2?family=Fredoka:wght@500;600;700&display=swap'
noto = 'https://fonts.googleapis.com/css2?family=Noto+Sans+TC:wght@500;700;900&display=swap'

def pine(x, y, s=1.0, c='#3FA84B'):
    return (f'<g transform="translate({x} {y}) scale({s})"><rect x="-7" y="0" width="14" height="40" rx="5" style="fill:#A8703D"/>'
            f'<path d="M0 -92 L44 -22 H-44Z" style="fill:{c}"/><path d="M0 -62 L54 14 H-54Z" style="fill:{c};filter:brightness(.92)"/></g>')
def bush(x, y, s=1.0):
    return f'<g transform="translate({x} {y}) scale({s})"><circle cx="-18" cy="0" r="20" style="fill:#4FB04E"/><circle cx="8" cy="-8" r="26" style="fill:#5CC24E"/><circle cx="30" cy="2" r="18" style="fill:#4FB04E"/></g>'
def flower(x, y, c):
    return (f'<g transform="translate({x} {y})">' + ''.join(f'<circle cx="{dx}" cy="{dy}" r="7" style="fill:{c}"/>' for dx, dy in [(0,-8),(8,0),(0,8),(-8,0)]) + '<circle r="5" style="fill:#FFD93D"/></g>')
stars = ''.join(f'<circle class="star-dot" cx="{x}" cy="{y}" r="{r}" style="fill:#FFF6C8;animation-delay:{d}s"/>' for x, y, r, d in
                [(120,80,3,0),(320,160,2,1),(520,60,3,.5),(760,120,2,1.6),(980,70,3,.8),(1180,190,2,2),(1420,90,3,.3),(1520,220,2,1.2),(240,300,2,2.2),(1320,320,2,.7)])
def cloud(x, y, k, cls):
    return f'<g class="cloud {cls}" style="fill:#fff"><g transform="translate({x} {y}) scale({k})"><rect x="-70" y="0" width="140" height="44" rx="22"/><circle cx="-18" cy="2" r="30"/><circle cx="26" cy="6" r="22"/></g></g>'
island = f"""<svg class="island" viewBox="0 0 1600 1000" preserveAspectRatio="xMidYMid slice" aria-hidden="true">
<rect width="1600" height="1000" style="fill:var(--sky-1)"/>
<circle cx="1330" cy="170" r="250" style="fill:var(--sky-2)" opacity=".55"/><circle cx="1330" cy="170" r="160" style="fill:var(--sky-2)" opacity=".8"/>{stars}
<g class="sunr"><circle class="sunb" cx="1330" cy="170" r="76" style="fill:#FFD43B"/></g>
{cloud(260, 210, 1.3, 'c1')}{cloud(980, 130, 1.0, 'c2')}{cloud(620, 320, .8, 'c3')}
<g class="bird b1"><path d="M0 0q16 -22 32 0q16 -22 32 0" style="fill:none;stroke:#4A4468;stroke-width:5;stroke-linecap:round"/></g>
<g class="bird b2"><path d="M0 0q12 -16 24 0q12 -16 24 0" style="fill:none;stroke:#4A4468;stroke-width:4;stroke-linecap:round"/></g>
<rect y="520" width="1600" height="480" style="fill:var(--sea-1)"/>
<path class="wave" d="M-80 580 Q 20 548 120 580 T 320 580 T 520 580 T 720 580 T 920 580 T 1120 580 T 1320 580 T 1520 580 T 1720 580 V 640 H -80Z" style="fill:var(--sea-2)" opacity=".55"/>
<path class="wave w2" d="M-80 650 Q 20 618 120 650 T 320 650 T 520 650 T 720 650 T 920 650 T 1120 650 T 1320 650 T 1520 650 T 1720 650 V 720 H -80Z" style="fill:#fff" opacity=".18"/>
<g class="boat"><path d="M1140 600 h110 l-18 30 h-74z" style="fill:#FF7366"/><rect x="1192" y="540" width="6" height="60" style="fill:#7A5A3A"/><path d="M1198 546 L1198 596 L1244 596Z" style="fill:#fff"/><path d="M1192 552 L1192 596 L1156 596Z" style="fill:#FFD93D"/></g>
<ellipse cx="800" cy="930" rx="980" ry="320" style="fill:var(--sand)"/>
<ellipse cx="800" cy="990" rx="860" ry="300" style="fill:var(--grass)"/>
<path d="M-40 1000 Q 260 760 560 840 T 1060 800 T 1640 900 V1000Z" style="fill:var(--grass-2)"/>
{bush(130, 900, 1.1)}{bush(1480, 910, 1.2)}{bush(700, 980, .8)}
{pine(220, 840, 1.2)}{pine(380, 900, .85, '#4FB04E')}{pine(1390, 830, 1.25)}{pine(1240, 910, .9, '#4FB04E')}
{flower(300, 960, '#FF93B0')}{flower(470, 975, '#FFFFFF')}{flower(1100, 975, '#FF93B0')}{flower(1540, 960, '#8189FF')}{flower(610, 990, '#FFFFFF')}{flower(960, 985, '#FF93B0')}
</svg>"""

html = f'''<!doctype html>
<html lang="zh-Hant-TW">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">
<meta name="theme-color" content="#3CC7B5">
<title>Lifa OS</title>
<meta name="description" content="Lifa OS：假設法則個人生活管理與現實覆寫系統（島嶼手機版 Stage 1 互動原型）">
<link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link rel="stylesheet" href="{fredoka}">
<link rel="stylesheet" href="{noto}">
<style>
{css}
</style>
</head>
<body>
<div class="stage">
  {island}
  <div class="phone">
    <div class="screen" id="phone">
      <div class="bgs" aria-hidden="true"><i class="sh c s1"><b></b></i><i class="sh c s2"><b></b></i><i class="sh q s3"><b></b></i><i class="sh c s4"><b></b></i><i class="sh t s5"><b></b></i><i class="sh r s6"><b></b></i></div>
      <div class="edge" id="edge" aria-hidden="true"></div>
      <header class="topbar" id="topbar"></header>
      <main class="main" id="main" tabindex="-1"></main>
      <nav class="guide" id="nav" aria-label="按鍵指引"></nav>
      <div class="banners" id="banners" aria-live="polite"></div>
      <div class="dlg-layer" id="dlg"></div>
    </div>
  </div>
</div>
<script>
{js}
</script>
</body>
</html>
'''
out = root / 'Lifa-OS.html'
out.write_text(html, encoding='utf-8')
print(out, len(html))
