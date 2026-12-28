package com.luismi.launcher;
import android.app.*;
import android.content.*;
import android.os.*;
public class BootService extends Service {
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        NotificationChannel ch = new NotificationChannel("boot", "ALLInicio", NotificationManager.IMPORTANCE_LOW);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        startForeground(7, new Notification.Builder(this, "boot").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("ALLInicio").setContentText("Abriendo tu pantalla…").build());
        new Handler(getMainLooper()).postDelayed(() -> {
            try { startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e) { }
            stopForeground(true); stopSelf();
        }, 3000);
        return START_NOT_STICKY;
    }
}
