async function cardPNG(t,x,s){
 try{await document.fonts.load('800 60px Cairo');await document.fonts.load('600 40px Cairo')}catch(e){}
 const W=1080,H=1920,c=document.createElement("canvas");c.width=W;c.height=H;
 const g=c.getContext("2d"),F='Cairo,"Segoe UI",Tahoma,sans-serif';
const TH=document.documentElement.getAttribute("data-theme")||"emerald";
 const PAL={emerald:{b0:"#0f3d24",b1:"#06200f",b2:"#04180c",f1:"rgba(214,178,90,.75)",f2:"rgba(214,178,90,.3)",gold:"#e6c87f",title:"#f6e7bb",body:"#efd79a",rule:"rgba(214,178,90,.65)",logo:"rgba(214,178,90,.8)",foot:"#9dc3a6"},
 night:{b0:"#16245a",b1:"#0a1230",b2:"#060a1e",f1:"rgba(214,178,90,.75)",f2:"rgba(214,178,90,.3)",gold:"#e6c87f",title:"#f6e7bb",body:"#eaf0ff",rule:"rgba(214,178,90,.65)",logo:"rgba(214,178,90,.8)",foot:"#8fa3c8"},
 light:{b0:"#fbf6ea",b1:"#f6efe2",b2:"#ece2cc",f1:"rgba(18,96,58,.7)",f2:"rgba(18,96,58,.3)",gold:"#12603a",title:"#08301d",body:"#0d3a22",rule:"rgba(18,96,58,.6)",logo:"rgba(18,96,58,.8)",foot:"#5f7d69"}};
 const P=PAL[TH]||PAL.emerald;
 g.direction="rtl";g.textAlign="center";g.textBaseline="middle";
 const bg=g.createRadialGradient(540,0,0,540,300,1900);bg.addColorStop(0,P.b0);bg.addColorStop(.6,P.b1);bg.addColorStop(1,P.b2);
 g.fillStyle=bg;g.fillRect(0,0,W,H);
 g.lineWidth=5;g.strokeStyle=P.f1;g.strokeRect(34,34,W-68,H-68);
 g.lineWidth=2;g.strokeStyle=P.f2;g.strokeRect(56,56,W-112,H-112);
 const wrapL=(txt,font,maxW)=>{g.font=font;const L=[];let cur="";for(const w of txt.split(/\s+/)){const tt=cur?cur+" "+w:w;if(g.measureText(tt).width>maxW&&cur){L.push(cur);cur=w}else cur=tt}if(cur)L.push(cur);return L};
 g.fillStyle=P.gold;
 const ay="إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ ۚ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا";
 const al=wrapL(ay,'700 44px '+F,860);al.forEach((l,i)=>g.fillText(l,540,170+i*78));
 let ty=170+al.length*78+90;
 let ts=84;g.font='800 '+ts+'px '+F;while(g.measureText(t).width>640&&ts>36){ts-=2;g.font='800 '+ts+'px '+F}
 g.fillStyle=P.title;g.fillText(t,540,ty);
 const tw=g.measureText(t).width/2;g.fillStyle=P.rule;g.fillRect(540+tw+24,ty,110,3);g.fillRect(540-tw-24-110,ty,110,3);
 const dy=ty+70;g.fillRect(150,dy,780,3);g.fillStyle=P.gold;g.beginPath();g.arc(540,dy+1,9,0,7);g.fill();
 const BW=860,BY=dy+60,BH=1560-BY;let fs=84,lh=0,lines=[];
 const wrap=()=>{lh=fs*1.85;lines=wrapL(x,'800 '+fs+'px '+F,BW)};
 wrap();while(lines.length*lh>BH&&fs>30){fs-=3;wrap()}
 g.font='800 '+fs+'px '+F;g.fillStyle=P.body;const y0=BY+BH/2-(lines.length-1)*lh/2;lines.forEach((ln,i)=>g.fillText(ln,540,y0+i*lh));
 let img=null;const el=document.querySelector(".logo");
 if(el){const m=/url\(["']?([^"')]+)["']?\)/.exec(getComputedStyle(el).backgroundImage);if(m)img=await new Promise(r=>{const i=new Image();i.onload=()=>r(i);i.onerror=()=>r(null);i.src=m[1]})}
 if(img){const lw=150,lH=150,lx=540-lw/2,ly=1600,k=Math.max(lw/img.width,lH/img.height),dw=img.width*k,dh=img.height*k;
  g.save();g.beginPath();g.roundRect?g.roundRect(lx,ly,lw,lH,32):g.rect(lx,ly,lw,lH);g.clip();g.drawImage(img,lx+(lw-dw)/2,ly+(lH-dh)/2,dw,dh);g.restore();
  g.beginPath();g.roundRect?g.roundRect(lx,ly,lw,lH,32):g.rect(lx,ly,lw,lH);g.lineWidth=4;g.strokeStyle=P.logo;g.stroke()}
 g.fillStyle=P.foot;g.font='600 38px '+F;g.fillText("صلوات الفتوحات على نبينا سيد السادات",540,1800);
 if(s){g.fillStyle=P.gold;g.font='700 34px '+F;g.fillText(s,540,1852)}
 return c.toDataURL("image/png")
}
