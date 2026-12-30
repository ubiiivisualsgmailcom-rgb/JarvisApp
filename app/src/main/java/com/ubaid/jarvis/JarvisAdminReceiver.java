package com.ubaid.jarvis;

import android.app.admin.DeviceAdminReceiver;
import android.content.Context;
import android.content.Intent;

public class JarvisAdminReceiver extends DeviceAdminReceiver {
    @Override
    public void onPasswordFailed(Context c, Intent i) {
        int fails = c.getSharedPreferences("jarvis", Context.MODE_PRIVATE).getInt("fails", 0) + 1;
        c.getSharedPreferences("jarvis", Context.MODE_PRIVATE).edit().putInt("fails", fails).apply();
        c.startForegroundService(new Intent(c, JarvisService.class).putExtra("intruder", fails));
    }
}
