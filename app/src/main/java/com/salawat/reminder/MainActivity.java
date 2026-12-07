package com.salawat.reminder;
import android.Manifest;import android.app.Activity;import android.content.*;import android.net.Uri;import android.os.*;import android.provider.Settings;import android.util.Base64;import android.view.*;import android.webkit.*;import android.widget.FrameLayout;import android.widget.Toast;import java.io.*;
public class MainActivity extends Activity{
 /** 91: الكارت الوحيد على الشاشة. القفل هو cardHost نفسه: بيتنقل للكارت الجديد بس لما القديم يكون بيتقفل،
     ومابيتفكّش في onDestroy — فمفيش لحظة القفل فاضي وكارت لسه على الشاشة. */
 static volatile MainActivity cardHost;
 /* 93: كل الكروت الحية اللي في العملية. لو ظهر كارت جديد لأي سبب، القديم بيتقفل فورًا —
    عشان مايبقاش فيه كارتين على الشاشة ولا كارت قديم مستخبي تحت الجديد. */
 static final java.util.ArrayList<MainActivity> CARDS=new java.util.ArrayList<>();
 /* 96: الكارت ده قدام أحمد فعلًا دلوقتي؟ (resumed). كارت لسه حي بس مستخبي ورا تطبيق تاني
    مش بنكتب فيه الصلاة — كان ده سبب إن الكارت مايفتحش خالص والبانر بس اللي يبان. */
 static volatile boolean cardResumed;
 /* 96: فيه شاشة من برنامجنا قدام أحمد دلوقتي؟ من غيرها فتح الكارت من الخلفية بيتلغى عند النظام. */
 static volatile boolean appFg;
 /* 91: مفيش أي كارت تاني في التطبيق. الصلاة الجديدة بتتكتب جوه الكارت المفتوح نفسه. */
 // 17: المسبحة العايمة تختفي طول ما فيه أي شاشة من التطبيق في المقدمة (الرئيسية أو بطاقة الصلوات أو أي شاشة جاية)
 static int actN; static boolean lcReg;
 static void watch(Activity a){
  if(lcReg)return; lcReg=true;
  try{
   a.getApplication().registerActivityLifecycleCallbacks(new android.app.Application.ActivityLifecycleCallbacks(){
    public void onActivityCreated(Activity x,Bundle b){}
    public void onActivityStarted(Activity x){}
    public void onActivityResumed(Activity x){actN++;try{TasbihService.appFg(x,true);}catch(Throwable t){}}
    public void onActivityPaused(Activity x){actN=Math.max(0,actN-1);if(actN==0){try{TasbihService.appFg(x,false);}catch(Throwable t){}}}
    public void onActivityStopped(Activity x){}
    public void onActivitySaveInstanceState(Activity x,Bundle b){}
    public void onActivityDestroyed(Activity x){}
   });
  }catch(Throwable t){}
 }
 WebView w;
 // 25: أصل https حقيقي للـWebView — يوتيوب بيرفض التضمين من file:// (خطأ 153)
 static final String AHOST="appassets.androidplatform.net";
 static final String ABASE="https://"+AHOST+"/assets/";
 static String mimeOf(String f){
  String n=f.toLowerCase();
  if(n.endsWith(".html")||n.endsWith(".htm"))return "text/html";
  if(n.endsWith(".js"))return "application/javascript";
  if(n.endsWith(".css"))return "text/css";
  if(n.endsWith(".json"))return "application/json";
  if(n.endsWith(".woff2"))return "font/woff2";
  if(n.endsWith(".woff"))return "font/woff";
  if(n.endsWith(".ttf"))return "font/ttf";
  if(n.endsWith(".mp3"))return "audio/mpeg";
  if(n.endsWith(".wav"))return "audio/wav";
  if(n.endsWith(".png"))return "image/png";
  if(n.endsWith(".jpg")||n.endsWith(".jpeg"))return "image/jpeg";
  if(n.endsWith(".svg"))return "image/svg+xml";
  if(n.endsWith(".webp"))return "image/webp";
  return "application/octet-stream";
 }
 /** هل الرابط بتاع التطبيق نفسه (الصفحات الداخلية)؟ */
 static boolean isOwn(Uri u){
  if(u==null)return false;
  String sc=u.getScheme()==null?"":u.getScheme();
  if("https".equals(sc)||"http".equals(sc))return AHOST.equals(u.getHost());
  if("file".equals(sc)){String pa=u.getPath();return pa!=null&&pa.startsWith("/android_asset");}
  return false;
 }
 /** يفتح الرابط بره التطبيق؛ لو مفيش تطبيق يستجيب يرجّع false ويظهر البديل جوه التطبيق */
 boolean extOpen(String url){
  if(url==null||url.length()==0)return false;
  /* 41: من غير resolveActivity — أندرويد 11+ بيخفي التطبيقات فبيرجّع null ويطلع بطاقة النسخ بدل المتصفح.
     بنجرّب الفتح على طول، ولو مفيش تطبيق فعلاً بنمسك الاستثناء ونطلع البديل. */
  try{
   Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse(url));
   i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   startActivity(i);return true;
  }catch(android.content.ActivityNotFoundException e){extFail(url);return false;}
  catch(Throwable t){extFail(url);return false;}
 }
 void extFail(final String url){
  runOnUiThread(()->{try{
   Toast.makeText(this,"مفيش تطبيق يفتح الرابط ده",Toast.LENGTH_SHORT).show();
   js("window.extFail&&window.extFail("+org.json.JSONObject.quote(url)+")");
  }catch(Throwable t){}});
 }
 /** نسخ نص من داخل الصفحة (زر النسخ في بطاقة الرابط) */
 public void copyText(String s){
  try{
   android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
   cm.setPrimaryClip(android.content.ClipData.newPlainText("link",s==null?"":s));
  }catch(Throwable t){}
 }
 protected void onPause(){super.onPause();appFg=false;if(this instanceof CardActivity&&cardHost==this)cardResumed=false;tbUnreg();try{if(br!=null)br.pvStopAll();}catch(Throwable t){}/* 101: البرنامج بيروح للخلفية → نبعت ضغطات العدّاد */try{Counter.flushNow(this);}catch(Throwable t){}}
 @Override protected void onDestroy(){
  /* 91: القفل مابيتفكّش هنا، ومفيش أي كارت بيتفتح من جوه onDestroy — عشان النافذة القديمة تكون اختفت خلاص.
     الكارت اللي بعده هو اللي بياخد القفل في onCreate.
     93: بنشيل الكارت من سجل الكروت الحية — اللي بعده بيتأكد إن مفيش نافذة قديمة قبل ما يفتح. */
  if(this instanceof CardActivity){synchronized(MainActivity.class){CARDS.remove(this);}}
  super.onDestroy();
 }
 int cardIdx(){return getIntent().getIntExtra("card",-2);}
 protected void onCreate(Bundle b){
  super.onCreate(b);if(getIntent()!=null&&getIntent().getBooleanExtra("stopSound",false)){try{Sched.stopAll(this);}catch(Throwable t){}}Snd.recover(this);watch(this);try{Counter.resume(this);}catch(Throwable t){}final boolean cd=this instanceof CardActivity;if(!cd)Sched.channels(this);
  /* 88: كارت واحد بس، قفل صارم. أي كارت تاني بيقفل نفسه قبل ما يرسم حاجة، ومحتوى الكارت
     المفتوح ثابت — مايتغيرش ولا بيتعملّه تحميل جديد وهو ظاهر. */
  /* 91: القفل بيتنقل للكارت الجديد بس. فيه كارت حي على الشاشة؟ الكارت الجديد يقفل نفسه قبل ما يرسم.
     القديم بيتقفل خلاص؟ الجديد ياخد القفل مكانه — من غير لحظة القفل فاضي والقديم لسه ظاهر. */
  if(cd){synchronized(MainActivity.class){
   /* 93: الأول نقفل أي كارت تاني لسه حي (لو حصل أصلًا)، وبعدين ناخد القفل. */
   /* 97: ظهور البطاقة مرتين — لو فيه بطاقة حية على الشاشة، هي اللي تفضل (مش بتتقفل وتتفتح بدلها).
      النسخة الجديدة بتسلّم محتواها للبطاقة الموجودة (لو نفس المحتوى مفيش أي تغيير) وتقفل نفسها
      من غير أي أنيميشن، فمفيش «قفل وفتح» ظاهر قدام المستخدم. */
   MainActivity keep=null;
   for(MainActivity m:new java.util.ArrayList<>(CARDS)){if(m!=this&&!m.isFinishing()&&!m.isDestroyed()){keep=m;break;}}
   if(keep!=null){final MainActivity kk=keep;final int fc=cardIdx();final String ft=getIntent().getStringExtra("t"),fx=getIntent().getStringExtra("x");
    try{kk.runOnUiThread(()->{try{kk.applyCard(fc,ft,fx);}catch(Throwable e){}});}catch(Throwable e){}
    try{finish();overridePendingTransition(0,0);}catch(Throwable e){}return;}
   CARDS.add(this);
   cardHost=this;}}
  /* 71: كارت الصلاة لازم يبان والشاشة مقفولة (كان بيطلع ورا شاشة القفل وأحمد مايشوفهوش) */
  if(cd){try{if(android.os.Build.VERSION.SDK_INT>=27){setShowWhenLocked(true);setTurnScreenOn(true);}else{getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED|android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);}}catch(Throwable t){}}
  FrameLayout root=new FrameLayout(this);root.setBackgroundColor(this instanceof CardActivity?0:0xFF0D140E);
  w=new WebView(this);if(cd){w.setBackgroundColor(0);w.setAlpha(0f);}else{w.setBackgroundColor(0xFF0D140E);w.setAlpha(0f);w.postDelayed(()->showMain(),900);}root.addView(w,new FrameLayout.LayoutParams(-1,-1));setContentView(root);
  root.setOnApplyWindowInsetsListener((v,in)->{int l,t,r,bt;
   /* 79: كارت الصلاة بيتقفل بمقاسه بعد أول رسم — أي تغيير insets بعد ما الكارت يبان مايلمسش مقاس
      الـWebView، عشان الكارت مايترعشش وهو واقف. */
   if(cd&&shown)return in;
   if(Build.VERSION.SDK_INT>=30){android.graphics.Insets s=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());l=s.left;t=s.top;r=s.right;bt=s.bottom;}
   else{l=in.getSystemWindowInsetLeft();t=in.getSystemWindowInsetTop();r=in.getSystemWindowInsetRight();bt=in.getSystemWindowInsetBottom();}
   if(l!=v.getPaddingLeft()||t!=v.getPaddingTop()||r!=v.getPaddingRight()||bt!=v.getPaddingBottom())v.setPadding(l,t,r,bt);return in;});
  WebSettings s=w.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(true);s.setMediaPlaybackRequiresUserGesture(false);s.setSupportMultipleWindows(true);
  w.setWebChromeClient(new WebChromeClient(){
   /** 26: أي نافذة جديدة (target=_blank / window.open) بتتحول بره التطبيق */
   @Override public boolean onCreateWindow(WebView v,boolean dlg,boolean gesture,Message r){
    try{
     final WebView tmp=new WebView(MainActivity.this);
     tmp.setWebViewClient(new WebViewClient(){
      @Override public boolean shouldOverrideUrlLoading(WebView v2,WebResourceRequest r2){
       try{String u=r2.getUrl()==null?null:r2.getUrl().toString();if(u!=null)extOpen(u);}catch(Throwable t){}
       return true;
      }
      @Override public boolean shouldOverrideUrlLoading(WebView v2,String u){if(u!=null)extOpen(u);return true;}
     });
     WebView.WebViewTransport tr=(WebView.WebViewTransport)r.obj;tr.setWebView(tmp);r.sendToTarget();
     return true;
    }catch(Throwable t){return false;}
   }
  });
  w.setWebViewClient(new WebViewClient(){
   public void onPageFinished(WebView v,String u){if(cd)w.postDelayed(()->{if(!shown)showCard();},800);}
   /** 26: الروابط الخارجية تفتح بره التطبيق (انستجرام/يوتيوب/الموقع/ميل/تليفون) */
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
    try{
     Uri u=r.getUrl();if(u==null)return false;
     if(!r.isForMainFrame())return false;
     if(isOwn(u))return false;
     String sc=u.getScheme()==null?"":u.getScheme();
     if("http".equals(sc)||"https".equals(sc)||"mailto".equals(sc)||"tel".equals(sc)||"sms".equals(sc)||"whatsapp".equals(sc)){extOpen(u.toString());return true;}
     return false;
    }catch(Throwable t){return false;}
   }
   @Override public boolean shouldOverrideUrlLoading(WebView v,String url){
    try{
     Uri u=Uri.parse(url);if(u==null)return false;
     if(isOwn(u))return false;
     String sc=u.getScheme()==null?"":u.getScheme();
     if("http".equals(sc)||"https".equals(sc)||"mailto".equals(sc)||"tel".equals(sc)||"sms".equals(sc)||"whatsapp".equals(sc)){extOpen(url);return true;}
     return false;
    }catch(Throwable t){return false;}
   }
   /** كل حاجة تحت https://appassets.androidplatform.net/assets/ بتتقرا من assets بتاعة التطبيق */
   @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
    try{
     Uri u=r.getUrl();
     if(u==null||!AHOST.equals(u.getHost()))return null;
     String pa=u.getPath();
     if(pa==null||pa.equals("/")||pa.equals("/assets")||pa.equals("/assets/"))pa="/assets/index.html";
     if(!pa.startsWith("/assets/"))return null;
     String rel=pa.substring("/assets/".length());
     if(rel.contains(".."))return null;
     java.io.InputStream in=getAssets().open(rel);
     WebResourceResponse res=new WebResourceResponse(mimeOf(rel),"UTF-8",in);
     java.util.Map<String,String> hd=new java.util.HashMap<>();
     hd.put("Access-Control-Allow-Origin","*");
     hd.put("Cache-Control","no-cache");
     res.setResponseHeaders(hd);
     return res;
    }catch(Throwable t){return null;}
   }
  });/* 82: مش بمؤقت. الكارت بيظهر أول ما الصفحة تقول إن المحتوى اتقاس واتكشف (Android.cardReady)،
     والمؤقت ده مجرد شبكة أمان لو الصفحة ماوصلتش. */
  if(cd)w.postDelayed(()->showCard(),2600);
  w.addJavascriptInterface(br=new Br(),"Android");
  load();
  if(!cd){if(!notifPermOk())requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);
  Sched.all(this,false);ovStart();}
 }
 boolean mshown;void showMain(){if(mshown)return;mshown=true;w.animate().alpha(1f).setDuration(100).start();}
 boolean shown;
 void showCard(){if(shown)return;/* 80: كارت مش صاحب الشاشة مايعرضش نفسه */if(this instanceof CardActivity&&cardHost!=this){try{finish();}catch(Throwable t){}return;}shown=true;
  /* 96: الكارت ظهر على الشاشة — الإشعار بيتشال في نفس اللحظة، فالصلاة مايبقاش ليها نسختين
     على الشاشة (كارت + بانر). ولو الكارت ماظهرش، الإشعار بيفضل زي ما هو ويختفي بعد 5 ثواني. */
  if(this instanceof CardActivity){try{int nid=getIntent().getIntExtra("nid",-1);if(nid>0)getSystemService(android.app.NotificationManager.class).cancel(nid);}catch(Throwable t){}}
  /* 82: المحتوى جاهز في اللحظة دي، مفيش داعي نستنى */w.postDelayed(()->w.animate().alpha(1f).setDuration(120).start(),0);}
 String sig(Intent i){return i.getIntExtra("card",-2)+"|"+i.getStringExtra("t")+"|"+i.getStringExtra("x");}
 String lastSig;
 void load(){lastSig=sig(getIntent());int c=cardIdx();String x=getIntent().getStringExtra("x"),t=getIntent().getStringExtra("t");
  String q=c>=0?"?card="+c:(x!=null?"?card=-1&t="+Uri.encode(t==null?"":t)+"&x="+Uri.encode(x):"");w.loadUrl(ABASE+"index.html"+q);}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(i!=null&&i.getBooleanExtra("stopSound",false)){try{Sched.stopAll(this);}catch(Throwable t){}}/* 79: كارت ظاهر ونفس المحتوى → مفيش أي حاجة. وكارت لسه ظاهر من أقل من 3 ثواني → مفيش إعادة تحميل
     (باكتر من فتح في نفس اللحظة). غير كده بس بنحمّل محتوى جديد. */
  if(this instanceof CardActivity&&sig(i).equals(lastSig))return;
  /* 91: أي صلاة جديدة على كارت مفتوح بتتبدّل في نفس الكارت. مفيش finish ومفيش كارت تاني. */
  if(this instanceof CardActivity){applyCard(i.getIntExtra("card",-2),i.getStringExtra("t"),i.getStringExtra("x"));return;}
  setIntent(i);load();}
 /* 91: الصلاة الجديدة بتتكتب جوه الكارت المفتوح: نفس الـActivity ونفس الـWebView ونفس النافذة ونفس الصفحة.
    مفيش startActivity ومفيش تحميل ومفيش شاشة فاضية ومفيش قياس جديد — بس النص اللي بيتغير. */
 static boolean replaceCard(int c,String t,String x){
  MainActivity h=cardHost;
  if(h==null||!(h instanceof CardActivity)||h.isFinishing()||h.isDestroyed())return false;
  h.runOnUiThread(()->{try{h.applyCard(c,t,x);}catch(Throwable e){}});
  return true;
 }
 void applyCard(int c,String t,String x){
  if(!(this instanceof CardActivity)||cardHost!=this)return;
  final String ns=c+"|"+t+"|"+x;
  if(ns.equals(lastSig))return;               /* نفس اللي على الشاشة → مفيش أي حاجة */
  /* 92: lastSig مابيتحطش غير لما الصفحة تأكد إنها كتبت الصلاة الجديدة. لو ما كتبتهاش،
     الصلاة تفضل «محتاجة تبديل» وتتجرّب تاني بدل ما تضيع. */
  try{Intent ni=new Intent(getIntent()).putExtra("card",c);
   if(c>=0){ni.removeExtra("t");ni.removeExtra("x");}
   else{ni.putExtra("t",t).putExtra("x",x);}
   setIntent(ni);}catch(Throwable e){}
  String call=c>=0
   ?"window.__cardSwap&&window.__cardSwap("+c+")"
   :"window.__cardSwapText&&window.__cardSwapText("+org.json.JSONObject.quote(t==null?"":t)+","+org.json.JSONObject.quote(x==null?"":x)+")";
  swapJs(call,0,ns);
 }
 /** بينادي دالة التبديل جوه الصفحة. لو الصفحة لسه بتفتح، بيفضل يجرّب لحد حوالي 5 ثواني،
  *  ومارك «اتبدّلت» بيتحط بس لما الصفحة ترد true (92/93). */
 void swapJs(final String call,final int attempt,final String ns){
  try{w.evaluateJavascript(call,(String r)->{
   boolean ok=r!=null&&r.indexOf("true")>=0;
   if(ok){lastSig=ns;return;}
   if(attempt<39&&!isFinishing()&&!isDestroyed())new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(()->swapJs(call,attempt+1,ns),250);
  });}catch(Throwable e){}
 }

  org.json.JSONArray cadList(){try{return new org.json.JSONArray(Sched.P(this).getString("cad","[]"));}catch(Throwable t){return new org.json.JSONArray();}}
  protected void onActivityResult(int rq,int rc,Intent d){
    super.onActivityResult(rq,rc,d);
    if(rq!=77||rc!=RESULT_OK||d==null||d.getData()==null)return;
    final Uri u=d.getData();
    new Thread(()->{
      try{
        String n="أذاني";
        try{android.database.Cursor q=getContentResolver().query(u,null,null,null,null);
          if(q!=null){int ci=q.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
            if(ci>=0&&q.moveToFirst()){String dn=q.getString(ci);if(dn!=null&&dn.length()>0)n=dn.replaceAll("\\.[A-Za-z0-9]+$","");}q.close();}}catch(Throwable t){}
        File dir=getFilesDir();String id="c"+System.currentTimeMillis();
        File out=new File(dir,"adhan_"+id+".mp3");
        InputStream in=getContentResolver().openInputStream(u);
        FileOutputStream fo=new FileOutputStream(out);
        byte[] buf=new byte[65536];int k;while((k=in.read(buf))>0)fo.write(buf,0,k);
        fo.close();in.close();
        org.json.JSONArray a=cadList();
        org.json.JSONObject o=new org.json.JSONObject();
        o.put("id",id);o.put("name",n);o.put("path",out.getAbsolutePath());
        a.put(o);
        Sched.P(this).edit().putString("cad",a.toString()).putString("adsnd","c:"+id).apply();
        js("window.__cad&&window.__cad()");
      }catch(Throwable t){ js("window.__cadErr&&window.__cadErr()"); }
    }).start();
  }
 public void onBackPressed(){if(w.canGoBack())w.goBack();else super.onBackPressed();}
 void js(String s){runOnUiThread(()->{try{w.evaluateJavascript(s,null);}catch(Exception e){}});}
 void locate(){
  boolean co=checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==0,fi=checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==0;
  if(!co&&!fi){requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},2);return;}
  try{
   android.location.LocationManager lm=getSystemService(android.location.LocationManager.class);
   if(Build.VERSION.SDK_INT>=28&&!lm.isLocationEnabled()){js("window.__locFail&&__locFail('off')");return;}
   java.util.ArrayList<String> ps=new java.util.ArrayList<>();
   if(fi){if(Build.VERSION.SDK_INT>=31)ps.add("fused");ps.add("gps");}
   ps.add("network");
   java.util.ArrayList<String> on=new java.util.ArrayList<>();
   for(String x:ps){try{if(lm.isProviderEnabled(x))on.add(x);}catch(Exception e){}}
   locTry(lm,on,0);
  }catch(Exception e){js("window.__locFail&&__locFail('none')");}
 }
 void locDone(android.location.Location l){if(l!=null)js("window.__loc&&__loc("+l.getLatitude()+","+l.getLongitude()+")");else js("window.__locFail&&__locFail('none')");}
 void locTry(android.location.LocationManager lm,java.util.ArrayList<String> ps,int i){
  if(i>=ps.size()){android.location.Location best=null;
   for(String x:new String[]{"gps","network","passive","fused"}){try{android.location.Location l=lm.getLastKnownLocation(x);if(l!=null&&(best==null||l.getTime()>best.getTime()))best=l;}catch(Exception e){}}
   locDone(best);return;}
  final String pr=ps.get(i);final boolean[] done={false};final Handler h=new Handler(Looper.getMainLooper());
  final Runnable next=()->{if(!done[0]){done[0]=true;locTry(lm,ps,i+1);}};
  h.postDelayed(next,pr.equals("gps")?25000:12000);
  try{
   if(Build.VERSION.SDK_INT>=30)lm.getCurrentLocation(pr,null,getMainExecutor(),l->{if(done[0])return;done[0]=true;h.removeCallbacks(next);if(l!=null)locDone(l);else locTry(lm,ps,i+1);});
   else lm.requestSingleUpdate(pr,new android.location.LocationListener(){
    public void onLocationChanged(android.location.Location l){if(done[0])return;done[0]=true;h.removeCallbacks(next);locDone(l);}
    public void onStatusChanged(String p,int st,Bundle b){}public void onProviderEnabled(String p){}public void onProviderDisabled(String p){}},Looper.getMainLooper());
  }catch(Exception e){h.removeCallbacks(next);next.run();}
 }
 android.content.BroadcastReceiver tbrx;
 void tbReg(){
  if(tbrx!=null)return;
  tbrx=new android.content.BroadcastReceiver(){
   public void onReceive(android.content.Context c,Intent i){
    if(i==null||!TasbihService.TB.equals(i.getAction()))return;
    js("window.__tbPull&&window.__tbPull()");
   }};
  try{android.content.IntentFilter f=new android.content.IntentFilter(TasbihService.TB);
   if(Build.VERSION.SDK_INT>=33)registerReceiver(tbrx,f,android.content.Context.RECEIVER_NOT_EXPORTED);
   else registerReceiver(tbrx,f);}catch(Throwable t){}
 }
 void tbUnreg(){if(tbrx==null)return;try{unregisterReceiver(tbrx);}catch(Throwable t){}tbrx=null;}
 int next=0;
 boolean pendOv=false;   // مستني إذن العرض فوق التطبيقات عشان المسبحة العايمة تشتغل
 protected void onResume(){super.onResume();appFg=true;if(this instanceof CardActivity&&cardHost==this)cardResumed=true;try{TasbihService.appFg(this,true);}catch(Throwable t){}try{tbReg();}catch(Throwable t){}if(next>0){int n=next;next=0;step(n);}try{if(pendOv&&Tasbih.canDraw(this)){pendOv=false;Tasbih.on(this,true);Tasbih.start(this);try{js("window.__tbOvPaint&&window.__tbOvPaint()");}catch(Throwable t){}}}catch(Throwable t){}}
 void dlg(String t,String msg,String btn,Runnable go,int after){
  new android.app.AlertDialog.Builder(this).setTitle(t).setMessage(msg).setCancelable(true)
   .setPositiveButton(btn,(d,i)->{next=after;try{go.run();}catch(Exception e){next=0;step(after);}})
   .setNegativeButton("لاحقًا",(d,i)->step(after)).show();
 }
 boolean notifPermOk(){return Build.VERSION.SDK_INT<33||checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==0;}
 void openNotifSettings(String chan){
  Intent i=chan!=null?new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID,chan):new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
  i.putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName());
  try{startActivity(i);}catch(Exception e){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
 }
 void openBattery(){
  try{startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,Uri.parse("package:"+getPackageName())));}
  catch(Exception e){try{startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}catch(Exception x){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}}
 }
 void openPerm(){
  try{startActivity(new Intent("miui.intent.action.APP_PERM_EDITOR").setClassName("com.miui.securitycenter","com.miui.permcenter.permissions.PermissionsEditorActivity").putExtra("extra_pkgname",getPackageName()));}
  catch(Exception e){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
 }
 void openAutostart(){
  try{startActivity(new Intent().setComponent(new ComponentName("com.miui.securitycenter","com.miui.permcenter.autostart.AutoStartManagementActivity")));}
  catch(Exception e){startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}
 }
 /** one step at a time: 0 notification permission, 1 notifications enabled/high, 2 exact alarms, 3 battery, 4 xiaomi autostart (once) */
 void step(int n){
  SharedPreferences sp=Sched.P(this);
  if(n==0){if(!notifPermOk()){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);return;}n=1;}
  if(n==1){String st=Sched.state(this);
   if(st.equals("off")||st.equals("low")){dlg("الإشعارات مقفولة","عشان يظهر كارت التذكير على الشاشة لازم الإشعارات تكون مفعّلة وبأهمية عالية (إشعارات منبثقة). اضغط «فتح الإعدادات» وفعّلها.","فتح الإعدادات",()->openNotifSettings(st.equals("low")?"remq":null),2);return;}
   n=2;}
  if(n==2){try{android.app.AlarmManager am=getSystemService(android.app.AlarmManager.class);
    if(!am.canScheduleExactAlarms()){dlg("المنبّهات الدقيقة","عشان التذكير يجي في وقته بالظبط فعّل «المنبهات والتذكيرات» للتطبيق.","فتح الإعدادات",()->startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+getPackageName()))),3);return;}}catch(Exception e){}
   n=3;}
  if(n==3){try{PowerManager pm=getSystemService(PowerManager.class);
    if(!pm.isIgnoringBatteryOptimizations(getPackageName())){dlg("استثناء من توفير البطارية","هاتفك على وضع توفير البطارية «محسّن» وممكن يوقف التذكير لما التطبيق يتقفل. اسمح للتطبيق «بدون قيود» عشان التنبيهات تجي دايمًا.","استثناء التطبيق",()->openBattery(),4);return;}}catch(Exception e){}
   n=4;}
  if(n==4){boolean xi=Build.MANUFACTURER!=null&&(Build.MANUFACTURER.equalsIgnoreCase("xiaomi")||Build.MANUFACTURER.equalsIgnoreCase("redmi")||Build.MANUFACTURER.equalsIgnoreCase("poco"));
   if(xi&&!sp.getBoolean("autoask",false)){sp.edit().putBoolean("autoask",true).apply();dlg("التشغيل التلقائي","فعّل «التشغيل التلقائي» (Autostart) للتطبيق عشان التذكير يشتغل بعد إغلاقه.","فتح الإعدادات",()->openAutostart(),5);return;}n=5;}
  if(n==5){try{if(!Settings.canDrawOverlays(this)){dlg("العرض فوق التطبيقات","عشان كارت الصلاة على النبي يظهر بالتصميم الكامل فوق أي تطبيق مفتوح فعّل «السماح بالعرض فوق التطبيقات» للتطبيق.","فتح الإعدادات",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))),6);return;}}catch(Exception e){}n=6;}
  if(n==6){try{if(Build.VERSION.SDK_INT>=34&&!getSystemService(android.app.NotificationManager.class).canUseFullScreenIntent()){dlg("الإشعارات بملء الشاشة","عشان الكارت يظهر على شاشة القفل أو والشاشة مطفية فعّل «الإشعارات بملء الشاشة» للتطبيق.","فتح الإعدادات",()->startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,Uri.parse("package:"+getPackageName()))),7);return;}}catch(Exception e){}n=7;}
  if(n==7){boolean xi=Build.MANUFACTURER!=null&&(Build.MANUFACTURER.equalsIgnoreCase("xiaomi")||Build.MANUFACTURER.equalsIgnoreCase("redmi")||Build.MANUFACTURER.equalsIgnoreCase("poco"));
   if(xi&&!sp.getBoolean("popask",false)){sp.edit().putBoolean("popask",true).apply();dlg("النوافذ المنبثقة","افتح «صلاحيات أخرى» للتطبيق وفعّل «عرض النوافذ المنبثقة أثناء التشغيل في الخلفية» و«الشاشة المقفولة» عشان الكارت يظهر.","فتح الإعدادات",()->openPerm(),8);return;}}
 }
 public void onRequestPermissionsResult(int rc,String[] p,int[] g){super.onRequestPermissionsResult(rc,p,g);
  if(rc==2){boolean ok=false;for(int x:g)if(x==0)ok=true;
   if(ok)locate();else js("window.__locFail&&__locFail('"+(shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)?"denied":"perm")+"')");return;}
  if(rc==1){if(g.length>0&&g[0]==0)step(1);else dlg("الإشعارات مرفوضة","من غير الإذن مش هيظهر كارت التذكير. اضغط «فتح الإعدادات» واسمح بالإشعارات.","فتح الإعدادات",()->openNotifSettings(null),2);}
 }
 void perms(){step(0);}
 void ovStart(){try{if(!Tasbih.canDraw(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}Tasbih.start(this);}catch(Throwable t){}}
 Br br;
 class Br{
  SharedPreferences.Editor e(){return Sched.P(MainActivity.this).edit();}
  @JavascriptInterface public void start(float m,String order,String json,boolean x){e().putBoolean("run",true).putFloat("mins",m).putString("order",order).putString("json",json).apply();runOnUiThread(()->{perms();Sched.all(MainActivity.this);});}
  @JavascriptInterface public void stop(){e().putBoolean("run",false).apply();Sched.all(MainActivity.this);}
  @JavascriptInterface public void setMute(boolean m){e().putBoolean("mute",m).apply();}
  @JavascriptInterface public void setQuiet(boolean on,int f,int t){e().putBoolean("qon",on).putInt("qf",f).putInt("qt",t).apply();}
  @JavascriptInterface public void setSounds(boolean a,boolean b){e().putBoolean("snd",a).putBoolean("vib",b).apply();}
  /** صوت الأذان المختار في الصفحة: a1/a2/a3 → res/raw/adhan1..3 */
  @JavascriptInterface public void setAdhanSnd(String k){e().putString("adsnd",("a2".equals(k)||"a3".equals(k))?k:"a1").apply();}
  android.media.MediaPlayer pvMp;
  boolean pvOn;   // 22: فيه معاينة أذان شغالة دلوقتي (أذان المستخدم من ملف)
  /** 22: يقفل أي معاينة شغالة — الأذان اللي من ملف أو معاينة أذان التطبيق. مابيلمسش أذان الصلاة الحقيقي. */
  void pvStopAll(){
    try{ if(pvMp!=null){ try{pvMp.stop();}catch(Exception q){} try{pvMp.release();}catch(Exception q){} } }catch(Exception x){}
    pvMp=null;
    try{ if(pvOn) Snd.stop(MainActivity.this); }catch(Throwable t){}
    pvOn=false;
  }
  @JavascriptInterface public void adhanPreviewStop(){runOnUiThread(this::pvStopAll);}
  /** 23: تكه صوت صغيرة عند الضغط على أيقونة المسبحة العائمة — بتحترم كتم التطبيق */
  android.media.MediaPlayer tapMp;
  @JavascriptInterface public void tap(){
    try{
      android.content.SharedPreferences sp2=Sched.P(MainActivity.this);
      if(sp2.getBoolean("mute",false)||!sp2.getBoolean("snd",true))return;
      if(tapMp==null){
        tapMp=android.media.MediaPlayer.create(MainActivity.this,R.raw.tap);
        if(tapMp!=null){
          tapMp.setVolume(0.45f,0.45f);
          tapMp.setOnCompletionListener(x->{try{x.seekTo(0);}catch(Exception e){}});
        }
      }else{
        try{tapMp.seekTo(0);}catch(Exception e){}
      }
      if(tapMp!=null)tapMp.start();
    }catch(Throwable t){}
  }
  @JavascriptInterface public void prevAdhan(String k){runOnUiThread(()->{try{pvStopAll();
    int r="a2".equals(k)?R.raw.adhan2:"a3".equals(k)?R.raw.adhan3:R.raw.adhan1;
    pvMp=android.media.MediaPlayer.create(MainActivity.this,r);
    if(pvMp!=null){pvMp.setOnCompletionListener(x->{try{x.release();}catch(Exception y){}});pvMp.start();}}catch(Exception x){}});}
  /** 50: اختيار صوت تذكير الصلاة على النبي (r1 القديم / r2 «يا نور السماء») ومعاينته */
  @JavascriptInterface public String remSound(){try{return Sched.remSound(MainActivity.this);}catch(Throwable t){return "r1";}}
  @JavascriptInterface public void setRemSound(String k){try{Sched.remSound(MainActivity.this,k);}catch(Throwable t){}}
  @JavascriptInterface public void prevRem(String k){runOnUiThread(()->{try{pvStopAll();
    pvMp=android.media.MediaPlayer.create(MainActivity.this,Sched.remRes(k));
    if(pvMp!=null){pvMp.setOnCompletionListener(x->{try{x.release();}catch(Exception y){}});pvMp.start();}}catch(Exception x){}});}
  @JavascriptInterface public void prevAdhanStop(){runOnUiThread(this::pvStopAll);}
  @JavascriptInterface public void setJuma(boolean on,int m){e().putBoolean("jon",on).putInt("jm",m).apply();Sched.juma(MainActivity.this,0);}
  @JavascriptInterface public void setIst(boolean on,int a,int jm){e().putBoolean("ion",on).putInt("ia",a).apply();Sched.ist(MainActivity.this);}
  @JavascriptInterface public void setAdhan(String json){e().putString("adhan",json).apply();Sched.adhan(MainActivity.this);}
  @JavascriptInterface public void openLocSettings(String why){runOnUiThread(()->{try{if("off".equals(why))startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));else startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception e){}});}
  @JavascriptInterface public void requestLocation(){runOnUiThread(()->locate());}
  @JavascriptInterface public String notifState(){try{return notifPermOk()?Sched.state(MainActivity.this):"off";}catch(Exception e){return "ok";}}
  @JavascriptInterface public boolean batteryOk(){try{return getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());}catch(Exception e){return true;}}
  @JavascriptInterface public void fixNotifications(){runOnUiThread(()->step(0));}
  @JavascriptInterface public void permissions(){runOnUiThread(()->perms());}
  @JavascriptInterface public double cssWidth(){try{return w.getWidth()/(double)getResources().getDisplayMetrics().density;}catch(Exception e){return 0;}}
  @JavascriptInterface public void pageReady(){if(!(MainActivity.this instanceof CardActivity))runOnUiThread(()->showMain());}
  /** 77: الصفحة بتقول إن الكارت جاهز بمقاسه النهائي — بنظهره ساعتها بدل ما نستنى onPageFinished،
      فمافيش فريم بيبان فيه الكارت بنص لسه بيتظبط. */
  @JavascriptInterface public void cardReady(){if(MainActivity.this instanceof CardActivity)runOnUiThread(()->showCard());}
  @JavascriptInterface public double nextJuma(){SharedPreferences q=Sched.P(MainActivity.this);
   if(!q.getBoolean("jon",true))return 0;
   long t=q.getLong("nextJuma",0);
   /* 58: العداد في القائمة مايفضلش يقول «مش مفعّلة» بسبب وقت قديم محفوظ — لو القيمة صفر أو عدّت،
      بنحسب الخميس الجاي بنفس وقت المغرب المحفوظ. التنبيه نفسه زي ما هو. */
   if(t<=System.currentTimeMillis())t=Sched.nextDay(0,q.getInt("jm",1080),true,new int[]{java.util.Calendar.THURSDAY});
   return (double)t;}
  @JavascriptInterface public int nextJumaN(){return Sched.P(MainActivity.this).getInt("nextJumaN",1);}
  @JavascriptInterface public boolean isRunning(){return Sched.P(MainActivity.this).getBoolean("run",false);}
  @JavascriptInterface public double nextRem(){SharedPreferences q=Sched.P(MainActivity.this);return q.getBoolean("run",false)?(double)q.getLong("nextRem",0):0;}
  @JavascriptInterface public int jumaState(){return Sched.jumaState(MainActivity.this);}
  @JavascriptInterface public int jumaToggle(){return Sched.jumaToggle(MainActivity.this);}
  @JavascriptInterface public void close(){
   /* 101: «حسنا» على كارت الصلاة = صلاة واحدة على النبي في العدّاد المشترك.
      كارت الصلاة هو الوحيد اللي ليه رقم (card>=0)؛ كارت الاستجابة/الجمعة رقمه -1 فمش بيتحسب. */
   try{if(MainActivity.this.cardIdx()>=0)Counter.add(MainActivity.this,"salawat",1);}catch(Throwable t){}
   if(MainActivity.this instanceof CardActivity){Sched.stopJuma(MainActivity.this);
   /* 68: «حسنا» في كارت ساعة استجابة بيقفل الصوت زي كارت التذكير */
   Sched.stopIst(MainActivity.this);
   /* 94: الإشعار اللي فتح الكارت بيتشال معاه، وأي فتح مستني في الخانة بيتلغي.
      كان الكارت بيرجع يفتح مرة تانية بنفس الصلاة بعد «حسنا» — من نفس الإشعار اللي لسه شغال. */
   try{int nid=getIntent().getIntExtra("nid",-1);if(nid>0)getSystemService(android.app.NotificationManager.class).cancel(nid);}catch(Throwable t){}
   Sched.markClosed(getIntent().getIntExtra("card",-2));}
  runOnUiThread(()->{try{finishAndRemoveTask();}catch(Throwable t){try{finish();}catch(Throwable x){}}});}
  @JavascriptInterface public void istijaba(){}
  /* 100: وقت الأذان صوت التذكير بيتكتم — البطاقة تظهر زي ما هي بالظبط، والأذان يكمل */
  @JavascriptInterface public void speak(){if(Sched.P(MainActivity.this).getBoolean("mute",false))return;
   try{if(Snd.adhanOn())return;}catch(Throwable t){}
   try{android.media.MediaPlayer mp=android.media.MediaPlayer.create(MainActivity.this,Sched.remRes(Sched.remSound(MainActivity.this)));mp.setOnCompletionListener(x->x.release());mp.start();}catch(Exception x){}}
  @JavascriptInterface public boolean adhanOn(){try{return Snd.adhanOn();}catch(Throwable t){return false;}}
  @JavascriptInterface public boolean overlayState(){try{return Tasbih.on(MainActivity.this)&&Tasbih.canDraw(MainActivity.this);}catch(Throwable t){return false;}}
  @JavascriptInterface public void overlayAsk(){runOnUiThread(()->{try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}catch(Throwable t){}});}
  @JavascriptInterface public void overlaySet(boolean on){try{
    if(on&&!Tasbih.canDraw(MainActivity.this)){
      pendOv=true;
      runOnUiThread(()->{try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}catch(Throwable t){}});
      return;}
    pendOv=false;
    Tasbih.on(MainActivity.this,on);
    if(on)Tasbih.start(MainActivity.this);else Tasbih.stop(MainActivity.this);
  }catch(Throwable t){}}
  /** التشغيل التلقائي: لو مش موجود نفتح صفحة التطبيق */
  @JavascriptInterface public void openAutoStart(){runOnUiThread(()->{try{Intent i=new Intent();i.setComponent(new android.content.ComponentName("com.miui.securitycenter","com.miui.permcenter.autostart.AutoStartManagementActivity"));i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}catch(Exception e){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception x){}}});}
  /** نوافذ الخلفية المثبتة: محرر أذونات النظام، ولو مش موجود صفحة التطبيق */
  @JavascriptInterface public void openBgPerm(){runOnUiThread(()->{try{Intent i=new Intent("miui.intent.action.APP_PERM_EDITOR");i.putExtra("extra_pkgname",getPackageName());i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);}catch(Exception e){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));}catch(Exception x){}}});}
  @JavascriptInterface public void openBattery(){runOnUiThread(()->{try{startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,Uri.parse("package:"+getPackageName())));}catch(Throwable t){}});}
  @JavascriptInterface public void overlaySkin(String s){try{Tasbih.skin(MainActivity.this,s);TasbihService.restyleAll();}catch(Throwable t){}}
  @JavascriptInterface public void adhkSet(String json){try{org.json.JSONArray a=new org.json.JSONArray(json);java.util.ArrayList<String> l=new java.util.ArrayList<String>();for(int i=0;i<a.length();i++)l.add(a.optString(i,""));Tasbih.setList(MainActivity.this,l);}catch(Throwable t){}}
  /* ===== 101: العدّاد المشترك مع المسبحة ===== */
  /** ضغطة في المسبحة: بنبعت اسم الذكر زي ما هو، والتحويل للمفتاح في Counter. */
  @JavascriptInterface public void counterAdd(String dhikr){try{Counter.addDhikr(MainActivity.this,dhikr,1);}catch(Throwable t){}}
  /** الصفحة بتتقفل أو الزائر بيسيبها → نبعت اللي متجمّع حالًا. */
  @JavascriptInterface public void counterFlush(){try{Counter.flushNow(MainActivity.this);}catch(Throwable t){}}
  @JavascriptInterface public String tbState(){try{TbState s=Tasbih.load(MainActivity.this);
    org.json.JSONObject o=new org.json.JSONObject();org.json.JSONArray a=new org.json.JSONArray();
    for(String x:s.list)a.put(x);
    org.json.JSONObject cs=new org.json.JSONObject();
    for(java.util.Map.Entry<String,Integer> e:s.counts.entrySet())cs.put(e.getKey(),e.getValue().intValue());
    o.put("list",a);o.put("counts",cs);o.put("idx",s.idx);o.put("total",s.total());
    o.put("synced",Tasbih.p(MainActivity.this).getBoolean("synced",false));
    return o.toString();}catch(Throwable t){return "{}";}}
  @JavascriptInterface public String istState(){try{
    long now=System.currentTimeMillis();
    long[] w=Sched.istWin(MainActivity.this,now-60000L);
    org.json.JSONObject o=new org.json.JSONObject();
    o.put("start",w[0]);o.put("end",w[1]);o.put("now",now);
    long[] wed=Sched.istWinOn(MainActivity.this,now-60000L,java.util.Calendar.WEDNESDAY);
    long[] fri=Sched.istWinOn(MainActivity.this,now-60000L,java.util.Calendar.FRIDAY);
    /* لو إحنا جوه الساعة دلوقتي، الاختيار العادي بيروح للأسبوع اللي جاي والعدّاد يبقى غلط — فبنجيب النافذة الشغالة */
    long[] wl=Sched.istWinOn(MainActivity.this,now-6*3600000L,java.util.Calendar.WEDNESDAY);
    if(wl!=null&&wl[1]>now)wed=wl;
    long[] fl=Sched.istWinOn(MainActivity.this,now-6*3600000L,java.util.Calendar.FRIDAY);
    if(fl!=null&&fl[1]>now)fri=fl;
    if(wed!=null){o.put("ws",wed[0]);o.put("we",wed[1]);}
    if(fri!=null){o.put("fs",fri[0]);o.put("fe",fri[1]);}
    o.put("on",Sched.P(MainActivity.this).getBoolean("ion",true));
    return o.toString();}catch(Throwable t){return "{}";}}
  @JavascriptInterface public String tasksList(){try{return Tasks.all(MainActivity.this).toString();}catch(Throwable t){return "[]";}}
  @JavascriptInterface public String taskSave(String json){try{org.json.JSONObject o=new org.json.JSONObject(json);
    String id=o.optString("id");if(id.length()==0)id="t"+System.currentTimeMillis();
    o.put("id",id);
    org.json.JSONArray a=Tasks.all(MainActivity.this);boolean put=false;
    for(int i=0;i<a.length();i++){org.json.JSONObject e=a.optJSONObject(i);if(e!=null&&id.equals(e.optString("id"))){a.put(i,o);put=true;}}
    if(!put)a.put(o);
    Tasks.store(MainActivity.this,a);Tasks.schedule(MainActivity.this,o);
    return a.toString();}catch(Throwable t){return "[]";}}
  @JavascriptInterface public String taskDel(String id){try{org.json.JSONArray a=Tasks.all(MainActivity.this),b=new org.json.JSONArray();
    for(int i=0;i<a.length();i++){org.json.JSONObject e=a.optJSONObject(i);if(e!=null&&!id.equals(e.optString("id")))b.put(e);}
    Tasks.cancel(MainActivity.this,id);Tasks.store(MainActivity.this,b);return b.toString();}catch(Throwable t){return "[]";}}
  @JavascriptInterface public boolean silentPrayer(){return Sched.P(MainActivity.this).getBoolean("silent",false);}
  @JavascriptInterface public void setSilentPrayer(boolean v){Sched.P(MainActivity.this).edit().putBoolean("silent",v).apply();}
  @JavascriptInterface public String customAdhans(){try{return Sched.P(MainActivity.this).getString("cad","[]");}catch(Throwable t){return "[]";}}
  @JavascriptInterface public void pickAdhan(){runOnUiThread(()->{try{
    Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("audio/*");
    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivityForResult(i,77);}catch(Throwable t){try{
    Intent j=new Intent(Intent.ACTION_GET_CONTENT);j.setType("audio/*");startActivityForResult(j,77);}catch(Throwable t2){}}});}
  @JavascriptInterface public String adhanRename(String id,String name){try{org.json.JSONArray a=cadList();
    for(int i=0;i<a.length();i++){org.json.JSONObject o=a.optJSONObject(i);if(o!=null&&id.equals(o.optString("id"))){
      String n=name==null?"":name.trim();if(n.length()==0)n=o.optString("name");o.put("name",n);a.put(i,o);}}
    Sched.P(MainActivity.this).edit().putString("cad",a.toString()).apply();return a.toString();}catch(Throwable t){return "[]";}}
  @JavascriptInterface public String adhanDel(String id){runOnUiThread(this::pvStopAll);try{org.json.JSONArray a=cadList(),b=new org.json.JSONArray();
    for(int i=0;i<a.length();i++){org.json.JSONObject o=a.optJSONObject(i);
      if(o!=null&&id.equals(o.optString("id"))){try{new File(o.optString("path")).delete();}catch(Throwable t){}}
      else if(o!=null)b.put(o);}
    Sched.P(MainActivity.this).edit().putString("cad",b.toString()).apply();
    if(("c:"+id).equals(Sched.P(MainActivity.this).getString("adsnd","a1")))Sched.P(MainActivity.this).edit().putString("adsnd","a1").apply();
    return b.toString();}catch(Throwable t){return "[]";}}
  /** 9: ترتيب أذانات المستخدم (فوق/تحت) */
  @JavascriptInterface public String adhanMove(String id,int dir){try{org.json.JSONArray a=cadList();int at=-1;
    for(int i=0;i<a.length();i++){org.json.JSONObject o=a.optJSONObject(i);if(o!=null&&id.equals(o.optString("id"))){at=i;break;}}
    int to=at+dir;if(at>=0&&to>=0&&to<a.length()){org.json.JSONObject x=a.optJSONObject(at),y=a.optJSONObject(to);
      a.put(to,x);a.put(at,y);Sched.P(MainActivity.this).edit().putString("cad",a.toString()).apply();}
    return a.toString();}catch(Throwable t){return "[]";}}
  @JavascriptInterface public void adhanUse(String id){Sched.P(MainActivity.this).edit().putString("adsnd","c:"+id).apply();}
  @JavascriptInterface public void adhanPlay(String id){runOnUiThread(()->{try{org.json.JSONArray a=cadList();
    for(int i=0;i<a.length();i++){org.json.JSONObject o=a.optJSONObject(i);
      if(o!=null&&id.equals(o.optString("id"))){File f=new File(o.optString("path"));
        if(f.exists()){pvStopAll();Snd.playPath(MainActivity.this,f.getAbsolutePath(),2);pvOn=true;}break;}}}
    catch(Throwable t){}});}
  @JavascriptInterface public void adhanStop(){runOnUiThread(()->{try{Snd.stop(MainActivity.this);}catch(Throwable t){}});}
  @JavascriptInterface public void tbPush(String json){try{org.json.JSONObject o=new org.json.JSONObject(json);
    TbState s=new TbState();
    org.json.JSONArray a=o.optJSONArray("list");
    if(a!=null)for(int i=0;i<a.length();i++){String x=a.optString(i,"").trim();if(x.length()>0)s.list.add(x);}
    org.json.JSONObject cs=o.optJSONObject("counts");
    if(cs!=null){java.util.Iterator<String> it=cs.keys();while(it.hasNext()){String k=it.next();s.counts.put(k,Integer.valueOf(Math.max(0,cs.optInt(k,0))));}}
    s.setIdx(o.optInt("idx",0));
    if(s.list.isEmpty())s.list.addAll(Tasbih.list(MainActivity.this));
    Tasbih.setList(MainActivity.this,s.list);
    Tasbih.p(MainActivity.this).edit().putBoolean("synced",true).apply();
    Tasbih.store(MainActivity.this,s);
    try{sendBroadcast(new Intent(TasbihService.TB).setPackage(getPackageName()));}catch(Throwable t){}
   }catch(Throwable t){}}
  @JavascriptInterface public void shareText(String t){Intent i=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,t);startActivity(Intent.createChooser(i,null));}
  @JavascriptInterface public void share(String dataUrl,String text){
   try{byte[] by=Base64.decode(dataUrl.substring(dataUrl.indexOf(',')+1),Base64.DEFAULT);File d=new File(getCacheDir(),"share");d.mkdirs();File f=new File(d,"salawat.png");FileOutputStream o=new FileOutputStream(f);o.write(by);o.close();
    Uri u=Uri.parse("content://com.salawat.reminder.share/salawat.png");
    Intent i=new Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM,u).putExtra(Intent.EXTRA_TEXT,text).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    startActivity(Intent.createChooser(i,null));}catch(Exception x){}}
 }
}
