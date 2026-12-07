package com.salawat.reminder;
import android.app.*;import android.content.*;import android.media.AudioAttributes;import android.net.Uri;import android.os.Build;import org.json.*;import java.util.Calendar;
public class Sched{
 static SharedPreferences P(Context c){return c.getSharedPreferences("p",0);}
 static void channels(Context c){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
  for(String o:new String[]{"rem","remnv","ist","juma","adhan","mute","rem2","remnv2","ist2c","adhan2","rem3","remnv3","ist3c","adhan3","remq","remqnv"}){try{nm.deleteNotificationChannel(o);}catch(Exception e){}}
  /* 34: قناة جديدة بمعرّف جديد — القناة القديمة لو اتعملت بأهمية أقل مش ممكن تترفع تاني */
  mkq(nm,"remq2","تذكير الصلاة على النبي",true);
  mkq(nm,"remqnv2","تذكير الصلاة (بدون اهتزاز)",false);
  mkq(nm,"istq","ساعة استجابة",true);
  mkq(nm,"adhnq","تنبيه الصلاة الصامت",false);
  mkq(nm,"taskq","المهام",true);
  mk(nm,"juma2","ليلة الجمعة",Uri.parse("android.resource://"+c.getPackageName()+"/"+R.raw.juma),aa);
  mk(nm,"adhan4","الأذان (الصوت من التطبيق)",null,null);
  mk(nm,"juma3","ليلة الجمعة (الصوت من التطبيق)",null,null);
  mk(nm,"mute2","تنبيهات بدون صوت",null,null);
 }
 static void mkq(NotificationManager nm,String id,String n,boolean vib){
  NotificationChannel ch=new NotificationChannel(id,n,NotificationManager.IMPORTANCE_HIGH);
  ch.setSound(null,null);ch.enableVibration(vib);ch.setShowBadge(true);ch.enableLights(true);ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);nm.createNotificationChannel(ch);
 }
 static void mk(NotificationManager nm,String id,String n,Uri snd,AudioAttributes aa){
  if(nm.getNotificationChannel(id)!=null)return;
  NotificationChannel ch=new NotificationChannel(id,n,NotificationManager.IMPORTANCE_HIGH);
  ch.setSound(snd,aa);ch.enableVibration(snd!=null&&!id.equals("remnv3"));ch.setShowBadge(true);ch.enableLights(true);ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);nm.createNotificationChannel(ch);
 }
 static PendingIntent pi(Context c,int code,String act,int extra){
  Intent i=new Intent(c,Alarm.class).setAction(act).putExtra("n",extra);
  return PendingIntent.getBroadcast(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static void at(Context c,int code,String act,long t,int extra){
  if(code==1&&"REMIND".equals(act))P(c).edit().putLong("nextRem",t).apply();
  if(code==3&&"JUMA".equals(act))P(c).edit().putLong("nextJuma",t).putInt("nextJumaN",extra).apply();
  AlarmManager am=c.getSystemService(AlarmManager.class);PendingIntent p=pi(c,code,act,extra);
  try{if(am.canScheduleExactAlarms())am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,p);else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,p);}
  catch(SecurityException e){am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,p);}
 }
 static void cancel(Context c,int code,String act){c.getSystemService(AlarmManager.class).cancel(pi(c,code,act,0));}
 static boolean pending(Context c,int code,String act){return PendingIntent.getBroadcast(c,code,new Intent(c,Alarm.class).setAction(act),PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE)!=null;}
 static void all(Context c){all(c,true);}
 static void all(Context c,boolean force){
  SharedPreferences p=P(c);
  if(p.getBoolean("run",false)){if(force||!pending(c,1,"REMIND"))at(c,1,"REMIND",System.currentTimeMillis()+(long)(p.getFloat("mins",5)*60000),0);} else cancel(c,1,"REMIND");
  if(force||!pending(c,2,"IST")||!pending(c,5,"IST2"))ist(c);
  if(force||!pending(c,3,"JUMA"))juma(c,0);
  if(force||!pending(c,4,"ADHAN"))adhan(c);
  heal(c,force);
 }
 /** 71: منبّه صيانة كل 6 ساعات — لو سلسلة الأذان وقفت لأي سبب، بيرجع يسلّحها من غير ما أحمد يفتح البرنامج. */
 static void heal(Context c,boolean force){
  if(!force&&pending(c,10,"HEAL"))return;
  try{c.getSystemService(AlarmManager.class).setInexactRepeating(AlarmManager.RTC_WAKEUP,System.currentTimeMillis()+1800000L,6*3600000L,pi(c,10,"HEAL",0));}catch(Exception e){}
 }
 static final String[] PN={"fajr","dhuhr","asr","maghrib","isha"};
 static final String[] PA={"الفجر","الظهر","العصر","المغرب","العشاء"};
 static JSONArray adh(Context c){try{return new JSONObject(P(c).getString("adhan","{\"t\":[]}")).getJSONArray("t");}catch(Exception e){return new JSONArray();}}
 /** schedules the first prayer entry after the last fired one (or now) */
 static void adhan(Context c){
  SharedPreferences p=P(c);JSONArray a=adh(c);long last=p.getLong("adl",0),now=System.currentTimeMillis(),min=Math.max(last,now-60000);
  /* 71: بنسلّح الـ3 مواقيت الجاية مش واحدة بس — لو واحد ضاع (النظام قتل العملية أو الألارم اتأخر)
     اللي بعده بيفضل شغال ويعيد تسليح السلسلة، بدل ما الأذان يقف لحد ما أحمد يفتح البرنامج. */
  int[] codes={4,7,8};long prev=min;
  for(int k=0;k<codes.length;k++){
   long nb=Long.MAX_VALUE;
   try{for(int i=0;i<a.length();i++){long t=a.getJSONArray(i).getLong(0);if(t>prev&&t<nb)nb=t;}}catch(Exception e){}
   if(nb==Long.MAX_VALUE){cancel(c,codes[k],"ADHAN");if(k==0)break;continue;}
   at(c,codes[k],"ADHAN",nb,0);prev=nb;
  }
 }
 static void fireAdhan(Context c){
  try{SharedPreferences p=P(c);JSONArray a=adh(c);long last=p.getLong("adl",0),now=System.currentTimeMillis(),pick=0;String key="";int bell=1;
  try{for(int i=0;i<a.length();i++){JSONArray e=a.getJSONArray(i);long t=e.getLong(0);if(t>last&&t<=now+5000&&t>=now-10*60000&&t>pick){pick=t;key=e.getString(1);bell=e.getInt(2);}}}catch(Exception e){}
  if(pick>0){p.edit().putLong("adl",pick).apply();String nm="";for(int i=0;i<PN.length;i++)if(PN[i].equals(key))nm=PA[i];
   /* 39: دعاء بعد الأذان على كارت الأذان فقط — بنصه كما أرسله أحمد */
   String dua="اللهم رب هذه الدعوة التامة، والصلاة القائمة، آت محمداً الوسيلة والفضيلة، وابعثه مقاماً محموداً الذي وعدته انك لا تخلف الميعاد";
   notify(c,4,bell==1?"adhan":"mute","حان الآن موعد أذان "+nm,"حيّ على الصلاة ﷺ\n\n"+dua,-1);}
  }catch(Throwable t){}finally{adhan(c);}
 }
 static long nextDay(int dow,int minOfDay,boolean strictlyAfterNow,int[] days){
  Calendar now=Calendar.getInstance();
  for(int add=0;add<8;add++){Calendar t=(Calendar)now.clone();t.add(Calendar.DAY_OF_YEAR,add);
   boolean ok=false;for(int d:days)if(t.get(Calendar.DAY_OF_WEEK)==d)ok=true;if(!ok)continue;
   t.set(Calendar.HOUR_OF_DAY,minOfDay/60);t.set(Calendar.MINUTE,minOfDay%60);t.set(Calendar.SECOND,0);t.set(Calendar.MILLISECOND,0);
   if(t.getTimeInMillis()>now.getTimeInMillis()+1000)return t.getTimeInMillis();}
  return now.getTimeInMillis()+86400000L;
 }
 /** صفوف المواقيت المتاحة من اللي حسبته الصفحة: {الوقت, النوع} */
 static long[][] istRows(Context c){
  JSONArray a=adh(c);long[][] out=new long[a.length()][];
  try{for(int i=0;i<a.length();i++){JSONArray e=a.getJSONArray(i);String k=e.getString(1);
    long kind=-1;if("asr".equals(k))kind=IstWin.ASR;else if("maghrib".equals(k))kind=IstWin.MAGHRIB;
    if(kind<0)continue;out[i]=new long[]{e.getLong(0),kind};}}
  catch(Exception e){}
  return out;
 }
 /** نافذة ساعة الاستجابة من المواقيت المحسوبة، وإلا من وقت العصر اليدوي في الإعدادات */
 static long[] istWin(Context c,long notBefore){
  long[][] rows=istRows(c);
  long[] w=IstWin.pick(rows,notBefore);
  if(w!=null)return w;
  int ia=P(c).getInt("ia",900);
  long t=nextDay(0,ia,true,IstWin.DAYS);
  while(t<notBefore)t+=7*86400000L;
  return new long[]{t,t+IstWin.length(rows)};
 }
 /** 73: نافذة يوم واحد محدد (الأربعاء أو الجمعة) — للعدّادين المنفصلين في القايمة. */
 static long[] istWinOn(Context c,long notBefore,int dow){
  long[][] rows=istRows(c);
  long[] w=IstWin.pickOn(rows,notBefore,dow);
  if(w!=null)return w;
  int ia=P(c).getInt("ia",900);
  long t=nextDay(0,ia,true,new int[]{dow});
  while(t<notBefore)t+=7*86400000L;
  return new long[]{t,t+IstWin.length(rows)};
 }
