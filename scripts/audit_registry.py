#!/usr/bin/env python3
"""Static registry coverage. Does not claim that an Android UI flow executed."""
import pathlib,re,collections,sys
root=pathlib.Path(__file__).resolve().parents[1]
src=root/'app/src/main/java/app/everley/lifaos/ui/navigation'
r=(src/'AppRegistry.kt').read_text()
h=(src/'Routes.kt').read_text()
nodes=re.findall(r'AppDef\("([^"]+)",\s*"([^"]+)",\s*"[^"]+",\s*"[^"]+",\s*"([^"]+)"',r)
hubs=re.findall(r'HubDef\("([^"]+)",\s*"([^"]+)"',h)
visible={a:b for a,b in hubs if a!='outer'}
ids=[a for a,_,_ in nodes];assert len(ids)==len(set(ids)), 'Duplicate route ID'
assert len(visible)==8, 'Eight launcher folders expected'
assert all(any(k==g for _,_,k in nodes) for g in visible),'Empty launcher folder'
assert all(g in visible or g in ('outer','settings') for _,_,g in nodes),'Unknown hub'
for match in re.finditer(r'AppDef\("([^"]+)"[^\n]+suite\s*=\s*"([^"]+)"',r):
 assert match.group(2) in ids, f'No suite lead: {match.groups()}'
moved=re.search(r'val moved = mapOf\(([^)]*)\)',r)
if moved:
 for origin,target in re.findall(r'"([^"]+)"\s*to\s*"([^"]+)"',moved.group(1)):
  assert target in ids, f'Dangling legacy alias {origin}'
print(f'Validated {len(nodes)} unique AppRegistry entries and {len(visible)} launcher folders. Static registration only.')
if '--markdown' in sys.argv:
 print('\n| Folder | Route | Entry | Actual device workflow |\n|---|---|---|---|')
 for id,label,hub in nodes:
  print(f'| {visible.get(hub,hub)} | `{id}` | {label} | Pending interactive verification |')
