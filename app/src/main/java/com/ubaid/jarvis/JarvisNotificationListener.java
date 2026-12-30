package com.ubaid.jarvis;

import android.service.notification.*;
import android.util.Log;

public class JarvisNotificationListener extends NotificationListenerService {
    @Override public void onNotificationPosted(StatusBarNotification sbn) {
        CharSequence t = sbn.getNotification().extras.getCharSequence("android.text");
        if (t != null && (t.toString().contains("OTP") || t.toString().contains("PIN"))) {
            Log.d("JARVIS", "OTP Guarded: " + t);
        }
    }
}
