"""小工具挑選畫面的預覽要用的小圖：從圖示圖集剪下來，放進 res/drawable-nodpi。"""
import json
from PIL import Image, ImageDraw
S = json.load(open('app/src/main/assets/icons_sheet.json')); im = Image.open('app/src/main/assets/icons.webp').convert('RGBA')
def cut(name, px):
    i = S['color'].index(name); c, p = S['cell'], S['pad']; x, y = (i % S['cols']) * c, (i // S['cols']) * c
    return im.crop((x + p, y + p, x + c - p, y + c - p)).resize((px, px), Image.LANCZOS)
OUT = 'app/src/main/res/drawable-nodpi/'
for n, px in (('flag', 72), ('paw', 72), ('bells', 60), ('star', 60)): cut(n, px).save(f'{OUT}pv_{n}.webp', quality=92, method=6)
k = 4; px = 186; f = Image.new('RGBA', (px * k, px * k), (0, 0, 0, 0)); d = ImageDraw.Draw(f)
d.ellipse((0, 0, px * k - 1, px * k - 1), fill=(255, 255, 255, 255)); m = int(px * k * 0.045)
d.ellipse((m, m, px * k - 1 - m, px * k - 1 - m), fill=(185, 224, 219, 255)); f = f.resize((px, px), Image.LANCZOS)
fan = cut('fan', int(px * 0.66)); f.alpha_composite(fan, (int(px * 0.17), int(px * 0.17))); f.save(OUT + 'pv_her.webp', quality=92, method=6)
