#!/usr/bin/env python3
# 模擬器測試用的小書：一本 EPUB（中英文、圖、目錄、粗斜體）和一份兩頁的 PDF
import sys,zipfile,zlib,struct,os
d=sys.argv[1]; os.makedirs(d,exist_ok=True)
def png(w,h,f):
    raw=b''.join(b'\0'+b''.join(bytes(f(x,y)) for x in range(w)) for y in range(h)); c=lambda t,b: struct.pack('>I',len(b))+t+b+struct.pack('>I',zlib.crc32(t+b))
    return b'\x89PNG\r\n\x1a\n'+c(b'IHDR',struct.pack('>IIBBBBB',w,h,8,2,0,0,0))+c(b'IDAT',zlib.compress(raw))+c(b'IEND',b'')
cover=png(240,340,lambda x,y:(244,190,120) if (x-120)**2+(y-120)**2<4900 else (90+y//4,130,170))
zh='下雨的那天，貓把傘打開，站在門口等人。<b>傘很大</b>，大到不像是給一隻貓用的。牠說：「不是我要用的。」路過的人都笑了，只有一個孩子停下來。'
en='The umbrella was <i>far too large</i> for one person. She reckoned it would rain by four, and it did. Nobody noticed that the lights had gone out, except the cat, who had been counting them.'
z=zipfile.ZipFile(d+'/lifa_test.epub','w'); z.writestr('mimetype','application/epub+zip'); z.writestr('META-INF/container.xml','<container><rootfiles><rootfile full-path="O/c.opf"/></rootfiles></container>')
z.writestr('O/c.opf','<package><metadata><dc:title>貓和傘</dc:title><dc:creator>Everley</dc:creator></metadata><manifest><item id="cv" href="c.png" media-type="image/png" properties="cover-image"/><item id="n" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/><item id="a" href="a.xhtml" media-type="application/xhtml+xml"/><item id="b" href="b.xhtml" media-type="application/xhtml+xml"/></manifest><spine><itemref idref="a"/><itemref idref="b"/></spine></package>')
z.writestr('O/nav.xhtml','<nav epub:type="toc"><ol><li><a href="a.xhtml">第一章　雨</a></li><li><a href="b.xhtml">Chapter Two</a></li></ol></nav>')
z.writestr('O/a.xhtml','<body><h1>第一章　雨</h1><img src="c.png"/>'+''.join(f'<p>{zh}</p>' for _ in range(14))+'</body>'); z.writestr('O/b.xhtml','<body><h2>Chapter Two</h2>'+''.join(f'<p>{en}</p>' for _ in range(16))+'</body>'); z.writestr('O/c.png',cover); z.close()
o=[]; 
def add(s): o.append(s); return len(o)
add('<</Type/Catalog/Pages 2 0 R>>'); add('<</Type/Pages/Kids[3 0 R 5 0 R]/Count 2>>')
for i in (1,2):
    t=f'BT /F1 28 Tf 60 720 Td (Page {i} - The Umbrella Shop) Tj ET 0.9 0.6 0.4 rg 60 400 300 200 re f'
    add(f'<</Type/Page/Parent 2 0 R/MediaBox[0 0 595 842]/Contents {len(o)+2} 0 R/Resources<</Font<</F1 7 0 R>>>>>>'); add(f'<</Length {len(t)}>>stream\n{t}\nendstream')
add('<</Type/Font/Subtype/Type1/BaseFont/Helvetica>>')
b='%PDF-1.4\n'; off=[]
for i,s in enumerate(o): off.append(len(b)); b+=f'{i+1} 0 obj{s}endobj\n'
x=len(b); b+=f'xref\n0 {len(o)+1}\n0000000000 65535 f \n'+''.join(f'{k:010d} 00000 n \n' for k in off)+f'trailer<</Size {len(o)+1}/Root 1 0 R>>\nstartxref\n{x}\n%%EOF'
open(d+'/lifa_test.pdf','w').write(b)
