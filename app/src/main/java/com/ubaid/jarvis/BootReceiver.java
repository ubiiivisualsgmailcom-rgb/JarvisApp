package com.ubaid.jarvis;

import android.content.*;
import android.os.Build;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(new Intent(c, JarvisService.class));
    }
}
