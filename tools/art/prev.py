import sys,re,json
from world import *
from playwright.sync_api import sync_playwright
def tok(s,m): return re.sub(r'\$([a-z]+[0-9]?)',lambda k:m.get(k.group(1),'#f0f'),s)
def scene(season,night=False):
    m={**SEASONS[season],**FIX,'lamp':'#FFF6D8'}
    if night: m.update(win='#FFE08A',win2='#FFF3C4',lamp='#FFE36E')
    o=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}"><rect width="{W}" height="{H}" fill="#BDEBF7"/><rect y="196" width="{W}" height="230" fill="#7FD6DC"/>'
    o+=tok(SPR['ground'][0],m)+f'<path d="M-60 962Q180 940 420 960T900 954T1380 962T1860 952T2470 942V1040H-60z" fill="#7FD6DC"/>'
    for n,x,y,_ in sorted(PLACE,key=lambda p:p[2]):
        a,w,h,ax,ay=SPR[n]; a=a+(SNOW.get(n,'') if season=='winter' else ''); o+=f'<g transform="translate({x-ax} {y-ay})">{tok(a,m)}</g>'
    return o+'</svg>'
if __name__=='__main__':
    ss=sys.argv[1:] or ['winter']
    with sync_playwright() as p:
        b=p.chromium.launch(); pg=b.new_page(viewport={'width':W,'height':H})
        for s in ss:
            pg.set_content('<body style="margin:0">'+scene(s)); pg.screenshot(path=f'w_{s}.png')
