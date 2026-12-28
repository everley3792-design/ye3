# mkdict.py：ECDICT + CC-CEDICT → assets/dict/en.bin、zh.bin（一塊一塊壓縮，開頭是索引）
import csv,json,re,struct,zlib,sys
from opencc import OpenCC
O='/home/claude/lifa-android/app/src/main/assets/dict/'
import os; os.makedirs(O,exist_ok=True)
cc=OpenCC('s2twp')
def pack(rows,out,size=60000):
    rows.sort(key=lambda r:r[0].encode('utf-8')); blocks=[];idx=[];cur=[];n=0;first=None
    def flush():
        nonlocal cur,n,first
        if not cur: return
        c=zlib.compressobj(9,zlib.DEFLATED,-15,9); d=c.compress('\n'.join(cur).encode('utf-8'))+c.flush(); idx.append((first,len(d))); blocks.append(d); cur=[];n=0;first=None
    last=None
    for r in rows:
        if n>size and r[0]!=last: flush()
        if first is None: first=r[0]
        s='\t'.join(r); cur.append(s); n+=len(s.encode('utf-8')); last=r[0]
    flush()
    h=zlib.compress('\n'.join(f'{k}\t{l}' for k,l in idx).encode('utf-8'),9)
    with open(O+out,'wb') as f: f.write(struct.pack('>4sII',b'LDIC',len(h),len(rows))); f.write(h); [f.write(b) for b in blocks]
    print(out,len(rows),len(blocks),os.path.getsize(O+out))
PH=str.maketrans({'ә':'ə',':':'ː',',':'ˌ',"'":'ˈ','g':'ɡ','є':'ɛ'})
def ph(s):
    s=s.strip()
    if not s or re.search('[\u4e00-\u9fff;]',s): return ''
    return s.translate(PH)
BAD=re.compile(r'[\t\r]')
rows=[];seen=set();buf=[]
src=list(csv.DictReader(open('/home/claude/skywind3000/ecdict/ecdict.csv',encoding='utf-8')))
zhs=[]
for r in src:
    zhs.append(BAD.sub(' ',r['translation'].replace('\\r','').replace('\n','\\n')))
SEP='\n'
conv=[]
step=20000
for i in range(0,len(zhs),step): 
    c=cc.convert(SEP.join(zhs[i:i+step])).split(SEP); assert len(c)==len(zhs[i:i+step]); conv+=c
FIX=[('〔','〔')]
for r,z in zip(src,conv):
    w=BAD.sub(' ',r['word']).strip()
    if not w or not z.strip(): continue
    z=re.sub(r'^(\\n)+|(\\n)+$','',re.sub(r' *\\n *',r'\\n',z).strip()).strip()
    f=r['frq'] if r['frq'] not in('','0') else r['bnc']; f='' if f in('','0') else f
    d=''
    if (r['tag'] or f) and r['definition']: d='\\n'.join(r['definition'].replace('\n','\\n').split('\\n')[:5]); d=BAD.sub(' ',d)
    rows.append([w.lower(), '' if w==w.lower() else w, ph(BAD.sub(' ',r['phonetic'])), z, r['tag'].strip(), f, r['exchange'].strip(), ('o' if r['oxford']=='1' else '')+(r['collins'] or ''), d])
for i in range(len(rows)):
    while rows[i][-1]=='' and len(rows[i])>4: rows[i].pop()
pack(rows,'en.bin')
# 中→英
T={'a':'āáǎàa','e':'ēéěèe','i':'īíǐìi','o':'ōóǒòo','u':'ūúǔùu','ü':'ǖǘǚǜü'}
def tone(p):
    out=[]
    for s in p.split():
        m=re.fullmatch(r'([A-Za-z:üÜ]+)([1-5])',s)
        if not m: out.append(s); continue
        b=m[1].replace('u:','ü').replace('U:','Ü').replace('v','ü'); t=int(m[2])-1; lo=b.lower()
        k=lo.find('a'); k=k if k>=0 else lo.find('e'); k=k if k>=0 else lo.find('ou')
        if k<0:
            v=[i for i,ch in enumerate(lo) if ch in 'iouü']; k=v[-1] if v else -1
        if k>=0 and t<4:
            ch=T[lo[k]][t]; b=b[:k]+(ch.upper() if b[k].isupper() else ch)+b[k+1:]
        out.append(b)
    return ' '.join(out)
rows=[]
for e in json.load(open(S:='/tmp/claude-0/s/536595874147/scratchpad/ced/package/cedict.json')):
    en=[x for x in e['english'] if x.strip()]
    en=[re.sub(r'\[([a-zA-Z0-9: ,·]+)\]',lambda m:'['+tone(m[1])+']',x).replace('\t',' ') for x in en]
    en=[re.sub(r'([\u3400-\u9fff]+)\|([\u3400-\u9fff]+)',r'\1',x) for x in en]
    if en: rows.append([e['traditional'],tone(e['pinyin']),'\\n'.join(en)])
pack(rows,'zh.bin',40000)
