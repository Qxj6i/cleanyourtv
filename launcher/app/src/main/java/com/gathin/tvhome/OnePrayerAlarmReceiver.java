package com.gathin.tvhome;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
/** Displays a prayer alert and immediately schedules only the next one-shot alarm. */
public final class OnePrayerAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        if(intent==null)return;
        if(OnePrayerService.ACTION_ALARM.equals(intent.getAction())){
            String prayer=intent.getStringExtra(OnePrayerService.EXTRA_PRAYER);
            if(prayer!=null)OnePrayerOverlay.show(context,prayer);
        }
        OnePrayerService.schedule(context);
    }
}