/** يجدول تنبيه بداية الساعة وتذكير وسطها. */
 static void ist(Context c){SharedPreferences p=P(c);
  if(!p.getBoolean("ion",true)){cancel(c,2,"IST");cancel(c,5,"IST2");return;}
  long now=System.currentTimeMillis();long[] w=istWin(c,now-60000L);
  at(c,2,"IST",w[0],0);
  long mid=IstWin.mid(w);
  if(mid>now+60000L)at(c,5,"IST2",mid,0);else cancel(c,5,"IST2");
 }
 /** بداية ساعة الاستجابة: إشعار + الصوت، وبعدها يجدول الوسط والنافذة اللي بعدها. */
 static void fireIst(Context c){
  SharedPreferences p=P(c);
  if(!p.getBoolean("ion",true))return;
  long now=System.currentTimeMillis();
  long[] w=istWin(c,now-10*60000L);
  /* 69: لو الأذان هيشتغل دلوقتي، إشعار ساعة استجابة يستنى لما الصوت يخلص (طلب أحمد: «تظهر بعد الأذان علطول»).
     لو مفيش أذان (مكتوم، أو الصلاة ساكتة، أو مفيش صوت) يطلع على طول — مايستناش حاجة مش هتيجي. */
  long wait=adhanWait(c,now);
  if(wait>0L)at(c,6,"ISTPOST",now+wait+400L,0);else postIst(c);
  long mid=IstWin.mid(w);
  if(mid>now+60000L)at(c,5,"IST2",mid,0);
  long[] nx=istWin(c,w[0]+60000L);
  at(c,2,"IST",nx[0],0);
 }
 /** إشعار ساعة استجابة (الصوت + الكارت) — بيتنادى على طول أو بعد ما الأذان يخلص. */
 static void postIst(Context c){
  try{
   SharedPreferences p=P(c);
   if(!p.getBoolean("ion",true))return;
   if(quiet(p))return;
   notify(c,2,"ist","ساعة استجابة","وقال ربكم ادعوني أستجب لكم",-1);
  }catch(Throwable t){}
 }
 /** مدة صوت الأذان اللي هيشتغل (ملف أحمد أو ملف التطبيق)، صفر لو مش معروف. */
 static int adhanDur(Context c){
  android.media.MediaPlayer m=null;
  try{
   m=new android.media.MediaPlayer();
   String cp=customPath(c);
   if(cp!=null)m.setDataSource(cp);
   else{android.content.res.AssetFileDescriptor f=c.getResources().openRawResourceFd(adhanRes(c));
    m.setDataSource(f.getFileDescriptor(),f.getStartOffset(),f.getLength());f.close();}
   m.prepare();return m.getDuration();
  }catch(Throwable t){return 0;}
  finally{try{if(m!=null)m.release();}catch(Throwable t){}}
 }
 /** كام ملي ثانية نستنى لحد ما أذان الوقت ده يخلص؟ صفر لو مفيش أذان هيشتغل. */
 static long adhanWait(Context c,long now){
  try{
   SharedPreferences p=P(c);
   if(p.getBoolean("mute",false))return 0;
   JSONArray a=adh(c);long t=0;int bell=0;
   for(int i=0;i<a.length();i++){JSONArray e=a.getJSONArray(i);long tt=e.getLong(0);
    if(tt>=now-10*60000L&&tt<=now+5000L){t=tt;bell=e.getInt(2);}}
   if(t==0||bell!=1)return 0;
   int dur=adhanDur(c);
   if(dur<=0)return 0;
   long left=t+dur-now;
   return left>1500L?left:0;
  }catch(Throwable t){return 0;}
 }
 /** تذكير وسط الساعة مرة واحدة. */
 static void fireIst2(Context c){
  SharedPreferences p=P(c);
  if(!p.getBoolean("ion",true))return;
  if(quiet(p))return;
  notify(c,2,"ist","ساعة استجابة (تذكير)","وقال ربكم ادعوني أستجب لكم",-1);
 }
 static void juma(Context c,int n){SharedPreferences p=P(c);
  if(!p.getBoolean("jon",true)){cancel(c,3,"JUMA");return;}
  if(n>0&&n<=10){at(c,3,"JUMA",System.currentTimeMillis()+3600000L,n);return;}
  long jm=jumaMaghrib(c);
  if(jm<=0)jm=nextDay(0,p.getInt("jm",1080),true,new int[]{Calendar.THURSDAY});
  at(c,3,"JUMA",jm,1);}
 /** 72: ليلة الجمعة بتبدأ بعد مغرب الخميس من المواقيت المحسوبة نفسها، مش من وقت ثابت (كان 18:00
     فكان العداد متأخر عن المغرب بحوالي ساعة في الشتا). لو الجدول مفيهوش مغرب خميس نرجع للوقت المحفوظ. */
 static long jumaMaghrib(Context c){
  JSONArray a=adh(c);long now=System.currentTimeMillis(),best=Long.MAX_VALUE;
  try{for(int i=0;i<a.length();i++){JSONArray e=a.getJSONArray(i);long t=e.getLong(0);
   if(t<=now+60000L||t>=best)continue;
   if(!"maghrib".equals(e.getString(1)))continue;
   Calendar k=Calendar.getInstance();k.setTimeInMillis(t);
   if(k.get(Calendar.DAY_OF_WEEK)==Calendar.THURSDAY)best=t;}}catch(Exception e){}
  return best==Long.MAX_VALUE?0:best;
 }
 static boolean quiet(SharedPreferences p){
  Calendar n=Calendar.getInstance();int m=n.get(Calendar.HOUR_OF_DAY)*60+n.get(Calendar.MINUTE);
  return Rest.in(p.getBoolean("qon",false),p.getInt("qf",1380),p.getInt("qt",0),m);}
 static boolean inCall(Context c){try{int m=c.getSystemService(android.media.AudioManager.class).getMode();
  return m==android.media.AudioManager.MODE_IN_CALL||m==android.media.AudioManager.MODE_IN_COMMUNICATION||m==android.media.AudioManager.MODE_RINGTONE;}catch(Exception e){return false;}}
 /** how long a deferred notification stays worth playing after its time (ms) */
 static long maxAge(int id){return id==1?3*3600000L:id==2?3600000L:id==3?1200000L:600000L;}
 static void defer(Context c,int id,String chan,String title,String body,int card){
  try{P(c).edit().putString("pend"+id,new JSONObject().put("t",System.currentTimeMillis()).put("c",chan).put("ti",title).put("b",body).put("k",card).toString()).apply();}catch(Exception e){}
  at(c,9,"CALLCHK",System.currentTimeMillis()+20000,0);
 }
 /** called every 20 s while something is deferred: wait while the call lasts, then play each kind once */
 static void flush(Context c){
  SharedPreferences p=P(c);long now=System.currentTimeMillis();boolean wait=false;
  boolean call=inCall(c);
  for(int id=1;id<=4;id++){String j=p.getString("pend"+id,null);if(j==null)continue;
   try{JSONObject o=new JSONObject(j);boolean fresh=now-o.getLong("t")<=maxAge(id);
    if(!fresh){p.edit().remove("pend"+id).apply();continue;}
    if(call){wait=true;continue;}
    p.edit().remove("pend"+id).apply();
    if(id!=4&&quiet(p))continue;
    notify(c,id,o.getString("c"),o.getString("ti"),o.getString("b"),o.getInt("k"));
   }catch(Exception e){p.edit().remove("pend"+id).apply();}}
  if(wait)at(c,9,"CALLCHK",now+20000,0);
 }
 /* 50: صوت تذكير «صلّي على محمد» — r1 = الصوت القديم (speak.mp3)، r2 = «يا نور السماء» 14 ثانية.
    الاختيار محفوظ في نفس prefs البرنامج، والافتراضي r1 زي ما كان. */
 static final String RS_K="rsnd";
 static String remSound(Context c){String k=P(c).getString(RS_K,"r1");return "r2".equals(k)?"r2":"r1";}
 static void remSound(Context c,String k){P(c).edit().putString(RS_K,"r2".equals(k)?"r2":"r1").apply();}
 static int remRes(String k){return "r2".equals(k)?R.raw.noor:R.raw.speak;}
 static int remRes(Context c){return remRes(remSound(c));}
 /** 78: الشاشة مولّعة والجهاز مفتوح؟ ساعتها الفتح المباشر هو اللي بيشتغل، و«ملء الشاشة» مابيشتغلش.
     لو الشاشة مطفية أو فيه قفل، «ملء الشاشة» هو اللي بيفتح لوحده — والاتنين مع بعض = كارتين. */
 static boolean canStartDirect(Context c){
  try{
   android.os.PowerManager pm=(android.os.PowerManager)c.getSystemService(Context.POWER_SERVICE);
   if(pm!=null&&!pm.isInteractive())return false;
   android.app.KeyguardManager km=(android.app.KeyguardManager)c.getSystemService(Context.KEYGUARD_SERVICE);
   if(km!=null&&km.isKeyguardLocked())return false;
   /* 96: برنامجنا في الخلفية؟ النظام بيمنع فتح الشاشات من الخلفية إلا بإذن «العرض فوق التطبيقات».
      لو الإذن مش موجود بنرجع false عشان «ملء الشاشة» يشتغل بدل محاولة فاشلة. */
   if(!MainActivity.appFg){try{if(!android.provider.Settings.canDrawOverlays(c))return false;}catch(Throwable t){return false;}}
   return true;
  }catch(Throwable t){return true;}
 }
 static String lastPost="";static long lastPostAt=0;
 /* 90: ميعاد الاختفاء المتفق عليه لأي إشعار ليه 5 ثواني (تذكير / ساعة استجابة / ليلة الجمعة). */
 static volatile int lnId=-1;static volatile long lnTimeoutAt;
 static final android.os.Handler dh=new android.os.Handler(android.os.Looper.getMainLooper());
 /* 93: كارت التذكير بيتفتح بس لما مفيش أي كارت حي على الشاشة.
    - فيه كارت حي؟ الصلاة الجديدة بتتبدّل جواه في نفس الكارت (onNewIntent/swap)، مفيش فتح خالص.
    - الكارت لسه بيتقفل؟ بنستنى لحد ما نافذته تختفي خلاص (isDestroyed) وبعدها بنفتح الجديد،
      عشان مايبقاش فيه كارتين في نفس اللحظة ومايفضلش قديم مستخبي تحت الجديد.
    - الصلوات اللي بتيجي وهي مستنية بتتجمع في خانة واحدة: آخر صلاة هي اللي تفتح. */
 static final android.os.Handler chd=new android.os.Handler(android.os.Looper.getMainLooper());
 static Runnable chr;static Context chc;static int chk,chTries,chnid;static String cht,chx;

 /** 94: «حسنا» بتلغي أي فتح مستني في الخانة — الكارت مايرجعش يفتح تاني بعد ما أحمد يقفله. */
 static void dropHeld(){if(chr!=null){chd.removeCallbacks(chr);chr=null;}}

 /* 94: آخر كارت اتقفل بإيد أحمد. أي محاولة تفتح نفس الصلاة في خلال ثانيتين بعدها بتتجاهل
    (البانر بيفضل زي ما هو) — عشان ضغطة «حسنا» واحدة تقفله نهائي. */
 static int closedCard=-99;static long closedAt=0L;
 static void markClosed(int card){closedCard=card;closedAt=System.currentTimeMillis();dropHeld();}

 static void openCardWhenClear(Context c,int card,String t,String x,int nid){
  chc=c.getApplicationContext();chk=card;cht=t;chx=x;chnid=nid;chTries=0;
  if(chr!=null)chd.removeCallbacks(chr);
  chr=()->{
   if(chk==closedCard&&System.currentTimeMillis()-closedAt<2000L){chr=null;return;}
   MainActivity h=MainActivity.cardHost;
   boolean live=h!=null&&(h instanceof CardActivity)&&!h.isFinishing()&&!h.isDestroyed();
   if(live&&MainActivity.cardResumed&&MainActivity.replaceCard(chk,cht,chx)){chr=null;return;}
   /* 96: كارت حي بس مش قدام أحمد (ورا تطبيق تاني) → بنجيب الكارت قدام بالصلاة الجديدة،
      مش بنكتب في كارت مستخبي. singleInstance بتخلي ده onNewIntent على نفس الكارت. */
   if(live&&!MainActivity.cardResumed){
    try{Intent ci=new Intent(chc,CardActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("card",chk).putExtra("nid",chnid);
     if(chk<0){ci.putExtra("t",cht).putExtra("x",chx);}chc.startActivity(ci);}catch(Exception e){}
    chr=null;return;}
   if(live){try{h.finish();}catch(Throwable e){}}
   /* لسه فيه نافذة قديمة؟ نستنى شوية (بحد أقصى ~3 ثواني) وبعدين نفتح */
   if(h!=null&&!h.isDestroyed()){if(chTries++<30){chd.postDelayed(chr,100L);return;}}
   try{Intent ci=new Intent(chc,CardActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("card",chk).putExtra("nid",chnid);
    if(chk<0){ci.putExtra("t",cht).putExtra("x",chx);}chc.startActivity(ci);}catch(Exception e){}
   chr=null;};
  chd.postDelayed(chr,0L);
 }
 static void notify(Context c,int id,String chan,String title,String body,int card){
  /* 79: نفس التنبيه (نفس النوع ونفس النص) في خلال 3 ثواني = حدث واحد اتنادى مرتين — مفيش إشعار تاني */
  String fp=id+"|"+chan+"|"+title+"|"+body;
  if(fp.equals(lastPost)&&System.currentTimeMillis()-lastPostAt<3000L)return;
  lastPost=fp;lastPostAt=System.currentTimeMillis();
  if(inCall(c)){defer(c,id,chan,title,body,card);return;}
  SharedPreferences p=P(c);boolean mu=p.getBoolean("mute",false);
  channels(c);
  /* 38: رجّعنا سلوك 1.24 بالكامل — كارت أي تنبيه (تذكير/جمعة/استجابة/أذان) مايقفلش صوته.
     الإيقاف بقى على زرار «إيقاف الصوت» في الإشعار وعلى صفحة الأذان، مش على فتح الكارت. */
  Intent i=new Intent(c,CardActivity.class).putExtra("card",card).putExtra("nid",id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
  /* 87: كارت التذكير لما يبان بيشيل بانر الإشعار (والنص والقناة ووقت الاختفاء مايتغيروش) */
  /* 79: نفس الإضافات بالظبط في الطريقين. قبل كده «ملء الشاشة» كان من غير t/x والفتح المباشر معاه،
     فالبصمة تختلف، فالكارت اللي بيتبني من التاني بيتحسب «محتوى جديد» ويتعاد تحميله ويطفى ويولّع. */
  if(card<0){i.putExtra("t",title).putExtra("x",body);}
  PendingIntent pi=PendingIntent.getActivity(c,100+id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String base=(mu||(chan.equals("rem")&&!p.getBoolean("snd",true)))?"mute":(chan.equals("rem")&&!p.getBoolean("vib",true)?"remnv":chan);
  if(chan.equals("adhan")&&p.getBoolean("silent",false))base="sadhn";
  String ch=base.equals("rem")?"remq2":base.equals("remnv")?"remqnv2":base.equals("ist")?"istq":base.equals("juma")?"juma3":base.equals("mute")?"mute2":base.equals("adhan")?"adhan4":base.equals("sadhn")?"adhnq":base.equals("task")?"taskq":base+"3";
  Notification.Builder b=new Notification.Builder(c,ch).setSmallIcon(R.drawable.ic_stat_logo).setLargeIcon(android.graphics.BitmapFactory.decodeResource(c.getResources(),R.drawable.logo)).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setAutoCancel(true).setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(pi).setWhen(System.currentTimeMillis()).setShowWhen(true).setOnlyAlertOnce(false).setPriority(Notification.PRIORITY_MAX);
  /* 79: طريق فتح واحد بس لكل تنبيه، ومفيش فتح خالص لو نفس المحتوى ظاهر على الشاشة:
     - نفس المحتوى ظاهر → لا «ملء الشاشة» ولا فتح مباشر
     - الشاشة مولّعة والجهاز مفتوح → فتح مباشر بس
     - الشاشة مطفية أو مقفول → «ملء الشاشة» بس
     أي اتنين مع بعض معناه فتحين، والثاني بيعيد تحميل الكارت = رعشة. */
  /* 89: كارت واحد بس، وطريق فتح واحد بس زي 78. لو فيه كارت مفتوح، الصلاة الجديدة بتبعتله على نفس الكارت:
     هو يقفل نفسه والكارت الجديد يفتح مكانه بنصه الجديد فورًا، حتى لو أحمد ماضغطش «حسنا».
     مش بنستنى ضغطة، ومفيش كارت تاني بيتفتح في نفس الوقت. */
  /* 91: كارت مفتوح على الشاشة؟ مفيش فتح خالص ومفيش «ملء الشاشة» — الصلاة الجديدة بتروح للكارت المفتوح
     يبدّلها في نفس الكارت. لو مفيش كارت حي، ساعتها بس بنفتح كارت جديد، وبطريق واحد بس. */
  boolean showCard=!base.equals("mute")&&!base.equals("sadhn");
  MainActivity cardHostNow=MainActivity.cardHost;
  /* 96: «كارت مفتوح» = كارت حي وقدام أحمد فعلًا. كارت حي مستخبي ورا تطبيق تاني مش كارت مفتوح،
     وإلا الصلاة كانت بتتكتب في كارت مش باين والشاشة تفضل على البانر بس. */
  boolean cardOpen=showCard&&cardHostNow!=null&&(cardHostNow instanceof CardActivity)&&!cardHostNow.isFinishing()&&!cardHostNow.isDestroyed()&&MainActivity.cardResumed;
  /* 92: الكارت المفتوح بياخد الصلاة الجديدة الأول. لو ما استقبلهاش (صفحة لسه بتفتح، أو الكارت بيتقفل)
     بنعتبرها لسه محتاجة كارت — و«ملء الشاشة» بيفتحها. */
  boolean swapped=cardOpen&&MainActivity.replaceCard(card,title,body);
  if(showCard&&!swapped&&!canStartDirect(c)){
   /* 96: «ملء الشاشة» بيتبعت مرة واحدة بس (FLAG_ONE_SHOT) — مايقدرش يعيد فتح الكارت بعد «حسنا». */
   PendingIntent fsi=PendingIntent.getActivity(c,300+id,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_ONE_SHOT);
   b.setFullScreenIntent(fsi,true);}
  /* 67: الإشعار بيقعد 5 ثواني من لحظة ما يطلع، وبعدها يتشال لوحده من غير ما أحمد يلمسه.
     التذكير وساعة استجابة وليلة الجمعة بس. الأذان والمهام سايبينهم زي ما هم: زرار «إيقاف الصوت»
     في الأذان لازم يفضل موجود طول ما الصوت شغال. */
  if("rem".equals(chan)||"ist".equals(chan)||"juma".equals(chan))b.setTimeoutAfter(5L*1000L);
  /* 45: زرار «إيقاف الصوت» في إشعار صلوات الفتوحات بيظهر 5 ثواني وبعدين يتشال من الإشعار لوحده.
     باقي الإشعارات (الأذان / ليلة الجمعة / ساعة استجابة / المهام) الزرار فيها زي ما هو. */
  /* 53: زرار «إيقاف الصوت» اتشال من إشعار تذكير الصلوات نفسه (طلب أحمد). باقي الإشعارات زي ما هي. */
  /* 95/96: إشعار التذكير من غير أي زرار خالص (كل حالاته: chan=rem)، وباقي الإشعارات زي ما هي. */
  if(!base.equals("mute")&&!"rem".equals(chan)){try{PendingIntent sp=PendingIntent.getBroadcast(c,800+id,new Intent(c,StopSnd.class).setAction("STOPSND"+id).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
   b.addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(c,R.drawable.ic_stat_logo),"إيقاف الصوت",sp).build());}catch(Throwable t){}}
  long when=System.currentTimeMillis();
  try{Notification nn=b.build();
   /* 87: بنحفظ بيانات الإشعار زي ما هو عشان نقدر ننشره تاني صامت لو الجهاز ماسك البانر */
   lnId=id;
   lnTimeoutAt=("rem".equals(chan)||"ist".equals(chan)||"juma".equals(chan))?when+5000L:0L;
   final NotificationManager lnm=c.getSystemService(NotificationManager.class);
   lnm.notify(id,nn);
   /* 90: مسح مضمون في اللحظة المتفق عليها (لحظة النشر + 5 ثواني) مهما اتعمل في الإشعار بعد كده،
      حتى لو الجهاز أعاد تشغيل عدّاد setOnlyAlertOnce. */
   if(lnTimeoutAt>0L){final int cid=id;final long dl=lnTimeoutAt;
    dh.postDelayed(()->{try{if(lnId==cid&&lnTimeoutAt==dl)lnm.cancel(cid);}catch(Throwable t){}},Math.max(0L,dl-System.currentTimeMillis()));}
  }catch(SecurityException e){}
  /* 53: مفيش زرار يتشال من إشعار التذكير، فمفيش إعادة نشر بعد 5 ثواني كمان */
  /* 71: كارت الصلاة بيطلع كمان لو البرنامج مفتوح قدامه (كان بيتلغى لو البرنامج في المقدمة)،
     ومايتكررش لو في كارت ظاهر أصلًا. التذكير العادي زي ما هو. */
  /* 76: الكارت يطلع فوق أي تطبيق — حتى لو برنامجنا نفسه مفتوح (طلب أحمد)، وكارت واحد بس في نفس الوقت.
     بنجرّب الفتح على طول: النظام بيمنعه من الخلفية من غير إذن «العرض فوق التطبيقات»، لكن لما برنامجنا
     قدامه الفتح مسموح دايمًا، وفيه أجهزة بتسمح بيه من الخلفية برضه. لو اتمنع مفيش ضرر —
     إشعار «ملء الشاشة» بيفضل شغال كطريق تاني. */
  /* 78: الفتح المباشر و«ملء الشاشة» مينفعش يشتغلوا مع بعض — كل واحد فيهم بيفتح كارت، فبيطلعوا كارتين
     واحد فوق التاني (الكارت شفاف فالتاني بيبان جواه). القسمة: الشاشة مولّعة والجهاز مفتوح → فتح مباشر
     و«ملء الشاشة» مش بيشتغل في الحالة دي. الشاشة مطفية أو الجهاز مقفول → «ملء الشاشة» بس.
     (91: الحارس الزمني القديم وcardUp اتشالوا — القفل نفسه بقى هو الضمان، ومفيش فتح خالص والكارت مفتوح.) */
  if(!swapped&&showCard&&canStartDirect(c)){
   /* 91: نفس مسار بطاقة المهام بالظبط — فتح واحد، من غير peek ولا إعادة نشر للإشعار.
      92/93: لو الكارت القديم لسه بيتقفل، الصلاة بتستنى في خانة واحدة لحد ما نافذته تختفي. */
   openCardWhenClear(c,card,title,body,id);}
  if(base.equals("juma"))playJuma(c);
  else if(base.equals("adhan")){String cp=customPath(c);if(cp!=null)Snd.playPath(c,cp,3);else Snd.play(c,adhanRes(c),3);}
  else if(!base.equals("mute")&&!base.equals("sadhn"))Snd.play(c,chan.equals("ist")?R.raw.istijaba:remRes(c),1);   // ساعة استجابة: الصوت اللي أحمد وافق عليه
 }
 /** 45: إخفاء زرار «إيقاف الصوت» من إشعار التذكير بعد 5 ثواني — إعادة نشر نفس الإشعار من غير الزرار */
 static final android.os.Handler hh=new android.os.Handler(android.os.Looper.getMainLooper());
 static final java.util.HashMap<Integer,Runnable> hr=new java.util.HashMap<>();
 static void queueHideStop(final Context c,final int id,final String ch,final String title,final String body,final PendingIntent pi,final long when){
  Runnable old=hr.remove(id);if(old!=null)hh.removeCallbacks(old);
  Runnable r=()->{
   hr.remove(id);
   try{
    NotificationManager nm=c.getSystemService(NotificationManager.class);
    boolean live=false;
    try{for(android.service.notification.StatusBarNotification s:nm.getActiveNotifications())if(s.getId()==id){live=true;break;}}catch(Throwable t){live=true;}
    if(!live)return;   /* اتشال أو الصوت اتوقف — مانرجّعوش */
    Notification.Builder b=new Notification.Builder(c,ch).setSmallIcon(R.drawable.ic_stat_logo)
     .setLargeIcon(android.graphics.BitmapFactory.decodeResource(c.getResources(),R.drawable.logo))
     .setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body))
     .setAutoCancel(true).setCategory(Notification.CATEGORY_ALARM).setVisibility(Notification.VISIBILITY_PUBLIC)
     .setContentIntent(pi).setWhen(when).setShowWhen(true).setOnlyAlertOnce(true).setPriority(Notification.PRIORITY_MAX);
    nm.notify(id,b.build());
   }catch(Throwable t){}
  };
  hr.put(id,r);hh.postDelayed(r,5000);
 }
 /** الأذان اللي المستخدم مختاره في البرنامج: a1/a2/a3 → res/raw/adhan1..3 (الافتراضي adhan1) */
 static int adhanRes(Context c){
  String k=P(c).getString("adsnd","a1");
  if(k.equals("a2"))return R.raw.adhan2;
  if(k.equals("a3"))return R.raw.adhan3;
  return R.raw.adhan1;
 }
 /** الأذان اللي المستخدم ضافه بنفسه: بيرجع مسار الملف لو مختار، وإلا null */
 static String customPath(Context c){
  String k=P(c).getString("adsnd","a1");
  if(!k.startsWith("c:"))return null;
  String id=k.substring(2);
  try{org.json.JSONArray a=new org.json.JSONArray(P(c).getString("cad","[]"));
   for(int i=0;i<a.length();i++){org.json.JSONObject o=a.optJSONObject(i);if(o!=null&&id.equals(o.optString("id"))){
    java.io.File f=new java.io.File(o.optString("path"));if(f.exists())return f.getAbsolutePath();}}}
  catch(Exception e){}
  return null;
 }
 static android.media.MediaPlayer jmp;static android.os.PowerManager.WakeLock jwl;
 /** Thursday night key: now minus 6 h, so the whole sequence (maghrib until after midnight) maps to the same Thursday date */
 static String jumaKey(){Calendar k=Calendar.getInstance();k.add(Calendar.HOUR_OF_DAY,-6);return k.get(Calendar.YEAR)+"-"+k.get(Calendar.MONTH)+"-"+k.get(Calendar.DAY_OF_MONTH);}
 static boolean jumaMuted(Context c){return jumaKey().equals(P(c).getString("jmk",""));}
 /** Thursday-night Juma: the clip plays by itself (alarm stream). Mute from the card lasts the whole night and resets next Thursday */
 static synchronized void playJuma(Context c){
  if(jumaMuted(c))return;
  Snd.play(c,R.raw.juma,2);
 }
 static synchronized void stopJuma(Context c){Snd.stopIf(c,R.raw.juma);}
 /** 68: قفل صوت ساعة استجابة — لما أحمد يدوس «حسنا» في الكارت. */
 static void stopIst(Context c){try{Snd.stopIf(c,R.raw.istijaba);}catch(Throwable t){}}
 /** 18: يوقف أي صوت شغال دلوقتي: الأذان، ملف المستخدم، الجمعة، الجرس — ويرجّع مستوى صوت الجهاز. */
 static synchronized void stopAll(Context c){
  try{Snd.stop(c);}catch(Throwable t){}
  try{if(curTone!=null){try{curTone.stop();}catch(Exception e){}try{curTone.release();}catch(Exception e){}curTone=null;}}catch(Throwable t){}
  try{endPr();}catch(Throwable t){}
 }
 /** 1 sound on tonight, 2 muted for tonight */
 static int jumaState(Context c){return jumaMuted(c)?2:1;}
 static synchronized int jumaToggle(Context c){
  if(jumaMuted(c)){P(c).edit().remove("jmk").apply();return 1;}
  P(c).edit().putString("jmk",jumaKey()).apply();stopJuma(c);return 2;}
 /** the channel sound is silent when the phone is on silent/vibrate or notification volume is 0; then play the same tone on the alarm stream */
 /* 71: أكتر من منبّه ممكن يشتغلوا في نفس اللحظة (أذان + ساعة استجابة)، وكان في متغير واحد بس
    فـ finish() كان بيتنادى على غلط والعملية تتقتل قبل ما السلسلة تتسلّح. بقت طابور. */
 static final java.util.ArrayList<android.content.BroadcastReceiver.PendingResult> prs=new java.util.ArrayList<>();
 static void addPr(android.content.BroadcastReceiver.PendingResult p){if(p!=null)synchronized(prs){prs.add(p);}}
 static void endPr(){android.content.BroadcastReceiver.PendingResult p=null;synchronized(prs){if(!prs.isEmpty())p=prs.remove(0);}if(p!=null)try{p.finish();}catch(Exception e){}}
 static void endIfIdle(){if(!Snd.active())endPr();else new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->endPr(),25000);}
 static android.media.MediaPlayer curTone;
 static synchronized void tone(Context c,int res){
  try{android.media.AudioManager am=c.getSystemService(android.media.AudioManager.class);
   if(am.getStreamVolume(android.media.AudioManager.STREAM_ALARM)==0)return;
   try{if(curTone!=null){curTone.stop();curTone.release();}}catch(Exception e){}curTone=null;
   final android.os.PowerManager.WakeLock wl=c.getSystemService(android.os.PowerManager.class).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK,"salawat:tone");wl.acquire(30000);
   android.media.MediaPlayer mp=new android.media.MediaPlayer();curTone=mp;
   mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   android.content.res.AssetFileDescriptor f=c.getResources().openRawResourceFd(res);mp.setDataSource(f.getFileDescriptor(),f.getStartOffset(),f.getLength());f.close();
   mp.setOnCompletionListener(x->{try{x.release();}catch(Exception e){}if(curTone==x)curTone=null;if(wl.isHeld())wl.release();endPr();});mp.setOnErrorListener((x,w,e)->{try{x.release();}catch(Exception ex){}if(curTone==x)curTone=null;if(wl.isHeld())wl.release();endPr();return true;});
   mp.prepare();mp.start();
  }catch(Exception e){}
 }
 static void backup(Context c,int res){
  try{android.media.AudioManager am=c.getSystemService(android.media.AudioManager.class);
   boolean quiet=am.getRingerMode()!=android.media.AudioManager.RINGER_MODE_NORMAL||am.getStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION)==0;
   if(!quiet||am.getStreamVolume(android.media.AudioManager.STREAM_ALARM)==0)return;
   final android.os.PowerManager.WakeLock wl=c.getSystemService(android.os.PowerManager.class).newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK,"salawat:tone");wl.acquire(30000);
   android.media.MediaPlayer mp=new android.media.MediaPlayer();
   mp.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
   android.content.res.AssetFileDescriptor f=c.getResources().openRawResourceFd(res);mp.setDataSource(f.getFileDescriptor(),f.getStartOffset(),f.getLength());f.close();
   mp.setOnCompletionListener(x->{x.release();if(wl.isHeld())wl.release();});mp.setOnErrorListener((x,w,e)->{x.release();if(wl.isHeld())wl.release();return true;});
   mp.prepare();mp.start();
  }catch(Exception e){}
 }
 /** "ok", "off" (notifications disabled) or "low" (channel not high importance) */
 static String state(Context c){
  NotificationManager nm=c.getSystemService(NotificationManager.class);
  if(!nm.areNotificationsEnabled())return "off";
  channels(c);NotificationChannel ch=nm.getNotificationChannel("remq2");
  if(ch!=null&&ch.getImportance()<NotificationManager.IMPORTANCE_HIGH)return "low";
  try{if(!c.getSystemService(android.app.AlarmManager.class).canScheduleExactAlarms())return "exact";}catch(Exception e){}
  try{if(!c.getSystemService(android.os.PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName()))return "battery";}catch(Exception e){}
  try{if(!android.provider.Settings.canDrawOverlays(c))return "overlay";}catch(Exception e){}
  try{if(android.os.Build.VERSION.SDK_INT>=34&&!nm.canUseFullScreenIntent())return "fsi";}catch(Exception e){}
  return "ok";
 }
 static void fireRemind(Context c){
  SharedPreferences p=P(c);if(!p.getBoolean("run",false))return;
  at(c,1,"REMIND",System.currentTimeMillis()+(long)(p.getFloat("mins",5)*60000),0);
  if(quiet(p))return;
  try{JSONArray d=new JSONArray(p.getString("json","[]"));if(d.length()==0)return;
   int k="rnd".equals(p.getString("order","seq"))?(int)(Math.random()*d.length()):p.getInt("seq",0)%d.length();
   p.edit().putInt("seq",k+1).commit();   /* 92: commit مش apply — العدّاد مايتوهش لو العملية اتقتلت بعد الإشعار */
   /* 84: نص الإشعار مايحملش نص الصلاة. البانر كان بيعرض نص الصلاة والكارت بيعرضها تحته، فالصلاة
      كانت بتبان مرتين. بقى سطر ثابت بس + اسم البرنامج، والكارت بيفضل يعرض الصلاة زي ما هي. */
   /* 95: جسم الإشعار بقى نص الصلاة نفسه اللي الكارت بيعرضه — العنوان زي ما هو.
      (قبل كده كان سطر ثابت «صلوا عليه وسلموا تسليمًا» من نسخة 84، وأحمد عايز الصلاة نفسها في البانر.) */
   /* 99: أحمد طلب إن البانر يفضل سطر ثابت — نص الصلاة في الكارت بس. */
   notify(c,1,"rem","صلوات الفتوحات ﷺ","صلوا عليه وسلموا تسليمًا",k);}catch(Exception e){}
 }
}
