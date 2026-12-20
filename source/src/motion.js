/* =====================================================================
   Motion engine · 高動態層
   1) morph：同一頁重繪時只更新有變的節點（不閃、不打斷 CSS transition）
   2) swapPage：換頁時的離場殘影 + 圓形展開 / 側滑 / 縮回
   3) 錯位進場、紙花、漣漪、數字滾動、背景視差、邊緣右滑返回
   只動 transform / opacity / clip-path，交給合成器。
   ===================================================================== */
const REDUCE = window.matchMedia('(prefers-reduced-motion: reduce)');
const noMotion = () => REDUCE.matches || (S && S.settings && S.settings.theme === 'calm');
const CSS_SPRING = 'linear(0,0.043,0.148,0.285,0.434,0.577,0.705,0.814,0.901,0.966,1.011,1.041,1.057,1.063,1.062,1.056,1.048,1.039,1.03,1.021,1.014,1.008,1.003,1,0.998,0.997,0.996,0.996,0.996,0.997,0.997,0.998,1)';
const CSS_POP = 'linear(0,0.05,0.176,0.345,0.53,0.708,0.865,0.992,1.085,1.144,1.174,1.179,1.165,1.14,1.109,1.075,1.044,1.017,0.996,0.981,0.972,0.968,0.968,0.971,0.976,0.982,0.988,0.993,0.998,1.001,1.004,1.005,1)';
const HAS_LINEAR = !!(window.CSS && CSS.supports && CSS.supports('animation-timing-function', 'linear(0,1)'));
const E_SPRING = HAS_LINEAR ? CSS_SPRING : 'cubic-bezier(.34,1.4,.64,1)';
const E_POP = HAS_LINEAR ? CSS_POP : 'cubic-bezier(.3,1.7,.5,1)';
const E_SNAP = 'cubic-bezier(.2,.8,.2,1)';
const E_GLIDE = 'cubic-bezier(.25,.9,.3,1)';

function anim(el, frames, opt){
  if (!el || !el.animate) return null;
  try { return el.animate(frames, Object.assign({fill: 'both', easing: E_SNAP}, opt)); } catch (e) { return null; }
}
function whenDone(a, fn){ if (!a) { fn(); return; } let ok = false; const f = () => { if (!ok){ ok = true; fn(); } }; a.addEventListener('finish', f); a.addEventListener('cancel', f); }

/* ---------------- morph ---------------- */
const KEEP = n => n.nodeType === 1 && n.classList.contains('keep');
function keyOf(n){ return n.nodeType === 1 ? (n.getAttribute('data-id') || n.getAttribute('data-k') || n.id || '') : ''; }
function syncAttrs(m, nc){
  const have = new Set();
  for (const a of Array.from(nc.attributes)){
    have.add(a.name);
    if (m.getAttribute(a.name) !== a.value){ if (a.namespaceURI) m.setAttributeNS(a.namespaceURI, a.name, a.value); else m.setAttribute(a.name, a.value); }
  }
  for (const a of Array.from(m.attributes)) if (!have.has(a.name)) m.removeAttribute(a.name);
}
function patchNode(m, nc, entering){
  if (m.nodeType !== 1){ if (m.nodeValue !== nc.nodeValue) m.nodeValue = nc.nodeValue; return; }
  if (m.dataset.num !== undefined && nc.dataset.num !== undefined){
    const to = +nc.dataset.num; syncAttrs(m, nc);
    if (m._cur === undefined) m._cur = +m.textContent.replace(/[^\d.-]/g, '') || 0;
    if (m._to !== to){ m._to = to; tweenNum(m, to); }
    return;
  }
  syncAttrs(m, nc);
  const tag = m.tagName;
  if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT'){
    if (document.activeElement !== m){
      if (tag === 'INPUT' && (m.type === 'checkbox' || m.type === 'radio')) m.checked = nc.checked;
      else if (tag !== 'SELECT') m.value = nc.value;
    }
  }
  if (tag !== 'TEXTAREA') morph(m, nc, entering);
  if (tag === 'SELECT' && document.activeElement !== m) m.selectedIndex = nc.selectedIndex;
  if (tag === 'TEXTAREA' && document.activeElement !== m) m.value = nc.value;
}
function morph(from, to, entering){
  entering = entering || [];
  const old = Array.from(from.childNodes), used = new Set(), map = new Map(); let oi = 0;
  old.forEach(n => { const k = keyOf(n); if (k && !map.has(k)) map.set(k, n); });
  let ref = from.firstChild;
  Array.from(to.childNodes).forEach(nc => {
    let m = null; const k = keyOf(nc);
    if (k){ const c = map.get(k); if (c && !used.has(c) && c.nodeName === nc.nodeName) m = c; }
    else {
      while (oi < old.length && (used.has(old[oi]) || keyOf(old[oi]) || KEEP(old[oi]))) oi++;
      const c = old[oi]; if (c && c.nodeName === nc.nodeName){ m = c; oi++; }
    }
    if (m){ used.add(m); if (m !== ref) from.insertBefore(m, ref); else ref = ref.nextSibling; patchNode(m, nc, entering); }
    else { const ins = document.importNode(nc, true); from.insertBefore(ins, ref); used.add(ins); if (ins.nodeType === 1) entering.push(ins); }
  });
  old.forEach(n => { if (!used.has(n) && !KEEP(n) && n.parentNode === from) from.removeChild(n); });
  return entering;
}
function patchHTML(container, html, animateNew){
  const t = document.createElement('template'); t.innerHTML = html;
  const ent = morph(container, t.content, []);
  if (animateNew && !noMotion()) ent.slice(0, 14).forEach(el => { if (el.getBoundingClientRect().height) anim(el, [{opacity: 0, transform: 'translateY(14px) scale(.94)'}, {opacity: 1, transform: 'none'}], {duration: 520, easing: E_POP}).addEventListener('finish', function(){ this.cancel(); }); });
}

