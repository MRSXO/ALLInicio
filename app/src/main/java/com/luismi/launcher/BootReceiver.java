package com.luismi.launcher;
import android.content.*;
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(a) && !"android.intent.action.QUICKBOOT_POWERON".equals(a) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) return;
        try { c.startForegroundService(new Intent(c, BootService.class)); } catch (Exception e) {
            try { c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (Exception e2) { }
        }
    }
}
