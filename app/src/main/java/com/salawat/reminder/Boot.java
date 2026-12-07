package com.salawat.reminder;
import android.content.*;
public class Boot extends BroadcastReceiver{public void onReceive(Context c,Intent i){Snd.recover(c);Sched.all(c);Tasks.scheduleAll(c);}}
