/* The Panchang's reckoning for panchang-v14.html.
   First source: the printed Mithila Panchang 1434 (window.PD, from the app's own data) and its printed rules
   (pages 3 and 33: siddha, amrit, mrityu and adham days, adhpahara, dikshool, travel nakshatras).
   Yoga, nakshatra change and moonrise: the same reckoning as the app's PanchangSky.kt. */
const PC=(()=>{
const R=Math.PI/180,sn=d=>Math.sin(d*R),nz=x=>((x%360)+360)%360,LAT=26.1542,LON=85.8918;
const epoch=d=>Math.round(Date.UTC(+d.slice(0,4),+d.slice(5,7)-1,+d.slice(8,10))/864e5),jd=(d,m)=>epoch(d)+2440587.5+(m-330)/1440;
const add=(d,n)=>new Date((epoch(d)+n)*864e5).toISOString().slice(0,10),dow=d=>new Date(epoch(d)*864e5).getUTCDay(),gap=(a,b)=>epoch(b)-epoch(a);
function sunLon(j){const t=(j-2451545)/36525,m=nz(357.52911+35999.05029*t);return nz(nz(280.46646+36000.76983*t)+(1.914602-.004817*t)*sn(m)+.019993*sn(2*m)+.000289*sn(3*m)-.00569-.00478*sn(125.04-1934.136*t))}
const LT=[0,0,1,0,6288774,2,0,-1,0,1274027,2,0,0,0,658314,0,0,2,0,213618,0,1,0,0,-185116,0,0,0,2,-114332,2,0,-2,0,58793,2,-1,-1,0,57066,2,0,1,0,53322,2,-1,0,0,45758,0,1,-1,0,-40923,1,0,0,0,-34720,0,1,1,0,-30383,2,0,0,-2,15327,0,0,1,2,-12528,0,0,1,-2,10980,4,0,-1,0,10675,0,0,3,0,10034,4,0,-2,0,8548,2,1,-1,0,-7888,2,1,0,0,-6766,1,0,-1,0,-5163,1,1,0,0,4987,2,-1,1,0,4036,2,0,2,0,3994,4,0,0,0,3861,2,0,-3,0,3665,0,1,-2,0,-2689,2,0,-1,2,-2602,2,-1,-2,0,2390,1,0,1,0,-2348,2,-2,0,0,2236,0,1,2,0,-2120,0,2,0,0,-2069],
BT=[0,0,0,1,5128122,0,0,1,1,280602,0,0,1,-1,277693,2,0,0,-1,173237,2,0,-1,1,55413,2,0,-1,-1,46271,2,0,0,1,32573,0,0,2,1,17198,2,0,1,-1,9266,0,0,2,-1,8822,2,-1,0,-1,8216,2,0,-2,-1,4324,2,0,1,1,4200];
function moon(j){const t=(j-2451545)/36525,d=nz(297.8501921+445267.1114034*t),m=nz(357.5291092+35999.0502909*t),mp=nz(134.9633964+477198.8675055*t),f=nz(93.272095+483202.0175233*t),e=1-.002516*t;
 const sum=T=>{let s=0;for(let i=0;i<T.length;i+=5){let v=T[i+4]*sn(T[i]*d+T[i+1]*m+T[i+2]*mp+T[i+3]*f);const a=Math.abs(T[i+1]);if(a==1)v*=e;if(a==2)v*=e*e;s+=v}return s/1e6};return[nz(218.3164477+481267.88123421*t+sum(LT)-.00478*sn(125.04-1934.136*t)),sum(BT)]}
const ay=j=>23.853+(j-2451545)/365.25*.013969,yogaAt=j=>Math.floor(nz(sunLon(j)+moon(j)[0]-2*ay(j))/(360/27)),nakAt=j=>Math.floor(nz(moon(j)[0]-ay(j))/(360/27));
function alt(j){const[l,b]=moon(j),t=(j-2451545)/36525,E=(23.439291-.0130042*t)*R,ra=Math.atan2(sn(l)*Math.cos(E)-Math.tan(b*R)*Math.sin(E),Math.cos(l*R)),dc=Math.asin(sn(b)*Math.cos(E)+Math.cos(b*R)*Math.sin(E)*sn(l)),h=(nz(280.46061837+360.98564736629*(j-2451545)+.000387933*t*t)+LON)*R-ra;return Math.asin(sn(LAT)*Math.sin(dc)+Math.cos(LAT*R)*Math.cos(dc)*Math.cos(h))/R}
function change(d,from,f){const v=f(jd(d,from));let a=from,b=from+20;while(b<from+2200){if(f(jd(d,b))!=v){while(b-a>1){const m=(a+b)>>1;f(jd(d,m))==v?a=m:b=m}return b}a=b;b+=20}return null}

const DAY=Object.fromEntries(PD.days.map(x=>[x.d,x])),FIRST=PD.days[0].d,LAST=PD.days[PD.days.length-1].d;
const NAK_EN=['Ashwini','Bharani','Krittika','Rohini','Mrigashira','Ardra','Punarvasu','Pushya','Ashlesha','Magha','Purva Phalguni','Uttara Phalguni','Hasta','Chitra','Swati','Vishakha','Anuradha','Jyeshtha','Mula','Purva Ashadha','Uttara Ashadha','Shravana','Dhanishtha','Shatabhisha','Purva Bhadrapada','Uttara Bhadrapada','Revati'];
/* ---- the printed rules, Sunday first ---- */
const SIDDHA=[[3,8,13],[1,6,11],[3,8,13],[2,7,12],[5,10,15],[1,6,11],[4,9,14]],AMRIT=[[5,10,15],[5,10,15],[2,7,12],[1,6,11],[3,8,13],[4,9,14],[1,6,11]],MRITYU=[[1,6,11],[2,7,12],[1,6,11],[3,8,13],[4,9,14],[2,7,12],[5,10,15]],ADHAM=[12,11,10,3,6,2,7];
const ADH=[[4,5],[2,7],[2,6],[3,5],[7,8],[3,4],[1,6,8]],DIK=['W','E','N','N','S','W','E'],RAHU=[8,2,7,5,6,4,3];
const TRAVEL_GOOD=[0,4,7,12,16,21,26],TRAVEL_AVOID=[1,2,5,8,9,11,15,20,25];
const RASHI={Aries:'E',Leo:'E',Sagittarius:'E',Virgo:'S',Taurus:'S',Capricorn:'S',Gemini:'W',Libra:'W',Aquarius:'W',Cancer:'N',Scorpio:'N',Pisces:'N'};
const SHIV_S=[2,5,6,9,12,13],SHIV_K=[1,4,5,8,11,30],YOGA_AVOID=[0,5,8,9,12,14,16,18,26];
const sank=PD.days.filter(x=>x.sd==1).map(x=>x.d),KHAR=sank.map((d,i)=>[d,sank[i+1]&&add(sank[i+1],-1)]).filter(k=>k[1]&&['12','03'].includes(k[0].slice(5,7)));
const khar=d=>KHAR.find(k=>d>=k[0]&&d<=k[1]);
const shukla=x=>x.p.hi.includes('शुक्ल'),tix=x=>x.t.n==30?30:shukla(x)?x.t.n:15+x.t.n;
const endAbs=x=>x.t.end?gap(x.d,x.t.end.slice(0,10))*1440+ +x.t.end.slice(11,13)*60+ +x.t.end.slice(14,16):null;
/* Bhadra as stretches of absolute minutes from the first day of the edition. The printed Panchang mentions only some
   of them, so the rest are worked out from its own tithi times (Bhadra is a fixed half of eight tithis a month). */
const BH=[];{const P=[];let open=null;for(const x of PD.days){const b=gap(FIRST,x.d)*1440;for(const e of x.ev){if(e.c!='caution'||!/^Bhadra/.test(e.t.en)||!e.at)continue;const nd=/\(\+1d\)/.test(e.t.en)&&e.k!='range'?1440:0;if(e.k=='range'){let[s,z]=e.at;if(z<s)z+=1440;P.push([b+s,b+z])}else if(e.k=='from')open=b+nd+e.at[0];else if(e.k=='to'){const z=b+nd+e.at[0];if(open!=null&&z>open&&z-open<900)P.push([open,z]);open=null}}}
 const E=[];for(const x of PD.days){if(endAbs(x)==null)continue;const T=tix(x),z=gap(FIRST,x.d)*1440+endAbs(x),p=E[E.length-1];if(p&&p[0]==T){p[1]=z;continue}if(p){const miss=(T-p[0]+30)%30-1;for(let k=1;k<=miss&&miss<4;k++)E.push([(p[0]+k-1)%30+1,Math.round(p[1]+(z-p[1])*k/(miss+1))])}E.push([T,z])}
 const V={4:1,8:0,11:1,15:0,18:1,22:0,25:1,29:0},W=[];E.forEach(([T,z],i)=>{if(!(T in V))return;const s=i?E[i-1][1]:z-1417,m=Math.round((s+z)/2);W.push(V[T]?[m,z]:[s,m])});
 BH.push(...P,...W.filter(w=>!P.some(p=>p[0]<w[1]&&p[1]>w[0])));BH.sort((a,b)=>a[0]-b[0])}
const memo={};
function day(d){if(memo[d])return memo[d];const x=DAY[d];if(!x)return null;const w=dow(d),n=x.t.n,sr=x.sr,ss=x.ss,g=(ss-sr)/8,T=tix(x),j=jd(d,sr),b=gap(FIRST,d)*1440;
 const amrit=AMRIT[w].includes(n),siddha=SIDDHA[w].includes(n),adham=ADHAM[w]==n,mrityu=MRITYU[w].includes(n);
 const level=(mrityu||adham)?(amrit||siddha?1:0):amrit?3:siddha?2:1;
 const nk=NAK_EN.indexOf(x.nk.en.trim()),yg=yogaAt(j),part=i=>[Math.round(sr+g*(i-1)),Math.round(sr+g*i)];
 const nx=DAY[add(d,1)],pv=DAY[add(d,-1)];let end=endAbs(x);if(end==null&&nx&&nx.t.n==n&&endAbs(nx)!=null)end=endAbs(nx)+1440;
 let st=pv&&endAbs(pv)!=null&&tix(pv)%30+1==T?endAbs(pv)-1440:end!=null?end-1417:null;const mid=st!=null&&end!=null?Math.round((st+end)/2):null,half=mid!=null&&sr<mid?0:1,k=2*(T-1)+half;
 const kar=k==0?0:k==57?8:k==58?9:k==59?10:1+(k-1)%7;
 const bhadra=BH.filter(q=>q[1]>b&&q[0]<b+1440).map(q=>[q[0]-b,q[1]-b]);
 let rise=null,set=null;{let p=alt(jd(d,0))-.125;for(let m=10;m<=1440;m+=10){const c=alt(jd(d,m))-.125;if(p<0&&c>=0&&rise==null)rise=Math.round(m-10+10*-p/(c-p));if(p>=0&&c<0&&set==null)set=Math.round(m-10+10*p/(p-c));p=c}}
 return memo[d]={d,x,w,n,T,sr,ss,shukla:shukla(x),level,amrit,siddha,quiet:mrityu||adham,nk,nakEnd:nk==nakAt(j)?change(d,sr,nakAt):null,yg,ygEnd:change(d,sr,yogaAt),ygOk:!YOGA_AVOID.includes(yg),kar,karEnd:half?end:mid,tEnd:end,bhadra,rise,set,
  adh:ADH[w].map(part),rahu:part(RAHU[w]),abh:w==3?null:[Math.round((sr+ss)/2-24),Math.round((sr+ss)/2+24)],brahma:[sr-96,sr-48],sandhya:[ss,ss+72],dik:DIK[w],moonDir:RASHI[x.mr.en.split(' ')[0]],
  trav:TRAVEL_GOOD.includes(nk)?2:TRAVEL_AVOID.includes(nk)?0:1,shiv:(shukla(x)?SHIV_S:SHIV_K).includes(n),khar:khar(d),ev:x.ev}}
/* open daylight, with the hours to avoid taken out */
function hours(D,strict=true){let L=[[D.sr,D.ss]];const cut=[...D.adh,D.rahu,...(strict?D.bhadra:[])];for(const[a,z]of cut)L=L.flatMap(([s,e])=>z<=s||a>=e?[[s,e]]:[[s,a],[z,e]].filter(q=>q[1]-q[0]>=25));return L}
const PRINT={vivah:'विवाह',griha:'गृहप्रवेश',mundan:'मुण्डन',janeu:'उपनयन',gauna:'द्विरागमन'};
/* v: 2 yes, 1 with care, 0 not today */
function ask(k,d,dir){const D=day(d),out={k,v:1,why:[],next:[],hours:[],src:'print'};const after=(f,n=4)=>{const r=[];for(let q=add(d,1);q<=LAST&&r.length<n;q=add(q,1))if(f(day(q)))r.push(q);return r};
 if(k=='puja'){out.v=2;out.hours=[[D.brahma[0],D.brahma[1]],[D.sr,D.sr+120],D.sandhya];out.next=after(q=>q.shiv);return out}
 if(PRINT[k]){const L=PD.muh[PRINT[k]].dates;out.v=L.includes(d)?2:0;out.next=L.filter(q=>q>d).slice(0,4);if(D.khar&&!out.v)out.why.push('khar');else if(!out.v)out.why.push('list');return out}
 if(k=='travel'){const f=q=>q.dik!=dir&&q.trav==2;out.v=dir&&D.dik==dir?0:D.trav==0?1:2;out.why.push(dir&&D.dik==dir?'dik':'dirok',['nakno','nakmid','nakyes'][D.trav]);if(dir&&D.moonDir==dir&&D.dik!=dir)out.why.push('moon');out.hours=out.v?hours(D):[];out.next=after(f);return out}
 const big=k=='naya',f=q=>q.level>=2&&q.ygOk&&!(big&&q.khar);out.v=D.quiet&&D.level==0||big&&D.khar?0:D.level>=2&&D.ygOk?2:1;
 if(big&&D.khar)out.why.push('khar');out.why.push(['quiet','plain','siddha','amrit'][D.level]);if(!D.ygOk)out.why.push('yoga');if(D.bhadra.some(q=>q[1]>D.sr&&q[0]<D.ss))out.why.push('bhadra');out.hours=out.v?hours(D):[];out.next=after(f);return out}
return{day,ask,add,dow,gap,hours,FIRST,LAST,DAY,tix,khar,KHAR,PRINT}})();
