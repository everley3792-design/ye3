# 重做環境音：柔和的雨（三層：遠雨、屋簷、葉子）、把鳥和蟲調低調軟、其他太尖的削掉高頻；補齊 index
import numpy as np, subprocess, json, glob, os
from scipy.signal import butter, sosfilt, resample_poly
S='/home/claude/lifa-android/app/src/main/assets/snd/'; R=32000; PRE=3200; POST=6400; rng=np.random.default_rng(7)
def load(n): return np.frombuffer(subprocess.run(['ffmpeg','-v','error','-i',S+n+'.ogg','-f','f32le','-ac','2','-ar',str(R),'-'],capture_output=True,check=True).stdout,np.float32).reshape(-1,2).astype(float)
def save(n,x,q=1):
    x=np.clip(x,-1,1); p=subprocess.run(['ffmpeg','-v','error','-y','-f','f32le','-ar',str(R),'-ac',str(x.shape[1]),'-i','-','-map_metadata','-1','-c:a','libvorbis','-q:a',str(q),S+n+'.ogg'],input=x.astype(np.float32).tobytes(),check=True)
def shape(n,f):  # 頻域濾波，天生就是循環的
    X=np.fft.rfft(rng.standard_normal(n)); fr=np.fft.rfftfreq(n,1/R); y=np.fft.irfft(X*f(fr),n); return y/np.sqrt((y**2).mean())
def lp(fr,c,o): return 1/np.sqrt(1+(fr/c)**(2*o))
def hp(fr,c,o): return 1-lp(fr,c,o) if False else 1/np.sqrt(1+(c/np.maximum(fr,1e-3))**(2*o))
def slow(n,k,d): # 慢慢起伏，頭尾相接
    t=np.arange(n)/n*2*np.pi; return 1+d*sum(np.sin(t*(i+1)+rng.uniform(0,6.28))/(i+1) for i in range(k))/1.5
def drops(n,rate,lo,hi,dec,amp,air):  # 每一滴：低低圓圓的「咚」加一點點空氣，起音十毫秒，不會刺
    out=np.zeros((n,2))
    for _ in range(int(rate*n/R)):
        f=rng.uniform(lo,hi); L=int(R*dec*rng.uniform(.8,1.6)); t=np.arange(L)/R
        a=1-np.exp(-t/0.0025); a*=np.exp(-t/(dec*.28)); tone=np.sin(2*np.pi*(f*t+ -f*.9*t*t))
        w=rng.standard_normal(L); w=sosfilt(butter(2,[300,1500],'band',fs=R,output='sos'),w); g=amp*rng.uniform(.25,1)**1.6
        d=(tone*(1-air)+w*air*1.6)*a*g; pan=rng.uniform(.2,.8); i=(rng.integers(0,n)+np.arange(L))%n
        np.add.at(out[:,0],i,d*np.sqrt(1-pan)); np.add.at(out[:,1],i,d*np.sqrt(pan))
    return out
def wrap(x): n=len(x); i=(np.arange(PRE+n+POST)-PRE)%n; return x[i]
def rms(x): return np.sqrt((x**2).mean())
def rain():
    n=R*18; f=lambda fr: hp(fr,90,1)*lp(fr,520,.9)*lp(fr,2600,2)
    bed=np.stack([shape(n,f),shape(n,f)],1)*slow(n,3,.12)[:,None]*0.030
    near=np.stack([shape(n,lambda fr: hp(fr,500,1)*lp(fr,1500,1.6)) for _ in 'lr'],1)*slow(n,5,.2)[:,None]*0.008
    return bed+near+drops(n,16,260,620,.09,.030,.6)+drops(n,2.2,170,330,.16,.05,.25)
ix=json.load(open(S+'index.json')); L=ix['loops']
x=rain(); save('a_rain',wrap(x)); L['a_rain']={'pre':PRE,'len':len(x),'sr':R}
def soften(x,cut,order=2,gain=1.0): # 零相位低通（頻域）
    n=len(x); X=np.fft.rfft(x,axis=0); fr=np.fft.rfftfreq(n,1/R); return np.fft.irfft(X*lp(fr,cut,order)[:,None],n,axis=0)*gain
def lower(n,up,down): # 整段降調：變慢變低
    x=load(n); body=x[PRE:len(x)-POST]; y=np.stack([resample_poly(np.concatenate([body[:,c]]*3),up,down) for c in (0,1)],1); m=len(y)//3; return y[m:2*m]
for n,(u,d),cut,g in [('a_birds',(3,2),2600,.8),('a_crickets',(8,5),2700,.7)]:
    b=lower(n,u,d); b=soften(b,cut,2,1)*g; save(n,wrap(b)); L[n]={'pre':PRE,'len':len(b),'sr':R}
for n,cut in [('a_studio',1900),('a_haven',2600),('a_wind',1800),('a_market',2600)]:
    x=load(n); b=x[PRE:len(x)-POST]; r=rms(b); b=soften(b,cut); b*=min(1.3,r/rms(b)); save(n,wrap(b)); L[n]={'pre':PRE,'len':len(b),'sr':R}
# 一次性的音效：太尖的削一點，大小聲不變
for f in sorted(glob.glob(S+'*.ogg')):
    n=os.path.basename(f)[:-4]
    if n[:2] in ('a_','m_'): continue
    x=load(n)[:,:1]; X=np.abs(np.fft.rfft(x[:,0]))**2; fr=np.fft.rfftfreq(len(x),1/R); hi=X[fr>2500].sum()/X.sum()
    if hi>0.25:
        y=soften(np.pad(x,((0,2000),(0,0))),2800,1)[:len(x)]; y*=min(1.25,rms(x)/max(rms(y),1e-6)); k=min(96,len(y)); y[:k]*=np.linspace(0,1,k)[:,None]; save(n,y,3)
for f in glob.glob(S+'m_*.ogg'):
    n=os.path.basename(f)[:-4]
    if n not in L: L[n]={'pre':PRE,'len':len(load(n))-PRE-POST,'sr':R}
json.dump(ix,open(S+'index.json','w'),separators=(',',':')); print(len(L),{k:v['len']/R for k,v in L.items() if k[0]=='a'})