/* ---------------- 數字滾動 ---------------- */
function tweenNum(el, to){
  const from = el._cur === undefined ? to : el._cur, money_ = el.dataset.f === 'money';
  const fmt = v => money_ ? money(v) : num(v);
  if (noMotion() || from === to){ el._cur = to; el.textContent = fmt(to); return; }
  const t0 = performance.now(), dur = Math.min(1100, 420 + Math.abs(to - from) * 2.2);
  const host = el.closest('.cur') || el; host.classList.remove('bump'); void host.offsetWidth; host.classList.add('bump');
  cancelAnimationFrame(el._raf);
  const step = now => {
    const p = Math.min(1, (now - t0) / dur), e = 1 - Math.pow(1 - p, 3);
    el._cur = from + (to - from) * e; el.textContent = fmt(Number.isInteger(to) && Number.isInteger(from) ? Math.round(el._cur) : Math.round(el._cur * 10) / 10);
    if (p < 1) el._raf = requestAnimationFrame(step); else { el._cur = to; el.textContent = fmt(to); }
  };
  el._raf = requestAnimationFrame(step);
}

/* ---------------- 換頁 ---------------- */
function staggerIn(wrap, kind){
  if (noMotion()) return;
  const items = []; Array.from(wrap.children).forEach(el => {
    if (el.matches('.list,.grid2,.quest-list,.ten-grid,.cards')) items.push(...Array.from(el.children).slice(0, 7)); else items.push(el);
  });
  items.slice(0, 16).forEach((el, i) => {
    if (el.classList.contains('page-head')) return;
    const a = anim(el, [{opacity: 0, transform: 'translateY(22px) scale(.96)'}, {opacity: 1, transform: 'none'}], {duration: 600, delay: (kind === 'open' ? 260 : 60) + i * 42, easing: E_SPRING, fill: 'backwards'});
    if (a) whenDone(a, () => { try { a.cancel(); } catch (e) {} });
  });
  if (kind === 'home' || kind === 'boot'){
    wrap.querySelectorAll('.pg:nth-child(' + ((UI.homePage || 0) + 1) + ') .app .tile').forEach((t, i) => {
      const a = anim(t, [{transform: 'scale(.3) rotate(-24deg)', opacity: 0}, {transform: 'none', opacity: 1}], {duration: 640, delay: 140 + i * 32, easing: E_POP, fill: 'backwards'});
      if (a) whenDone(a, () => { try { a.cancel(); } catch (e) {} });
    });
  }
}
function swapPage(html, kind){
  const old = MAIN.firstElementChild, scrolled = MAIN.scrollTop;
  const wrap = document.createElement('div'); wrap.className = 'pgw'; wrap.innerHTML = html;
  let ghost = null, wipe = null;
  const go_ = !noMotion() && old && kind;
  const mw = MAIN.clientWidth, mh = MAIN.clientHeight, ox = lastPt.x - MAIN.offsetLeft, oy = lastPt.y - MAIN.offsetTop;
  const R = Math.hypot(Math.max(ox, mw - ox), Math.max(oy, mh - oy)) + 20;
  if (go_){
    ghost = document.createElement('div'); ghost.className = 'main ghost'; ghost.setAttribute('aria-hidden', 'true'); ghost.inert = true;
    const cl = old.cloneNode(true);
    cl.querySelectorAll('[data-a],[id],[tabindex],[data-in],[data-ch],[data-enter]').forEach(e => { ['data-a', 'id', 'tabindex', 'data-in', 'data-ch', 'data-enter'].forEach(k => e.removeAttribute(k)); });
    cl.removeAttribute('class'); cl.className = 'pgw'; ghost.appendChild(cl);
    ghost.style.cssText = `left:${MAIN.offsetLeft}px;top:${MAIN.offsetTop}px;width:${MAIN.offsetWidth}px;height:${MAIN.offsetHeight}px`;
    PHONE.insertBefore(ghost, MAIN); ghost.scrollTop = scrolled;
  }
  MAIN.replaceChildren(wrap); MAIN.scrollTop = 0;
  if (!go_){ return; }
  const kill = () => { if (ghost) ghost.remove(); if (wipe) wipe.remove(); };
  setTimeout(kill, 900);
  if (kind === 'open'){
    wipe = document.createElement('div'); wipe.className = 'wipe'; wipe.style.left = lastPt.x + 'px'; wipe.style.top = lastPt.y + 'px'; PHONE.insertBefore(wipe, MAIN);
    anim(ghost, [{opacity: 1, transform: 'scale(1)'}, {opacity: 1, transform: 'scale(.97)', offset: .55}, {opacity: 0, transform: 'scale(.94)'}], {duration: 520, easing: 'linear'});
    const s = (R * 2) / 40;
    anim(wipe, [{transform: 'scale(0)', opacity: 1}, {transform: `scale(${s})`, opacity: 1, offset: .55}, {transform: `scale(${s})`, opacity: 0}], {duration: 760, easing: E_SNAP});
    const a = anim(wrap, [{clipPath: `circle(0px at ${ox}px ${oy}px)`}, {clipPath: `circle(${R}px at ${ox}px ${oy}px)`}], {duration: 520, delay: 150, easing: E_SNAP});
    whenDone(a, () => { try { a.cancel(); } catch (e) {} kill(); });
  } else if (kind === 'home'){
    ghost.style.zIndex = 3;
    const a = anim(ghost, [{clipPath: `circle(${R}px at ${ox}px ${oy}px)`, transform: 'scale(1)'}, {clipPath: `circle(0px at ${ox}px ${oy}px)`, transform: 'scale(.9)'}], {duration: 520, easing: E_SNAP});
    anim(wrap, [{transform: 'scale(1.1)', opacity: .2}, {transform: 'none', opacity: 1}], {duration: 620, easing: E_SPRING});
    whenDone(a, kill);
  } else if (kind === 'back'){
    const a = anim(ghost, [{transform: 'translateX(0)', opacity: 1}, {transform: 'translateX(64px)', opacity: 0}], {duration: 300, easing: E_SNAP});
    anim(wrap, [{transform: 'translateX(-40px)', opacity: 0}, {transform: 'none', opacity: 1}], {duration: 520, easing: E_SPRING});
    whenDone(a, kill);
  } else {
    const a = anim(ghost, [{transform: 'translateX(0)', opacity: 1}, {transform: 'translateX(-44px)', opacity: 0}], {duration: 280, easing: E_SNAP});
    anim(wrap, [{transform: kind === 'push' ? 'translateX(56px)' : 'translateY(16px)', opacity: 0}, {transform: 'none', opacity: 1}], {duration: 540, easing: E_SPRING});
    whenDone(a, kill);
  }
  if (kind !== 'back') staggerIn(wrap, kind);
}

