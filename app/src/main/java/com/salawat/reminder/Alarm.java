package com.salawat.reminder;
import android.content.*;
public class Alarm extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){String a=i.getAction();boolean tn="REMIND".equals(a)||"IST".equals(a)||"IST2".equals(a)||"ISTPOST".equals(a)||"JUMA".equals(a)||"ADHAN".equals(a)||"TASK".equals(a)||"HEAL".equals(a);if(tn)Sched.addPr(goAsync());try{run(c,i);}finally{if(tn)Sched.endIfIdle();}}
 void run(Context c,Intent i){Snd.recover(c);
  String a=i.getAction();if(a==null)return;
  if(a.equals("REMIND"))Sched.fireRemind(c);
  else if(a.equals("CALLCHK"))Sched.flush(c);
  else if(a.equals("ADHAN"))Sched.fireAdhan(c);
  else if(a.equals("TASK"))Tasks.fire(c,i.getStringExtra("id"));
  else if(a.equals("IST"))Sched.fireIst(c);
  else if(a.equals("IST2"))Sched.fireIst2(c);
  else if(a.equals("ISTPOST"))Sched.postIst(c);
  else if(a.equals("HEAL"))Sched.all(c,false);
  else if(a.equals("JUMA")){int n=i.getIntExtra("n",1);if(!Sched.quiet(Sched.P(c)))Sched.notify(c,3,"juma","ليلة الجمعة ﷺ","اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى سَيِّدِنَا مُحَمَّدٍ وعلى آله وصحبه ("+n+"/10)",-1);Sched.juma(c,n+1>10?0:n+1);}
 }
}
