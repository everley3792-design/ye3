/* =====================================================================
   Android 外殼橋接：系統返回鍵、匯出備份、複製、震動
   在一般瀏覽器裡只定義 lifaBack，其餘都不動
   ===================================================================== */
window.lifaBack = function(){
  try {
    const ov = document.querySelector('.overlay.open');
    const dlg = DLG.cur;
    if (ov && !dlg){ closeOverlay(ov); return true; }
    if (dlg || RING_OV || SHEETS.length || ESC || (RITUAL_OV && PHONE.contains(RITUAL_OV)) || (PRIZE_OV && PHONE.contains(PRIZE_OV)) || UI.stack.length){ pressB(); return true; }
  } catch (e) {}
  return false;
};
(function(){
  if (!window.LifaAndroid) return;
  document.documentElement.classList.add('in-android');
  A.copyJSON = () => { LifaAndroid.copyText(JSON.stringify(S)); toast('JSON 已複製到剪貼簿。'); };
  window.lifaSaved = ok => toast(ok ? '檔案已儲存。' : '這次沒有儲存。');
  try {
    Object.defineProperty(navigator, 'vibrate', {configurable:true, value:ms => { try { LifaAndroid.vibrate(Array.isArray(ms) ? (ms[0] || 10) : (ms || 10)); } catch (e) {} return true; }});
  } catch (e) {}
})();
