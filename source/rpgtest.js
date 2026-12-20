const {chromium}=require('playwright');
const W=+process.argv[2]||390;
(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:W,height:844}});
const errs=[];p.on('pageerror',e=>errs.push('PE '+e.message));p.on('console',m=>{if(m.type()==='error'&&!/ERR_TUNNEL|Failed to load/.test(m.text()))errs.push('CE '+m.text())});
await p.goto('file://' + require('path').resolve(__dirname, 'Lifa-OS.html'));await p.waitForTimeout(1800);
await p.evaluate(()=>{ try{closeOverlay&&document.querySelectorAll('.overlay').forEach(o=>o.remove())}catch(e){} });
const ids=['guild','pass','boss','skills','craft','expedition','mailbox','bounty','fortune','chronicle','stamps','titles','genesis','settings','shop','gacha','pockets'];
for(const id of ids){
  await p.evaluate(i=>{document.querySelectorAll('.overlay,.dlg,.sheet').forEach(o=>o.remove());openApp(i)},id);await p.waitForTimeout(700);
  const r=await p.evaluate(()=>{const m=document.querySelector('#main');let bad=[];m.querySelectorAll('*').forEach(e=>{if(e.closest('.hero,svg,.pager,.chips.scroll,.npc-row,.fcards'))return;const r=e.getBoundingClientRect();if(r.width&&r.right>document.querySelector('#phone').getBoundingClientRect().right+1)bad.push(e.className+':'+Math.round(r.right))});return {sw:m.scrollWidth,cw:m.clientWidth,bad:bad.slice(0,3)}});
  console.log(id,r.sw>r.cw+1?'OVERFLOW':'ok',r.bad.join('|'));
  if(['guild','pass','boss','skills','craft','mailbox','bounty','fortune','genesis'].includes(id)) await p.screenshot({path:`shots/r_${id}_${W}.png`});
}
// guild tiers
for(const k of ['fate','daily','weekly','monthly','seasonal','yearly','main','low']){
  await p.evaluate(k=>{openApp('guild');UI.questTier=k;render()},k);await p.waitForTimeout(250);
  const sw=await p.evaluate(()=>{const m=document.querySelector('#main');return m.scrollWidth>m.clientWidth+1});console.log('tier',k,sw?'OVERFLOW':'ok');
}
await p.screenshot({path:`shots/r_tier_${W}.png`});
const R=await p.evaluate(async()=>{const o={};
 // quest done -> stamp + chest
 const q=S.quests.find(x=>x.tier==='daily'&&x.status==='todo');A.questDone({dataset:{id:q.id}});await new Promise(r=>setTimeout(r,400));
 o.stamp=S.tierState.stamped;o.chest=S.tierState.chestState;o.passExp=S.seasonPass.exp;
 document.querySelectorAll('.overlay,.sheet').forEach(x=>x.remove());
 if(S.tierState.chestState==='ready'){A.chestOpen();await new Promise(r=>setTimeout(r,200));const b=document.querySelector('[data-a=chestPick]');if(b){A.chestPick(b);} o.chest2=S.tierState.chestState}
 document.querySelectorAll('.overlay,.sheet').forEach(x=>x.remove());
 // boss
 const bs=targetBoss();const hp0=bs.hp;onFocus(10,'test');o.bossDmg=hp0-targetBoss().hp;
 // craft
 const r0=S.craftingRecipes[0];r0.inputs.forEach(i=>grantFragment(i.fragmentId,i.qty));A.craft({dataset:{id:r0.id}});o.crafted=S.stats.crafted;
 document.querySelectorAll('.overlay,.sheet').forEach(x=>x.remove());
 // pass claim
 S.seasonPass.exp=500;const L=S.seasonPass.levels[0];const pc0=S.seasonPass.claimed.length;A.passClaim({dataset:{id:L.id}});o.passClaim=S.seasonPass.claimed.length-pc0;
 document.querySelectorAll('.overlay,.sheet').forEach(x=>x.remove());
 // expedition
 const ex=S.expeditions[0];A.expGo({dataset:{id:ex.id,k:'tulpa:'+S.tulpas[0].id}});o.run=!!ex.run;ex.run.endAt=new Date(Date.now()-1000).toISOString();rpgTick(Date.now());o.ready=ex.run&&ex.run.state;
 A.expClaim({dataset:{id:ex.id}});o.expDone=S.stats.expeditionsDone;o.letters=S.mailbox.letters.length;
 document.querySelectorAll('.overlay,.sheet,.dlg').forEach(x=>x.remove());
 // mail
 const l=S.mailbox.letters.find(x=>!x.read);if(l){A.mailOpen({dataset:{id:l.id}});o.mailRead=S.stats.mailRead}
 document.querySelectorAll('.overlay,.sheet').forEach(x=>x.remove());
 // wheel/omikuji/chronicle
 A.omikuji();o.omi=S.stats.fortuneDraws;document.querySelectorAll('.overlay').forEach(x=>x.remove());
 openApp('fortune');await new Promise(r=>setTimeout(r,300));A.wheelSpin({dataset:{id:S.fortuneWheel.wheels[0].id}});await new Promise(r=>setTimeout(r,4800));o.wheel=S.stats.wheelSpins;
 document.querySelectorAll('.overlay,.sheet,.dlg').forEach(x=>x.remove());
 UI.chronKind='week';A.chronGen();o.chron=S.chronicles.length;
 return o});
