#!/usr/bin/env python3
"""Deterministic math/physics practice. Every reference value is computed, not guessed."""
from fractions import Fraction as F
from pathlib import Path
import random
rng=random.Random(20261230)
rows=[]
def add(qid,lesson,level,track,q,g,r):
    fields=[qid,lesson,level,track,q,g,r]
    assert all(fields) and all('|' not in x and '\n' not in x for x in fields)
    rows.append('|'.join(fields))
def fmt(x):
    x=F(x)
    return str(x.numerator) if x.denominator==1 else f"{x.numerator}/{x.denominator}"
# Four different operations, not one repeated format.
ops=[("+",lambda a,b:a+b,"通分後相加"),("−",lambda a,b:a-b,"先將減法改成加上相反數，再通分"),("×",lambda a,b:a*b,"先約分再乘"),("÷",lambda a,b:a/b,"乘以非零除數的倒數")]
seen=set()
for i in range(24):
    symbol,fn,rule=ops[i%4]
    while True:
        a=F(rng.choice([-7,-5,-3,2,4,5]),rng.randint(2,9))
        b=F(rng.choice([-7,-4,-2,1,3,5]),rng.randint(2,9))
        expr=f"({fmt(a)}) {symbol} ({fmt(b)})"
        if expr not in seen:seen.add(expr);break
    value=fn(a,b)
    add(f"auto-frac-{i+1:02}", "math-25", "L2" if i%3 else "L4", "MATH",
        f"計算 {expr}；寫出運算依據與最簡分數。",
        f"{rule}，結果 {fmt(value)}。注意負號的位置。",
        "運算順序正確；符號正確；最後化為最簡分數。")
# Quadratic extrema with different vertex positions, opening directions and ranges.
for i in range(18):
    a=rng.choice([-3,-2,-1,1,2,3]); h=rng.randint(-4,4); k=rng.randint(-7,9)
    mode=i%3
    if mode==0:lo,hi=h-rng.randint(1,3),h+rng.randint(1,4)
    elif mode==1:lo,hi=h+rng.randint(1,3),h+rng.randint(4,6)
    else:lo,hi=h-rng.randint(4,6),h-rng.randint(1,3)
    pts=[lo,hi]+([h] if lo<=h<=hi else [])
    f=lambda x:a*(x-h)**2+k
    vv=[(x,f(x)) for x in pts]; mn=min(v for _,v in vv);mx=max(v for _,v in vv)
    assert mn<=mx
    add(f"auto-quad-{i+1:02}","math-26","L5","MATH",
        f"f(x)={a}(x-({h}))²+({k})，限制 x∈[{lo},{hi}]。求最大與最小，列出候選點。",
        ("頂點在區間內。" if lo<=h<=hi else "頂點不在區間內。")+"；".join(f"f({x})={v}" for x,v in vv)+f"；最大 {mx}，最小 {mn}。",
        "檢查頂點是否有效；兩端點都代入；比較函數值。")
# Static and kinetic friction, clearly stating model assumptions.
for i in range(16):
    m=rng.randint(2,8);mu=F(rng.randint(2,5),10);g=10
    static=mu*m*g
    if i%2==0:
        push=static*F(rng.randint(2,8),10)
        q=f"質量 {m} kg 的物體原本靜止於水平面，取 g=10 m/s²，μs={fmt(mu)}，向右水平推 {fmt(push)} N。求實際摩擦力與加速度。"
        guide=f"N={m*g} N、靜摩擦上限 {fmt(static)} N；推力未達上限，摩擦向左 {fmt(push)} N，a=0 m/s²。"
    else:
        fk=F(rng.randint(2,8));push=fk+F(rng.randint(2,10));a=(push-fk)/m
        q=f"質量 {m} kg 的物體已向右滑動，水平推力向右 {fmt(push)} N，動摩擦向左 {fmt(fk)} N。求合力與加速度。"
        guide=f"合力向右 {fmt(push-fk)} N；a=Fnet/m={fmt(a)} m/s²，向右。"
    add(f"auto-force-{i+1:02}","science-20","L5","SCIENCE",q,guide,"先判斷靜止或滑動；合力含方向；加速度單位正確。")
# One-dimensional segments; use signed movement, distance and average separately.
for i in range(18):
    v1=rng.randint(2,9);v2=rng.choice([-1,-2,-3,-4,-5,0,1,2,3]);t1=rng.randint(2,8);t2=rng.randint(2,8)
    dis=v1*t1+v2*t2; distance=abs(v1)*t1+abs(v2)*t2; t=t1+t2
    add(f"auto-motion-{i+1:02}","science-21","L5","SCIENCE",
        f"向東為正。前 {t1} 秒速度 +{v1} m/s，後 {t2} 秒速度 {v2:+d} m/s（兩段速度各自固定）。求位移、總路程、平均速度與平均速率。",
        f"位移 {dis} m；路程 {distance} m；平均速度 {fmt(F(dis,t))} m/s；平均速率 {fmt(F(distance,t))} m/s。",
        "速度符號用在位移；路程取絕對大小；分母為總時間；單位完整。")
assert len(rows)==76 and len({r.split('|')[0] for r in rows})==len(rows)
seen_q=set()
rows=[r for r in rows if not (r.split("|")[4] in seen_q or seen_q.add(r.split("|")[4]))]
assert len({r.split("|")[4] for r in rows})==len(rows)
Path("app/src/main/assets/academy/open_bridge.txt").write_text("# generated and exact-checked; use as variable practice\n"+"\n".join(rows)+"\n",encoding="utf-8")
print(f"{len(rows)} deterministic practice variants with computed solutions")
