(function(){
const g=id=>document.getElementById(id),AR=n=>String(Number(n));
let U={};try{U=JSON.parse(localStorage.getItem("ui4")||"{}")}catch(e){}
U.ad=U.ad||{fajr:1,dhuhr:1,asr:1,maghrib:1,isha:1};U.zk=U.zk||0;
const sv=()=>{try{localStorage.setItem("ui4",JSON.stringify(U))}catch(e){}};
function zoomHome(){const w=Math.min(window.innerWidth,document.documentElement.clientWidth)||window.innerWidth;g("pg-main").style.zoom=String(w/720);const z="1";document.querySelectorAll(".pg:not(#pg-main)").forEach(p=>p.style.zoom=z);const o=document.querySelector(".ovbtns");if(o)o.style.zoom=z}
zoomHome();window.addEventListener("resize",zoomHome);
/* no wrong-scale frame: page stays invisible until innerWidth equals the real native width, then it is scaled and shown */
(function(){var n=0,ok=0,done=false;function ew(){try{if(window.Android&&Android.cssWidth)return +Android.cssWidth()||0}catch(e){}return 0}
function go(){if(done)return;done=true;try{zoomHome()}catch(e){}document.body.classList.add("rdy");try{window.Android&&Android.pageReady&&Android.pageReady()}catch(e){}}
function tick(){if(done)return;n++;var e=ew(),w=window.innerWidth;
 if(e>0){if(Math.abs(w-e)<=1.5)ok++;else ok=0}
 if(ok>=2||n>=45||(e===0&&n>=3))return go();setTimeout(tick,16)}
window.__hzGo=go;tick()})();
/* ثيم */
function theme(t){document.documentElement.setAttribute("data-theme",t);U.th=t;sv();document.querySelectorAll(".thm").forEach(b=>b.classList.toggle("on",b.dataset.th===t))}
theme(U.th||"emerald");
document.querySelectorAll(".thm").forEach(b=>b.onclick=()=>theme(b.dataset.th));
/* تنقل */
function show(p){document.querySelectorAll("#bbar button").forEach(b=>b.classList.toggle("on",b.dataset.pg===p));document.querySelectorAll(".pg").forEach(x=>x.classList.toggle("on",x.id==="pg-"+p));scrollTo(0,0);if(p==="prayer")renderP();if(p==="zekr")renderZ();if(p==="city"){g("cq").value="";g("cres").innerHTML="";g("cmsg2").textContent=""}}
function go(p){history.pushState({p:p},"");show(p)}
window.addEventListener("popstate",e=>show((e.state&&e.state.p)||"main"));
document.addEventListener("click",e=>{const b=e.target.closest("[data-go]");if(b){go(b.dataset.go);if(b.dataset.sc)setTimeout(()=>{try{g(b.dataset.sc).scrollIntoView()}catch(x){}},80);if(b.dataset.add){const d=g("addp");d.open=true;setTimeout(()=>{try{g("ct").focus()}catch(x){}},80)}return}
 if(e.target.closest("[data-back]"))history.back()});
/* الحلقة والإحصاءات */
function ring(){const n=+g("st1").textContent||0;g("ringn").textContent=n;const f=Math.min(1,n/33);g("ringarc").setAttribute("stroke-dashoffset",String(1194*(1-f)));g("zfoot").textContent=AR(n)+" صلوات النهاردة"}
new MutationObserver(ring).observe(g("st1"),{childList:true,characterData:true,subtree:true});ring();
g("ringtap").onclick=()=>g("go").click();
function chkN(){try{if(window.Android&&Android.notifState)g("ntfwarn").hidden=Android.notifState()==="ok"}catch(e){}}
g("ntfFix").onclick=()=>{try{Android.fixNotifications()}catch(e){}};
document.addEventListener("visibilitychange",()=>{if(!document.hidden)chkN()});window.addEventListener("focus",chkN);
g("go").addEventListener("click",()=>setTimeout(chkN,2500));setTimeout(chkN,1500);
/* الذكر */
function renderZ(){try{[["d","st1"],["w","st2"],["m","st3"],["t","st4"]].forEach(a=>g("c_"+a[0]).textContent=AR(g(a[1]).textContent))}catch(e){}g("zn").textContent=AR(U.zk);g("zbar").style.width=Math.min(100,U.zk)+"%";ring()}
g("zgo").onclick=()=>{U.zk++;sv();try{countPrayer()}catch(e){}renderZ();try{navigator.vibrate&&navigator.vibrate(15)}catch(e){}};
g("zreset").onclick=()=>{U.zk=0;sv();renderZ()};
renderZ();
const armed={};document.getElementById("cnts").addEventListener("click",e=>{const b=e.target.closest("button");if(!b)return;const k=b.id==="rsall"?"all":b.dataset.rs;if(!k)return;
 if(!armed[k]){armed[k]=1;const o=b.textContent;b.textContent="اضغط للتأكيد";setTimeout(()=>{armed[k]=0;b.textContent=o},3000);return}
 armed[k]=0;try{resetCnt(k)}catch(x){}if(k==="all"){U.zk=0;sv()}renderZ();b.textContent=k==="all"?"تصفير الكل":"تصفير";g("rsmsg").textContent="تم التصفير"});
/* تصفير تحت عدادات الرئيسية */
const armedH={};document.querySelectorAll(".rz").forEach(b=>b.addEventListener("click",e=>{e.stopPropagation();e.preventDefault();const k=b.dataset.rz;
 if(!armedH[k]){armedH[k]=1;b.textContent="اضغط للتأكيد";setTimeout(()=>{armedH[k]=0;b.textContent="تصفير"},3000);return}
 armedH[k]=0;b.textContent="تصفير";try{resetCnt(k)}catch(x){}if(k==="all"){U.zk=0;sv()}renderZ()}));
/* تخصيص الدقائق */
const mi=g("mins");
g("mplus").onclick=()=>{mi.value=Math.min(1440,(+mi.value||0)+1);mi.dispatchEvent(new Event("change"))};
g("mminus").onclick=()=>{mi.value=Math.max(1,(+mi.value||2)-1);mi.dispatchEvent(new Event("change"))};
/* ليلة الجمعة */
g("fgo").onclick=()=>{const j=g("jon");j.checked=true;j.dispatchEvent(new Event("change"));g("fmsg").textContent="تم تشغيل تذكير ليلة الجمعة: بعد مغرب الخميس، 10 مرات، كل ساعة"};
/* إشعار داخل التطبيق */
let nt=null;window.__ntfIn=function(){const b=g("inapp");b.classList.add("on");clearTimeout(nt);nt=setTimeout(()=>b.classList.remove("on"),6000)};
g("inx").onclick=()=>g("inapp").classList.remove("on");
/* ===== مواقيت الصلاة (حساب محلي بدون إنترنت) ===== */
const R=Math.PI/180,sin=x=>Math.sin(x*R),cos=x=>Math.cos(x*R),tan=x=>Math.tan(x*R),asin=x=>Math.asin(x)/R,acos=x=>Math.acos(x)/R,atan2=(y,x)=>Math.atan2(y,x)/R,acot=x=>Math.atan(1/x)/R;
const fx=(a,b)=>{a=a-b*Math.floor(a/b);return a<0?a+b:a},fa=a=>fx(a,360),fh=a=>fx(a,24);
function jul(y,m,d){if(m<=2){y-=1;m+=12}const A=Math.floor(y/100),B=2-A+Math.floor(A/4);return Math.floor(365.25*(y+4716))+Math.floor(30.6001*(m+1))+d+B-1524.5}
function sunPos(jd){const D=jd-2451545,gg=fa(357.529+0.98560028*D),q=fa(280.459+0.98564736*D),L=fa(q+1.915*sin(gg)+0.020*sin(2*gg)),e=23.439-0.00000036*D;let RA=atan2(cos(e)*sin(L),cos(L))/15;RA=fh(RA);return{decl:asin(sin(e)*sin(L)),eq:q/15-RA}}
const METH={mwl:{f:18,i:17},egypt:{f:19.5,i:17.5},makkah:{f:18.5,im:90},karachi:{f:18,i:18},isna:{f:15,i:15}};
function methodFor(cc){cc=(cc||"").toUpperCase();if(cc==="EG"||cc==="SD"||cc==="SY"||cc==="LB"||cc==="IQ")return"egypt";if(cc==="SA"||cc==="AE"||cc==="KW"||cc==="QA"||cc==="BH"||cc==="OM"||cc==="YE")return"makkah";if(cc==="PK"||cc==="IN"||cc==="BD"||cc==="AF")return"karachi";if(cc==="US"||cc==="CA")return"isna";return"mwl"}
const MN={egypt:"الهيئة المصرية العامة للمساحة",makkah:"أم القرى",karachi:"جامعة العلوم الإسلامية، كراتشي",isna:"أمريكا الشمالية",mwl:"رابطة العالم الإسلامي"};
function times(y,m,d,lat,lon,tz,meth){const M=METH[meth]||METH.mwl,jd=jul(y,m,d)-lon/360;
 const mid=t=>{const e=sunPos(jd+t).eq;return fh(12-e)};
 const sat=(ang,t,ccw)=>{const dc=sunPos(jd+t).decl,n=mid(t),v=acos((-sin(ang)-sin(dc)*sin(lat))/(cos(dc)*cos(lat)))/15;return n+(ccw?-v:v)};
 const asr=(f,t)=>{const dc=sunPos(jd+t).decl;return sat(-acot(f+tan(Math.abs(lat-dc))),t)};
 let T={fajr:5/24,sunrise:6/24,dhuhr:12/24,asr:13/24,sunset:18/24,isha:18/24};
 for(let k=0;k<2;k++){T={fajr:sat(M.f,T.fajr,true),sunrise:sat(0.833,T.sunrise,true),dhuhr:mid(T.dhuhr),asr:asr(1,T.asr),sunset:sat(0.833,T.sunset),isha:M.i?sat(M.i,T.isha):0};
  const o={};for(const k2 in T)o[k2]=T[k2]/24;T=o}
 const adj=tz-lon/15,out={};for(const k in T)out[k]=T[k]*24+adj;
 out.dhuhr+=1/60;out.maghrib=out.sunset+1/60;if(M.im)out.isha=out.maghrib+M.im/60;else out.isha+=0;return out}
function tzOff(tz,d){try{const f=new Intl.DateTimeFormat("en-US",{timeZone:tz,hourCycle:"h23",year:"numeric",month:"numeric",day:"numeric",hour:"numeric",minute:"numeric",second:"numeric"}),p={};f.formatToParts(d).forEach(x=>p[x.type]=+x.value);return(Date.UTC(p.year,p.month-1,p.day,p.hour,p.minute,p.second)-Math.floor(d.getTime()/1000)*1000)/3600000}catch(e){return-d.getTimezoneOffset()/60}}
function localYMD(tz,d){try{const f=new Intl.DateTimeFormat("en-US",{timeZone:tz,year:"numeric",month:"numeric",day:"numeric"}),p={};f.formatToParts(d).forEach(x=>p[x.type]=+x.value);return[p.year,p.month,p.day]}catch(e){return[d.getFullYear(),d.getMonth()+1,d.getDate()]}}
const NAMES={fajr:"الفجر",sunrise:"الشروق",dhuhr:"الظهر",asr:"العصر",maghrib:"المغرب",isha:"العشاء"};
const KEYS=["fajr","sunrise","dhuhr","asr","maghrib","isha"];
function dayTimes(city,off){const now=new Date(Date.now()+off*86400000),[y,m,d]=localYMD(city.tz,now),tz=tzOff(city.tz,new Date(Date.UTC(y,m-1,d,12))),t=times(y,m,d,city.lat,city.lon,tz,methodFor(city.cc)),base=Date.UTC(y,m-1,d),o={};
 KEYS.forEach(k=>{o[k]=base+(t[k]-tz)*3600000});return o}
function fmt(ms,tz){try{const s=new Intl.DateTimeFormat("ar-EG-u-nu-latn",{timeZone:tz,hour:"numeric",minute:"2-digit",hour12:true}).format(new Date(ms));return s}catch(e){return new Date(ms).toLocaleTimeString("ar-EG-u-nu-latn",{hour:"numeric",minute:"2-digit"})}}
let NXT=null;
function tickCD(){const e=g("pcd");if(!NXT||!U.city){e.hidden=true;return}const ms=NXT.t-Date.now();if(ms<=0){e.hidden=true;if(g("pg-prayer").classList.contains("on"))renderP();return}const m=Math.floor(ms/60000),h=Math.floor(m/60),mm=m%60;e.hidden=false;e.innerHTML='<span class="cdl">باقي على '+NXT.n+'</span><b class="cdt">'+(h>0?h+":"+String(mm).padStart(2,"0")+" ساعة":(m<1?"أقل من دقيقة":m+" دقيقة"))+"</b>"}
setInterval(tickCD,5000);
function renderP(){const c=U.city,L=g("plist");
 if(!c){g("pcn").textContent="اختر مدينتك";g("pcm").textContent="عشان المواقيت تطلع حسب بلدك";L.innerHTML='<div class="note">اضغط «تغيير» واختار مدينتك أو استخدم موقعك الحالي.</div>';return}
 g("pcn").textContent=c.n;g("pcm").textContent="الطريقة: "+MN[methodFor(c.cc)];
 const t=dayTimes(c,0),now=Date.now();let nxt=null;for(const k of KEYS){if(k!=="sunrise"&&t[k]>now){nxt=k;break}}
 if(!nxt){const t2=dayTimes(c,1);nxt="fajr";t.fajr=t2.fajr}
 NXT={t:t[nxt],n:NAMES[nxt]};tickCD();
 L.innerHTML=KEYS.map(k=>{const sun=k==="sunrise";return'<div class="prow'+(k===nxt?" next":"")+(sun?" sun":"")+'"><div class="pn">'+NAMES[k]+(k===nxt?"<small>القادمة</small>":"")+'</div><div class="pt">'+fmt(t[k],c.tz)+'</div>'+(sun?"":'<button type="button" class="bell'+(U.ad[k]?"":" off")+'" data-bell="'+k+'">'+(U.ad[k]?"🔔 أذان":"🔕 صامت")+'</button>')+'</div>'}).join("")}
g("plist").addEventListener("click",e=>{const b=e.target.closest("[data-bell]");if(!b)return;const k=b.dataset.bell;U.ad[k]=U.ad[k]?0:1;sv();renderP();pushAdhan()});
function pushAdhan(){try{if(!window.Android||!Android.setAdhan)return;const c=U.city;if(!c){Android.setAdhan("{\"t\":[]}");return}
 const L=[];for(let i=0;i<30;i++){const t=dayTimes(c,i);["fajr","dhuhr","asr","maghrib","isha"].forEach(k=>L.push([Math.round(t[k]),k,U.ad[k]?1:0]))}
 Android.setAdhan(JSON.stringify({t:L}))}catch(e){}}
/* اختيار المدينة */
function setCity(c){U.city=c;sv();pushAdhan();history.back();setTimeout(()=>{renderP()},50)}
let qt=null;g("cq").oninput=()=>{clearTimeout(qt);const q=g("cq").value.trim();if(q.length<2){g("cres").innerHTML="";return}qt=setTimeout(()=>search(q),450)};
async function search(q){g("cmsg2").textContent="جارٍ البحث…";
 try{const r=await fetch("https://geocoding-api.open-meteo.com/v1/search?count=10&language=ar&name="+encodeURIComponent(q)),j=await r.json(),a=j.results||[];
  g("cmsg2").textContent=a.length?"":"مفيش نتائج، جرب اسم تاني";
  g("cres").innerHTML="";a.forEach(x=>{const b=document.createElement("button");b.type="button";b.className="cres";const nm=[x.name,x.admin1].filter(Boolean).join("، ");b.innerHTML="<b></b><small></small>";b.firstChild.textContent=nm;b.lastChild.textContent=x.country||"";b.onclick=()=>setCity({n:nm+(x.country?" - "+x.country:""),lat:x.latitude,lon:x.longitude,tz:x.timezone||Intl.DateTimeFormat().resolvedOptions().timeZone,cc:x.country_code||""});g("cres").appendChild(b)})}
 catch(e){g("cmsg2").textContent="البحث محتاج إنترنت. جرب «استخدم موقعي الحالي» أو اتصل بالإنترنت."}}
const TZC={"Africa/Cairo":"EG","Asia/Riyadh":"SA","Asia/Dubai":"AE","Asia/Kuwait":"KW","Asia/Qatar":"QA","Asia/Bahrain":"BH","Asia/Muscat":"OM","Asia/Aden":"YE","Asia/Karachi":"PK","Asia/Kolkata":"IN","Asia/Dhaka":"BD","Africa/Khartoum":"SD","Asia/Damascus":"SY","Asia/Beirut":"LB","Asia/Baghdad":"IQ"};
window.__loc=function(lat,lon){clearTimeout(LOCT);g("cfix").hidden=true;const tz=Intl.DateTimeFormat().resolvedOptions().timeZone;g("cmsg2").textContent="";
 setCity({n:"موقعي الحالي",lat:lat,lon:lon,tz:tz,cc:TZC[tz]||(/^America\//.test(tz)?"US":"")})};
let LOCT=0;
window.__locFail=function(r){clearTimeout(LOCT);const M={off:"الموقع (GPS) مقفول في الموبايل. افتح الإعدادات وشغّله وارجع جرّب تاني.",perm:"إذن الموقع مرفوض للبرنامج. افتح إعدادات البرنامج وفعّل «الموقع»، أو ابحث باسم المدينة.",denied:"محتاج إذن الموقع عشان أحدد مدينتك. اضغط «استخدم موقعي الحالي» واسمح، أو ابحث باسم المدينة.",none:"مقدرتش أجيب موقعك. اطلع مكان مفتوح وجرّب تاني، أو ابحث باسم المدينة."};
 g("cmsg2").textContent=M[r]||M.none;const f=g("cfix");f.hidden=!(r==="off"||r==="perm");f.dataset.w=r||""};
g("cfix").onclick=()=>{try{Android.openLocSettings(g("cfix").dataset.w)}catch(e){}};
g("cgps").onclick=()=>{g("cfix").hidden=true;g("cmsg2").textContent="جارٍ تحديد الموقع…";clearTimeout(LOCT);LOCT=setTimeout(()=>window.__locFail("none"),70000);if(window.Android&&Android.requestLocation)Android.requestLocation();else if(navigator.geolocation)navigator.geolocation.getCurrentPosition(p=>window.__loc(p.coords.latitude,p.coords.longitude),()=>window.__locFail(),{timeout:15000});else window.__locFail()};
pushAdhan();
setInterval(()=>{if(g("pg-prayer").classList.contains("on"))renderP()},30000);
history.replaceState({p:"main"},"");
})();

setTimeout(()=>{if(document.body.classList.contains("cardmode")){document.documentElement.style.background="transparent";setTimeout(()=>{try{Android.close()}catch(e){}},120000)}},300);

/* Western-digit time picker: the native time input follows the phone's locale and shows Arabic-Indic digits */
(function(){
 const D=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,"value");
 const lab=v=>{const m=/^(\d{1,2}):(\d{2})/.exec(v||"");if(!m)return"--:--";let h=+m[1],mi=m[2];const ap=h>=12?"م":"ص";h=h%12||12;return h+":"+mi+" "+ap};
 let md=null,cur=null;
 function modal(){if(md)return md;md=document.createElement("div");md.id="tpm";md.hidden=true;
  const opt=(a,b,f)=>{let s="";for(let i=a;i<=b;i++)s+='<option value="'+i+'">'+f(i)+"</option>";return s};
  md.innerHTML='<div class="tpb"><div class="tpr"><select id="tph">'+opt(1,12,i=>String(i))+'</select><b>:</b><select id="tpmi">'+opt(0,59,i=>String(i).padStart(2,"0"))+'</select><select id="tpap"><option value="0">ص</option><option value="1">م</option></select></div><div class="tpa"><button type="button" id="tpok">تم</button><button type="button" id="tpno">إلغاء</button></div></div>';
  document.body.appendChild(md);
  md.querySelector("#tpno").onclick=()=>{md.hidden=true};
  md.addEventListener("click",e=>{if(e.target===md)md.hidden=true});
  md.querySelector("#tpok").onclick=()=>{const h=(+md.querySelector("#tph").value)%12+(+md.querySelector("#tpap").value)*12,m=+md.querySelector("#tpmi").value;
   cur.value=String(h).padStart(2,"0")+":"+String(m).padStart(2,"0");md.hidden=true;cur.dispatchEvent(new Event("input",{bubbles:true}));cur.dispatchEvent(new Event("change",{bubbles:true}))};
  return md};
 document.querySelectorAll('input[type="time"]').forEach(el=>{
  const v0=el.value;const b=document.createElement("button");b.type="button";b.className="tpick";el.parentNode.insertBefore(b,el.nextSibling);
  el.type="hidden";
  const upd=()=>{b.textContent=lab(D.get.call(el))};
  Object.defineProperty(el,"value",{get(){return D.get.call(el)},set(v){D.set.call(el,v);upd()},configurable:true});
  D.set.call(el,v0);upd();
  b.onclick=()=>{cur=el;const m=modal(),t=/^(\d{1,2}):(\d{2})/.exec(D.get.call(el))||[0,12,0];const h=+t[1];
   m.querySelector("#tph").value=String(h%12||12);m.querySelector("#tpmi").value=String(+t[2]);m.querySelector("#tpap").value=h>=12?"1":"0";m.hidden=false};
 });
})();

/* Juma card: mute toggle for the clip that plays by itself; mute lasts the whole night */
setTimeout(()=>{if(!document.body.classList.contains("cardmode")||!window.Android||!Android.jumaState)return;
 if(!/^ليلة الجمعة/.test(new URLSearchParams(location.search).get("t")||""))return;
 const bx=document.querySelector("#ov .ovbtns");if(!bx)return;const b=document.createElement("button");b.type="button";b.className="btn";b.id="jmt";bx.insertBefore(b,bx.firstChild);
 const lab=s=>{b.textContent=s===2?"الصوت مكتوم الليلة · تشغيل":"كتم الصوت الليلة"};
 const poll=()=>{try{lab(+Android.jumaState())}catch(e){}};
 b.onclick=()=>{try{lab(+Android.jumaToggle())}catch(e){}};
 poll()},500);

/* سطر المدة + مزامنة العدّ التنازلي مع المنبّه الحقيقي + زر تشغيل الذكر */
(function(){const E=id=>document.getElementById(id);
function ivText(){let m=null;try{m=getMin()}catch(e){}if(!m)return"";const n=Math.round(m*10)/10;
 if(n===1)return"التذكير كل دقيقة";if(n===2)return"التذكير كل دقيقتين";return"التذكير كل "+n+(n>=3&&n<=10?" دقائق":" دقيقة")}
function ivUpdate(){const e=E("ivl");if(e)e.textContent=ivText()}
["preset","mins"].forEach(i=>{const e=E(i);if(e){e.addEventListener("change",ivUpdate);e.addEventListener("input",ivUpdate)}});
ivUpdate();setTimeout(ivUpdate,400);
function nat(){try{return window.Android&&Android.isRunning?!!Android.isRunning():null}catch(e){return null}}
function syncRun(){const r=nat();if(r!==true)return;let nr=0;try{nr=+Android.nextRem()}catch(e){}
 if(!timer){const m=getMin();if(!m)return;const ms=m*60000;next=nr>Date.now()?nr:Date.now()+ms;
  timer=setInterval(()=>{if(Date.now()>=next){next=Date.now()+ms;if(!inQuiet())show()}},500);
  tick=setInterval(()=>{E("status").textContent="شغال · التنبيه القادم بعد "+fmt(next-Date.now())},500);
  E("status").textContent="شغال · التنبيه القادم بعد "+fmt(next-Date.now());
  E("go").textContent="إيقاف التذكير";E("go").classList.add("stop");document.body.classList.add("running")}
 else if(nr>Date.now())next=nr}
setTimeout(syncRun,300);setInterval(syncRun,5000);
document.addEventListener("visibilitychange",()=>{if(!document.hidden)syncRun()});window.addEventListener("focus",syncRun);
const sb=E("stb");if(sb){sb.onclick=()=>E("ringtap").click();
 const lab=()=>{sb.textContent=document.body.classList.contains("running")?"إيقاف الذكر":"تشغيل الذكر"};lab();new MutationObserver(lab).observe(document.body,{attributes:true,attributeFilter:["class"]})}
})();

/* مساحة تحت الصفحات = ارتفاع الشريط الفعلي + هامش */
(function(){const b=document.getElementById("bbar");if(!b)return;
const fit=()=>{if(document.body.classList.contains("cardmode"))return;document.body.style.paddingBottom=(b.offsetHeight+24)+"px"};
fit();window.addEventListener("resize",fit);setTimeout(fit,300);setTimeout(fit,1500)})();

/* مؤقت التذكير القادم لليلة الجمعة */
(function(){const E=id=>document.getElementById(id);let tgt=0,nn=0;
function fb(){const jm=(E("jm")&&E("jm").value||"18:00").split(":"),h=+jm[0]||0,m=+jm[1]||0,n=new Date(),t=new Date(n);t.setHours(h,m,0,0);const add=((4-n.getDay())+7)%7;t.setDate(n.getDate()+add);if(t<=n)t.setDate(t.getDate()+7);return t.getTime()}
function sync(){const on=E("jon")&&E("jon").checked;E("jcd").hidden=!on;if(!on)return;let t=0;
 try{if(window.Android&&Android.nextJuma){t=+Android.nextJuma();nn=Android.nextJumaN?+Android.nextJumaN():0}}catch(e){}
 if(!(t>Date.now())){t=fb();nn=0}tgt=t}
function pad(x){return String(x).padStart(2,"0")}
function tickJ(){const on=E("jon")&&E("jon").checked;E("jcd").hidden=!on;if(!on)return;
 if(!(tgt>Date.now()))sync();const ms=tgt-Date.now();if(!(ms>0)){E("jcdt").textContent="--";E("jcdn").textContent="";return}
 const s=Math.floor(ms/1000),d=Math.floor(s/86400),h=Math.floor(s%86400/3600),mi=Math.floor(s%3600/60),ss=s%60;
 E("jcdt").textContent=(d>0?d+" يوم  ":"")+pad(h)+":"+pad(mi)+":"+pad(ss);
 E("jcdn").textContent=nn>=1&&nn<=10?"التذكير رقم "+nn+" من 10":"أول تذكير بعد مغرب الخميس"}
["jon","jm"].forEach(i=>E(i)&&E(i).addEventListener("change",()=>setTimeout(()=>{sync();tickJ()},400)));
sync();tickJ();setInterval(tickJ,1000);setInterval(sync,5000);document.addEventListener("visibilitychange",()=>{if(!document.hidden){sync();tickJ()}});window.addEventListener("focus",()=>{sync();tickJ()});
})();

/* داخل التطبيق الصوت كله من الجزء الأصلي (مرة واحدة)، فنقفل أي صوت داخل الصفحة */
(function(){if(!(window.Android&&Android.isRunning))return;
try{AUD.pause();AUD.play=function(){return Promise.resolve()}}catch(e){}
try{chime=function(){}}catch(e){}try{speak=function(){}}catch(e){}try{tts=function(){}}catch(e){}try{sound=function(){}}catch(e){}
try{window.speechSynthesis&&speechSynthesis.cancel()}catch(e){}})();
