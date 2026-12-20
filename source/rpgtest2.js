const {chromium}=require('playwright');
(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:390,height:844}});
const errs=[];p.on('pageerror',e=>errs.push('PE '+e.message));p.on('console',m=>{if(m.type()==='error'&&!/ERR_TUNNEL|Failed to load/.test(m.text()))errs.push('CE '+m.text())});
await p.goto('file://' + require('path').resolve(__dirname, 'Lifa-OS.html'));await p.waitForTimeout(1800);
const R=await p.evaluate(async()=>{const o={};const clr=()=>document.querySelectorAll('.overlay,.sheet,.dlg').forEach(x=>x.remove());
 S.shopItems.push({id:'si_big',title:'大獎',category:'日常快樂券',costBells:10,realMoneyCostTWD:100,requiresDepositGoalTWD:0,needsCoolingLock:false,coolingHours:24,description:'',gameTag:'',costSeals:5});
 S.profile.bells=1000;S.currencies.starSeals.count=2;A.buy({dataset:{id:'si_big'}});await new Promise(r=>setTimeout(r,300));o.blocked=S.redemptions.every(r=>r.itemId!=='si_big');clr();
 S.currencies.starSeals.count=6;A.buy({dataset:{id:'si_big'}});await new Promise(r=>setTimeout(r,300));o.seals=S.currencies.starSeals.count;o.red=S.redemptions[0].itemId+':'+S.redemptions[0].costSeals;clr();
 // gacha dup
 const m=S.gachaMachines[0];S.profile.tickets=50;const it=m.pool[0];S.gachaHistory.unshift({id:'x',machineId:m.id,itemId:it.id,title:it.title,rarity:it.rarity,at:nowISO()});
 const f0=S.fragments.reduce((s,f)=>s+f.count,0);S.gachaMachines[0].pool=[it];A.pull({dataset:{id:m.id,n:1}});await new Promise(r=>setTimeout(r,300));o.dupFrag=S.fragments.reduce((s,f)=>s+f.count,0)-f0;clr();
 // comeback
 S.loginStamp.lastOpen='2026-12-01';S.loginStamp.comeback={remaining:0,since:''};S.meta.pendingComeback=false;rpgRollover();o.comeback=S.loginStamp.comeback.remaining+'/'+S.meta.pendingComeback;
 rpgBoot();await new Promise(r=>setTimeout(r,500));o.tea=!!document.querySelector('.overlay.tea');
 const bells0=S.profile.bells;const q=S.quests.find(x=>x.tier==='low'&&x.status==='todo');A.questDone({dataset:{id:q.id}});o.dbl=S.profile.bells-bells0+'/'+q.rewardBells;o.rem=S.loginStamp.comeback.remaining;
 return o});
console.log(JSON.stringify(R));await p.screenshot({path:'shots/r_tea.png'});
await p.evaluate(()=>{document.querySelectorAll('.overlay,.sheet,.dlg').forEach(x=>x.remove());UI.anim='none';goHome&&goHome()}).catch(()=>{});
await p.waitForTimeout(600);await p.screenshot({path:'shots/r_home.png',fullPage:false});
console.log(errs.length?errs.slice(0,8).join('\n'):'ERRORS none');await b.close()})();
