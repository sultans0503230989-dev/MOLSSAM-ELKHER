package com.salawat.reminder;
import android.content.Context;import android.content.SharedPreferences;import android.media.*;import android.os.PowerManager;
/** One player for every app sound: alarm stream, volume to max while it plays (restored after), exclusive audio focus. */
public class Snd{
 static MediaPlayer mp;static int prio=0,res=0;static boolean boosted=false;static AudioFocusRequest fr;static PowerManager.WakeLock wl;static AudioManager.OnAudioFocusChangeListener fl;static int lostN=0;
 static SharedPreferences P(Context c){return c.getSharedPreferences("p",0);}
 static boolean headphones(AudioManager am){
  try{for(AudioDeviceInfo d:am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){int t=d.getType();
   if(t==AudioDeviceInfo.TYPE_WIRED_HEADSET||t==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||t==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||t==AudioDeviceInfo.TYPE_BLUETOOTH_SCO||t==AudioDeviceInfo.TYPE_USB_HEADSET||t==AudioDeviceInfo.TYPE_HEARING_AID||t==AudioDeviceInfo.TYPE_BLE_HEADSET)return true;}}catch(Exception e){}
  return false;}
 static boolean active(){return mp!=null;}
 static boolean playing(int r){return mp!=null&&res==r;}
 /** 100: الأذان شغال دلوقتي؟ (أولوية 3 = الأذان) */
 static synchronized boolean adhanOn(){return mp!=null&&prio==3;}
 /** 100: الأذان مايتقطعش لما التطبيق نفسه يسحب منه الصوت (بطاقة التذكير بتشغّل صوتها).
  *  بنستعيد التركيز بعد لحظة ونكمّل الأذان، وبنقفل بس لو الصوت مش أذان أو إحنا في مكالمة أو التركيز مش راجع. */
 static void onLoss(final Context c){
  new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable(){public void run(){
   synchronized(Snd.class){
    if(mp==null)return;
    if(prio!=3){finish(c,mp);return;}
    boolean call=false;try{call=Sched.inCall(c);}catch(Throwable t){}
    if(call||lostN>=8){finish(c,mp);return;}
    try{
     AudioManager am=c.getSystemService(AudioManager.class);
     if(am!=null&&fr!=null&&am.requestAudioFocus(fr)==AudioManager.AUDIOFOCUS_REQUEST_GRANTED){lostN++;return;}
    }catch(Throwable t){}
    finish(c,mp);
   }
  }},700L);
 }
 /** restore the level saved before the boost, unless the user changed it meanwhile */
 static void restore(Context c){
  try{SharedPreferences p=P(c);if(!p.getBoolean("vb_on",false))return;
   AudioManager am=c.getSystemService(AudioManager.class);
   if(am.getStreamVolume(AudioManager.STREAM_ALARM)==p.getInt("vb_set",-1))am.setStreamVolume(AudioManager.STREAM_ALARM,p.getInt("vb_prev",am.getStreamVolume(AudioManager.STREAM_ALARM)),0);
   p.edit().putBoolean("vb_on",false).apply();
  }catch(Exception e){}
  boosted=false;}
 /** call when the app starts, on boot, and before every sound: if a boost was left over (process killed mid-sound) put the level back */
 static synchronized void recover(Context c){if(mp==null&&P(c).getBoolean("vb_on",false))restore(c);}
 static void boost(Context c,AudioManager am){
  /* 40: الصوت الأقصى لكل المخرجات — سماعة الهاتف والهيدفون والبلوتوث (طلب أحمد) */
  if(boosted)return;
  try{int cur=am.getStreamVolume(AudioManager.STREAM_ALARM),max=am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
   P(c).edit().putInt("vb_prev",cur).putBoolean("vb_on",true).commit();
   am.setStreamVolume(AudioManager.STREAM_ALARM,max,0);
   P(c).edit().putInt("vb_set",am.getStreamVolume(AudioManager.STREAM_ALARM)).commit();boosted=true;
   lockVol(am);
  }catch(Exception e){}}
 /** 36: الصوت مايتوطّاش طول ما التذكير شغال — بنرجّعه للأقصى كل 400ms، وبعدين بنرجّع مستوى المستخدم */
 static android.os.Handler lh;static Runnable lr;
 static void lockVol(final AudioManager am){
  try{
   if(lh==null)lh=new android.os.Handler(android.os.Looper.getMainLooper());
   if(lr!=null)lh.removeCallbacks(lr);
   lr=()->{try{
    if(mp!=null&&boosted){int mx=am.getStreamMaxVolume(AudioManager.STREAM_ALARM);
     if(am.getStreamVolume(AudioManager.STREAM_ALARM)!=mx)am.setStreamVolume(AudioManager.STREAM_ALARM,mx,0);
     lh.postDelayed(lr,400);}
   }catch(Exception e){}};
   lh.postDelayed(lr,400);
  }catch(Exception e){}
 }
 static void unlockVol(){try{if(lh!=null&&lr!=null)lh.removeCallbacks(lr);}catch(Exception e){}lr=null;}
 static synchronized void finish(Context c,MediaPlayer x){
  if(x!=mp){try{x.release();}catch(Exception e){}return;}
  try{x.release();}catch(Exception e){}
  mp=null;prio=0;res=0;
  unlockVol();
  try{if(boosted)restore(c);}catch(Exception e){}
  try{AudioManager am=c.getSystemService(AudioManager.class);if(fr!=null)am.abandonAudioFocusRequest(fr);}catch(Exception e){}fr=null;
  try{if(wl!=null&&wl.isHeld())wl.release();}catch(Exception e){}wl=null;
  Sched.endPr();}
 static synchronized void stop(Context c){if(mp!=null)finish(c,mp);}
 static synchronized void stopIf(Context c,int r){if(mp!=null&&res==r)finish(c,mp);}
 /** p: 1 reminder / response hour, 2 Juma, 3 adhan. A lower priority sound never cuts a higher one. */
 static synchronized void play(Context c,int r,int p){
  try{recover(c);
   AudioManager am=c.getSystemService(AudioManager.class);
   /* 35: مفيش خروج لو الصوت صفر — بنرفعه للأقصى بنفسنا */
   if(mp!=null){if(p<prio)return;
    try{mp.setOnCompletionListener(null);mp.setOnErrorListener(null);mp.stop();mp.release();}catch(Exception e){}mp=null;}
   AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
   if(fr==null){final Context ac=c.getApplicationContext();
    fl=ch->{if(ch==AudioManager.AUDIOFOCUS_LOSS)onLoss(ac);};
    fr=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE).setAudioAttributes(aa).setWillPauseWhenDucked(true).setOnAudioFocusChangeListener(fl,new android.os.Handler(android.os.Looper.getMainLooper())).build();
    am.requestAudioFocus(fr);}
   boost(c,am);
   if(wl==null){wl=c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"salawat:snd");}
   final MediaPlayer m=new MediaPlayer();mp=m;prio=p;res=r;lostN=0;
   m.setAudioAttributes(aa);
   android.content.res.AssetFileDescriptor f=c.getResources().openRawResourceFd(r);m.setDataSource(f.getFileDescriptor(),f.getStartOffset(),f.getLength());f.close();
   final Context ac2=c.getApplicationContext();
   m.setOnCompletionListener(x->finish(ac2,x));m.setOnErrorListener((x,w,e)->{finish(ac2,x);return true;});
   m.prepare();
   try{wl.acquire(m.getDuration()+8000L);}catch(Exception e){}
   m.start();
   final Context ac3=ac2;new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{synchronized(Snd.class){if(mp==m)finish(ac3,m);}},m.getDuration()+4000L);
  }catch(Exception e){try{if(mp!=null&&prio<=p)finish(c.getApplicationContext(),mp);else if(mp==null)restore(c);}catch(Exception x){}}
 }

 /** نفس play() لكن من ملف على الجهاز (أذان المستخدم). */
 static synchronized void playPath(Context c,String path,int p){
  try{recover(c);
   AudioManager am=c.getSystemService(AudioManager.class);
   /* 35: مفيش خروج لو الصوت صفر — بنرفعه للأقصى بنفسنا */
   if(mp!=null){if(p<prio)return;
    try{mp.setOnCompletionListener(null);mp.setOnErrorListener(null);mp.stop();mp.release();}catch(Exception e){}mp=null;}
   AudioAttributes aa=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
   if(fr==null){final Context ac=c.getApplicationContext();
    fl=ch->{if(ch==AudioManager.AUDIOFOCUS_LOSS)onLoss(ac);};
    fr=new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE).setAudioAttributes(aa).setWillPauseWhenDucked(true).setOnAudioFocusChangeListener(fl,new android.os.Handler(android.os.Looper.getMainLooper())).build();
    am.requestAudioFocus(fr);}
   boost(c,am);
   if(wl==null){wl=c.getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,"salawat:snd");}
   final MediaPlayer m=new MediaPlayer();mp=m;prio=p;res=-1;lostN=0;
   m.setAudioAttributes(aa);
   m.setDataSource(path);
   final Context ac2=c.getApplicationContext();
   m.setOnCompletionListener(x->finish(ac2,x));m.setOnErrorListener((x,w,e)->{finish(ac2,x);return true;});
   m.prepare();
   try{wl.acquire(m.getDuration()+8000L);}catch(Exception e){}
   m.start();
   final Context ac3=ac2;new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->{synchronized(Snd.class){if(mp==m)finish(ac3,m);}},m.getDuration()+4000L);
  }catch(Exception e){try{if(mp!=null&&prio<=p)finish(c.getApplicationContext(),mp);else if(mp==null)restore(c);}catch(Exception x){}}
 }
}