console.log(JSON.stringify(R));
// bounty
const B=await p.evaluate(async()=>{const b=S.guildBounties.find(x=>x.commissionId);const tx0=S.transactions.length;A.bountyAccept({dataset:{id:b.id}});await new Promise(r=>setTimeout(r,1800));const st1=b.status;A.bountySeal({dataset:{id:b.id}});await new Promise(r=>setTimeout(r,2000));return {st1,st:b.status,tx:S.transactions.length-tx0,sealed:S.stats.bountiesSealed}});
console.log('bounty',JSON.stringify(B));
// boss defeat
const D=await p.evaluate(async()=>{document.querySelectorAll('.overlay,.sheet,.dlg').forEach(x=>x.remove());const bs=targetBoss();onFocus(999,'test');await new Promise(r=>setTimeout(r,2200));return {st:bs.status,n:S.stats.bossesDefeated,chest:!!document.querySelector('.overlay .chest')}});
console.log('boss',JSON.stringify(D));await p.screenshot({path:`shots/r_bossdead_${W}.png`});
// CRUD forms
const keys=['fate','boss','skill','fragment','recipe','expedition','npc','letter','bounty','wheel','slip','passLevel','festival','chestItem','weeklyChest','stampMs','prefix','suffix','subJob','quest'];
for(const k of keys){const r=await p.evaluate(async k=>{document.querySelectorAll('.overlay,.sheet,.dlg').forEach(x=>x.remove());try{const s=SCHEMA[k];const list=s.list();crud(k,list[0]&&list[0].id);await new Promise(r=>setTimeout(r,250));const sh=document.querySelector('.sheet');const ok=!!sh&&sh.scrollWidth<=sh.clientWidth+1;const n=sh?sh.querySelectorAll('input,select,textarea').length:0;crud(k);await new Promise(r=>setTimeout(r,200));return {ok,n,new:!!document.querySelector('.sheet')}}catch(e){return {err:e.message}}},k);console.log('crud',k,JSON.stringify(r))}
// CRUD create+save for fate, fragment
const C=await p.evaluate(async()=>{document.querySelectorAll('.overlay,.sheet,.dlg').forEach(x=>x.remove());crud('fragment');await new Promise(r=>setTimeout(r,250));const sh=document.querySelector('.sheet');const inp=sh.querySelector('input[type=text],input:not([type])');inp.value='測試碎片';inp.dispatchEvent(new Event('input',{bubbles:true}));const n0=S.fragments.length;const sv=sh.querySelector('button[type=submit]');sv.click();await new Promise(r=>setTimeout(r,300));return {added:S.fragments.length-n0,name:S.fragments[S.fragments.length-1].name}});
console.log('create',JSON.stringify(C));
console.log(errs.length?errs.slice(0,10).join('\n'):'ERRORS none');
await b.close()})();
