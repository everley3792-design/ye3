"""把 icons.json 的填色圖示預先畫成一張圖集（icons.webp + icons_sheet.json），App 啟動時只要解一張圖。"""
import json, io
from playwright.sync_api import sync_playwright
from PIL import Image
CELL, PAD, COLS = 176, 6, 10
J = json.load(open('tools/art/icons.json'))
items = [('color', k, v) for k, v in J['color'].items()] + [('tile', k, v) for k, v in J['tile'].items()]
rows = -(-len(items) // COLS)
w, h = COLS * CELL, rows * CELL
s = CELL - 2 * PAD
body = ''.join(f'<svg style="position:absolute;left:{(i%COLS)*CELL+PAD}px;top:{(i//COLS)*CELL+PAD}px;overflow:hidden" width="{s}" height="{s}" viewBox="0 0 48 48">{v}</svg>' for i, (_, _, v) in enumerate(items))
with sync_playwright() as p:
    b = p.chromium.launch(); g = b.new_page(viewport={'width': w, 'height': h})
    g.set_content(f'<body style="margin:0;background:transparent">{body}</body>'); png = g.screenshot(omit_background=True)
im = Image.open(io.BytesIO(png)).convert('RGBA'); assert im.size == (w, h)
im.save('app/src/main/assets/icons.webp', lossless=True, quality=100, method=6)
json.dump({'cell': CELL, 'pad': PAD, 'cols': COLS, 'color': list(J['color']), 'tile': list(J['tile'])}, open('app/src/main/assets/icons_sheet.json', 'w'))
print(im.size, len(items))
