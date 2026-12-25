/* Same-day puja request: the page from bookings-v5.html, working. Needs puja-shared.js.
   SameDay.open(app, pujaId or '', back)  back: called when the devotee goes back from step 1 */
(()=>{
const HI=new URLSearchParams(location.search).get('lang')==='hi',T=(h,e)=>HI?h:e;
const st=document.createElement('style');st.textContent=`
.sdp{position:absolute;inset:0;z-index:60;background:#F7F2EA;color:#1E1B24;overflow-y:auto;scrollbar-width:none;text-align:left}.sdp *{box-sizing:border-box}
.sdp button,.sdp textarea{font-family:inherit;border:0}.sdp button{cursor:pointer;color:inherit;background:none}.sdp button:focus-visible,.sdp textarea:focus-visible{outline:3px solid #C77A1E;outline-offset:2px}
.sdp-top{display:flex;align-items:center;gap:11px;padding:36px 14px 6px}.sdp-top button{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;background:#fff;box-shadow:0 0 0 1px #E8DFD0;flex:none;padding:0}.sdp-top h3{margin:0;font:400 23px/1.2 "Tiro Devanagari Hindi",Georgia,serif}
.sdp-st{display:flex;gap:7px;margin:8px 14px 0;padding:0;list-style:none}.sdp-st li{flex:1;border-radius:14px;padding:8px 9px;background:#EFE7DA;color:#5F594F;font-size:12.5px;font-weight:700;line-height:1.3}.sdp-st li b{display:block;font-size:12px;font-weight:800}.sdp-st li.on{background:#FFE2B4;color:#4A2A0A;box-shadow:inset 0 0 0 2px #E8851A}.sdp-st li.ok{background:#DDF0E2;color:#1E5A36}
.sdp-f{padding:0 14px 26px}.sdp-l{margin:15px 0 7px 2px;font-size:14px;font-weight:800;color:#3A3542}.sdp-l i{font-style:normal;color:#A32A1C}
.sdp-p{display:flex;align-items:center;gap:12px;background:#fff;border-radius:18px;padding:9px 12px 9px 9px;box-shadow:0 0 0 1px #E8DFD0}.sdp-p img,.sdp-p .god{border-radius:12px}.sdp-im{width:52px;height:56px;border-radius:12px;overflow:hidden;flex:none;background:var(--t)}.sdp-im img{display:block;width:100%;height:100%;object-fit:cover}
.sdp-p>div:nth-child(2){flex:1;font-size:16px;font-weight:800;line-height:1.25}.sdp-p small{display:block;font-size:12.5px;font-weight:600;color:#6B6577}.sdp-p button{min-height:44px;padding:0 8px;font-size:14px;font-weight:800;color:#80430F;text-decoration:underline;text-underline-offset:3px}
.sdp-g{display:grid;grid-template-columns:1fr 1fr;gap:8px}.sdp-g button{display:flex;align-items:center;gap:8px;min-height:54px;padding:5px 8px 5px 5px;border-radius:15px;background:#fff;box-shadow:0 0 0 1px #E8DFD0;text-align:left;font-size:13px;font-weight:700;line-height:1.25}.sdp-g .sdp-im{width:38px;height:44px}
.sdp-c{display:flex;gap:7px;flex-wrap:wrap}.sdp-c button{min-height:44px;padding:0 14px;border-radius:99px;background:#fff;box-shadow:0 0 0 1px #E8DFD0;font-size:13.5px;font-weight:700}.sdp-c button[aria-pressed=true]{background:#1E1B24;color:#fff}
.sdp textarea{display:block;width:100%;height:84px;resize:none;border-radius:16px;background:#fff;box-shadow:inset 0 0 0 1px #DCCFB8;padding:11px 13px;font-size:15px;line-height:1.45;color:#1E1B24}.sdp textarea::placeholder{color:#746C7E}
.sdp-o{display:flex;align-items:center;gap:10px;margin:8px 0;font-size:13px;font-weight:700;color:#6B6577}.sdp-o::before,.sdp-o::after{content:"";flex:1;height:1px;background:#E0D5C2}
.sdp-r{display:flex;align-items:center;gap:8px}.sdp-v{flex:1;display:flex;align-items:center;gap:10px;min-height:54px;border-radius:16px;background:#FBEAF1!important;box-shadow:inset 0 0 0 1px #EFC6D8;padding:5px 13px 5px 6px;font-size:15px;font-weight:700;color:#8A2456!important}.sdp-v>i{width:44px;height:44px;border-radius:50%;display:grid;place-items:center;flex:none;background:linear-gradient(140deg,#D4568A,#A8336A)}.sdp-w{flex:1;display:flex;align-items:center;gap:2px;height:28px;overflow:hidden}.sdp-w u{width:3px;flex:none;border-radius:3px;background:#D4568A}.sdp-del{min-height:48px;padding:0 13px;border-radius:14px;background:#EFE7DA!important;font-size:14px;font-weight:700}
.sdp-n{margin-top:14px;border-radius:16px;background:#E6F4EA;padding:11px 13px;font-size:13.5px;line-height:1.45;color:#1E5A36;font-weight:600}
.sdp-s{display:block;width:100%;min-height:54px;margin-top:14px;border-radius:17px;background:#E8751A!important;color:#fff!important;font-size:17px;font-weight:700;text-align:center;box-shadow:0 4px 0 #A94A08}.sdp-s[disabled]{background:#DAD5CC!important;color:#5F594F!important;box-shadow:none;cursor:default}.sdp-h{margin:10px 0 0;text-align:center;font-size:13px;color:#5F594F;font-weight:600}
.sdp-k{margin:14px 14px 0;border-radius:24px;background:#fff;box-shadow:0 0 0 1px #EBE2D3;padding:18px 16px;text-align:center}.sdp-k>i{width:60px;height:60px;border-radius:50%;margin:0 auto 9px;display:grid;place-items:center;background:#1F7A48}.sdp-k h4{margin:0;font:400 22px/1.25 "Tiro Devanagari Hindi",Georgia,serif}.sdp-k p{margin:5px 0 0;font-size:15px;line-height:1.45;color:#4A4553}.sdp-k strong{color:#1F6B38}
.sdp-d{margin:12px 14px 0;border-radius:18px;background:#fff;box-shadow:0 0 0 1px #EBE2D3;padding:12px 15px;font-size:14px;line-height:1.5}.sdp-d b{display:block;font-size:16px}.sdp-d q{quotes:none;display:block;margin-top:4px;color:#4A4553;overflow-wrap:anywhere}
.sdp-2{display:flex;gap:9px;margin:14px 14px 26px}.sdp-2 button{flex:1;min-height:50px;border-radius:16px;background:#EFE7DA;font-size:14.5px;font-weight:700;text-align:center}.sdp-2 button:last-child{background:#1F7A48;color:#fff}`;document.head.appendChild(st);
const MIC='<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="2.200" stroke-linecap="round"><rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/></svg>',STOP='<svg width="16" height="16" viewBox="0 0 24 24"><rect x="4" y="4" width="16" height="16" rx="3" fill="#fff"/></svg>';
const mm=n=>`${Math.floor(n/60)}:${String(n%60).padStart(2,'0')}`,wv=n=>`<span class="sdp-w">${Array.from({length:n},(_,i)=>`<u style="height:${6+Math.round(Math.abs(Math.sin(i*1.7)*14+Math.sin(i*.6)*7))}px"></u>`).join('')}</span>`;
const WHEN=[T('जितनी जल्दी हो','As soon as possible'),T('आज शाम, 4 से 8','This evening, 4 to 8'),T('आज रात','Tonight')];
const pic=p=>`<div class="sdp-im" style="${VP.vars(p.g)}">${VP.god(p.g,p.d)}</div>`;
const steps=k=>`<ol class="sdp-st">${[T('कारण बताएँ','Tell us why'),T('हम कॉल करेंगे','We call you'),T('टोकन देकर पुष्टि','Token, confirmed')].map((t,i)=>`<li class="${i+1<k?'ok':i+1==k?'on':''}" ${i+1==k?'aria-current="step"':''}><b>${i+1<k?'✓ ':''}${T('चरण','Step')} ${i+1}</b>${t}</li>`).join('')}</ol>`;
const head=t=>`<div class="sdp-top"><button data-k="back" aria-label="${T('वापस','Back')}"><svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#1E1B24" stroke-width="2.400" stroke-linecap="round" stroke-linejoin="round"><path d="M15 5l-7 7 7 7"/></svg></button><h3>${t}</h3></div>`;
function open(app,id,back,o={}){
 const S={id,pick:!id,w:0,text:'',sec:0,rec:0,now:0,sent:0,...o},el=document.createElement('div');el.className='sdp';app.appendChild(el);let tm;
 const need=()=>!S.id?T('पहले पूजा चुनें','Choose a puja first'):S.rec||!(S.sec||S.text.trim())?T('कारण लिखें या रिकॉर्ड करें','Type or record the reason first'):'';
 const foot=()=>{const n=need();el.querySelector('.sdp-s').disabled=!!n;el.querySelector('.sdp-h').textContent=n||T('अभी कोई पैसा नहीं लगेगा','No payment now')};
 const draw=()=>{const p=S.id&&VP.by(S.id),y=el.scrollTop;
  if(S.sent){el.innerHTML=head(T('आज ही पूजा','Same-day puja'))+steps(2)+`<div class="sdp-k" role="status"><i><svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12.500l4.500 4.500L19 7.500"/></svg></i><h4>${T('अनुरोध मिल गया','Request received')}</h4><p>${T('हमारी टीम <strong>30 मिनट में</strong> कॉल करेगी और आज के लिए पंडित जी खोजेगी।','Our team will call you <strong>within 30 minutes</strong> and look for a Panditji for today.')}</p></div>
   <div class="sdp-d"><b>${p.t}</b>${WHEN[S.w]}<q></q></div><div class="sdp-d">${T('पंडित जी मिलने पर ही ₹251 टोकन और "आज ही" शुल्क लगेगा। न मिलें तो कुछ नहीं।','You pay the ₹251 token and same-day fee only when a Panditji is found. If not, you pay nothing.')}</div>
   <div class="sdp-2"><button data-k="cancel">${T('अनुरोध रद्द करें','Cancel request')}</button><button data-k="done">${T('ठीक है','Done')}</button></div>`;
   el.querySelector('q').textContent=[S.text.trim(),S.sec?T('आवाज़ संदेश ','Voice message ')+mm(S.sec):''].filter(Boolean).join(' · ');el.scrollTop=0;return}
  el.innerHTML=head(T('आज ही पूजा का अनुरोध','Request a puja for today'))+steps(1)+`<div class="sdp-f">
   <div class="sdp-l">${T('कौन-सी पूजा','Which puja')}</div>${S.pick?`<div class="sdp-g">${VP.list('home').map(q=>`<button data-k="puja" data-v="${q.id}">${pic(q)}<span>${q.t}</span></button>`).join('')}</div>`:`<div class="sdp-p">${pic(p)}<div>${p.t}<small>${T('आज, शुक्रवार 25 दिसंबर','Today, Friday 25 December')}</small></div><button data-k="pick">${T('बदलें','Change')}</button></div>`}
   <div class="sdp-l">${T('कब चाहिए','When do you need it')}</div><div class="sdp-c">${WHEN.map((w,i)=>`<button data-k="when" data-v="${i}" aria-pressed="${i==S.w}">${w}</button>`).join('')}</div>
   <div class="sdp-l" id="sdpl">${T('आज ही क्यों?','Why today?')} <i>${T('(ज़रूरी)','(required)')}</i></div><textarea aria-labelledby="sdpl" maxlength="500" placeholder="${T('यहाँ लिखें…','Type here…')}"></textarea><div class="sdp-o">${T('या','or')}</div>
   <div class="sdp-r">${S.sec?`<div class="sdp-v"><i>${MIC}</i>${wv(28)}<span>${mm(S.sec)}</span></div><button class="sdp-del" data-k="del">${T('हटाएँ','Delete')}</button>`:`<button class="sdp-v" data-k="rec"><i>${S.rec?STOP:MIC}</i>${S.rec?`${wv(24)}<span class="sdp-tm">${mm(S.now)}</span><span>${T('रोकें','Stop')}</span>`:T('बोलकर रिकॉर्ड करें','Record your message')}</button>`}</div>
   <div class="sdp-n">${T('सुबह 7 से रात 9 के बीच 30 मिनट में कॉल। आज पंडित जी न मिलें तो कल का सबसे पहला समय बताएँगे।','We call within 30 minutes, between 7 am and 9 pm. If no Panditji is free today, we offer the first time tomorrow.')}</div>
   <button class="sdp-s" data-k="send">${T('अनुरोध भेजें','Send request')}</button><div class="sdp-h" aria-live="polite"></div></div>`;
  el.querySelector('textarea').value=S.text;foot();el.scrollTop=y};
 const stop=()=>{clearInterval(tm);if(S.rec){S.rec=0;S.sec=Math.max(1,S.now)}},close=()=>{clearInterval(tm);el.remove()};
 el.addEventListener('input',e=>{S.text=e.target.value;foot()});
 el.addEventListener('click',e=>{e.stopPropagation();const b=e.target.closest('[data-k]');if(!b||b.disabled)return;const k=b.dataset.k,v=b.dataset.v;
  if(k=='back'&&S.pick&&S.id){S.pick=0;return draw()}
  if(k=='back'||k=='done'||k=='cancel'){close();if(k=='back'&&!S.sent&&back)back();return}
  if(k=='rec'){if(S.rec)stop();else{S.rec=1;S.now=0;tm=setInterval(()=>{S.now++;const t=el.querySelector('.sdp-tm');if(t)t.textContent=mm(S.now);if(S.now>=120){stop();draw()}},1000)}return draw()}
  if(k=='send'){if(need())return;S.sent=1}
  if(k=='pick')S.pick=1;if(k=='puja'){S.id=v;S.pick=0}if(k=='when')S.w=+v;if(k=='del')S.sec=0;draw()});
 draw();return el}
window.SameDay={open};
})();