/* ---------------- 紙花 ---------------- */
const CF_COL = ['#FFCF3F', '#FF93B0', '#17C3AD', '#8189FF', '#FF9F45', '#5CC24E', '#62CDEE'];
function burst(x, y, n = 18){
  if (noMotion() || !PHONE) return;
  const frag = document.createDocumentFragment(), made = [];
  for (let i = 0; i < n; i++){
    const e = document.createElement('i'); e.className = 'cf'; const sz = 7 + Math.random() * 8, sh = i % 3;
    e.style.cssText = `width:${sz}px;height:${sz}px;background:${CF_COL[i % CF_COL.length]};border-radius:${sh === 0 ? '50%' : sh === 1 ? '3px' : '0'};${sh === 2 ? 'clip-path:polygon(50% 0,100% 100%,0 100%)' : ''}`;
    frag.appendChild(e); made.push(e);
  }
  PHONE.appendChild(frag);
  made.forEach((e, i) => {
    const ang = -Math.PI / 2 + (Math.random() - .5) * Math.PI * 1.15, v = 70 + Math.random() * 120, dx = Math.cos(ang) * v, dy = Math.sin(ang) * v, rot = (Math.random() - .5) * 720;
    const a = anim(e, [
      {transform: `translate(${x}px,${y}px) scale(0) rotate(0)`, opacity: 1},
      {transform: `translate(${x + dx * .6}px,${y + dy}px) scale(1) rotate(${rot * .5}deg)`, opacity: 1, offset: .38},
      {transform: `translate(${x + dx}px,${y + dy + 150 + Math.random() * 60}px) scale(.8) rotate(${rot}deg)`, opacity: 0}
    ], {duration: 900 + Math.random() * 400, easing: 'cubic-bezier(.2,.6,.4,1)', delay: i * 8});
    whenDone(a, () => e.remove());
  });
}

