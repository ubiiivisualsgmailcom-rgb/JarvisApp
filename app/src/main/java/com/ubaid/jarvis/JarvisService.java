package com.ubaid.jarvis;
import android.app.*;
import android.content.Intent;
import android.os.*;
public class JarvisService extends Service {
  @Override public int onStartCommand(Intent i, int f, int id) {
    if (Build.VERSION.SDK_INT >= 26) {
      NotificationChannel c = new NotificationChannel("jarvis","JARVIS",NotificationManager.IMPORTANCE_LOW);
      ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
    }
    Notification n = new Notification.Builder(this,"jarvis")
      .setContentTitle("JARVIS").setContentText("Active")
      .setSmallIcon(android.R.drawable.ic_btn_speak_now).build();
    startForeground(1, n);
    return START_STICKY;
  }
  @Override public IBinder onBind(Intent i){ return null; }
}
