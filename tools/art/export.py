import json,re
from world import *; from critters import F,B,S
def mini(s): return re.sub(r'(\d+\.\d)\d+',r'\1',s)
o={'w':W,'h':H,'seasons':SEASONS,'fix':FIX,'sprites':{k:{'svg':mini(v[0]),'w':v[1],'h':v[2],'ax':v[3],'ay':v[4],'snow':mini(SNOW.get(k,''))} for k,v in SPR.items()},'place':[list(p) for p in PLACE],'critters':{k:mini(v) for d in(F,B,S) for k,v in d.items()}}
p='/home/claude/lifa-android/app/src/main/assets/island.json'; json.dump(o,open(p,'w'),ensure_ascii=False,separators=(',',':'))
import os; print(os.path.getsize(p))