/* ---------------- 漣漪 ---------------- */
const RIPPLE_SEL = '.btn,.chip,.gbtn,.li,.tx,.seg button,.choices button';
function ripple(e){
  if (noMotion()) return;
  const t = e.target.closest && e.target.closest(RIPPLE_SEL); if (!t || t.disabled) return;
  const r = t.getBoundingClientRect(), d = Math.max(r.width, r.height) * 2.2;
  if (getComputedStyle(t).position === 'static') t.style.position = 'relative';
  if (getComputedStyle(t).overflow === 'visible') t.style.overflow = 'hidden';
  const s = document.createElement('span'); s.className = 'rp keep'; s.style.cssText = `width:${d}px;height:${d}px;left:${e.clientX - r.left - d / 2}px;top:${e.clientY - r.top - d / 2}px`;
  t.appendChild(s); setTimeout(() => s.remove(), 650);
}

/* ---------------- 視差與傾斜 ---------------- */
let FX = {px: 0, py: 0, raf: 0, bg: null};
function fxApply(){ FX.raf = 0; if (FX.bg){ FX.bg.style.setProperty('--px', FX.px.toFixed(3)); FX.bg.style.setProperty('--py', FX.py.toFixed(3)); FX.bg.style.setProperty('--sy', MAIN.scrollTop); } }
function fxQueue(){ if (!FX.raf) FX.raf = requestAnimationFrame(fxApply); }
function initFx(){
  FX.bg = $('.bgs'); if (!FX.bg) return;
  PHONE.addEventListener('pointermove', e => { const r = PHONE.getBoundingClientRect(); FX.px = ((e.clientX - r.left) / r.width - .5) * 2; FX.py = ((e.clientY - r.top) / r.height - .5) * 2; fxQueue(); }, {passive: true});
  MAIN.addEventListener('scroll', fxQueue, {passive: true});
  window.addEventListener('deviceorientation', e => { if (e.gamma == null) return; FX.px = Math.max(-1, Math.min(1, e.gamma / 30)); FX.py = Math.max(-1, Math.min(1, (e.beta - 45) / 30)); fxQueue(); }, {passive: true});
  initEdge();
}

/* ---------------- 邊緣右滑返回 ---------------- */
function initEdge(){
  const edge = $('#edge'); if (!edge) return; let sx = 0, id = null, dx = 0;
  edge.addEventListener('pointerdown', e => { sx = e.clientX; id = e.pointerId; dx = 0; edge.setPointerCapture(id); MAIN.style.transition = 'none'; });
  edge.addEventListener('pointermove', e => { if (id !== e.pointerId) return; dx = Math.max(0, e.clientX - sx); MAIN.style.transform = `translateX(${dx * .85}px)`; MAIN.style.opacity = String(1 - Math.min(.5, dx / 420)); });
  const end = e => {
    if (id !== e.pointerId) return; id = null;
    const go = dx > 90; MAIN.style.transition = '';
    if (go){ MAIN.style.transform = ''; MAIN.style.opacity = ''; lastPt = {x: 40, y: 40}; back(); }
    else { const a = anim(MAIN, [{transform: `translateX(${dx * .85}px)`, opacity: MAIN.style.opacity || 1}, {transform: 'none', opacity: 1}], {duration: 480, easing: E_POP}); MAIN.style.transform = ''; MAIN.style.opacity = ''; whenDone(a, () => { try { a.cancel(); } catch (x) {} }); }
  };
  edge.addEventListener('pointerup', end); edge.addEventListener('pointercancel', end);
}
