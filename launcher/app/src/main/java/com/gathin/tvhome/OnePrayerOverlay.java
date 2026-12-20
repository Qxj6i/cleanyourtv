package com.gathin.tvhome;
import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;
/** Glass pill shown in Home or as an opt-in application overlay for 15 seconds. */
final class OnePrayerOverlay {
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static Holder current;
    private OnePrayerOverlay(){}
    static void show(Context c,String prayer){
        if(MainActivity.showPrayerAlertInHome(c,prayer))return;
        if(!Settings.canDrawOverlays(c))return;
        MAIN.post(()->showWindow(c.getApplicationContext(),prayer));
    }
    private static void showWindow(Context c,String prayer){
        WindowManager wm=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);if(wm==null)return;remove();
        TextView pill=new TextView(c);pill.setText(c.getString(R.string.one_prayer_alert_message,prayer));
        pill.setTextColor(0xFFF5F8FC);pill.setTextSize(15);pill.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        pill.setPadding(dp(c,22),dp(c,14),dp(c,22),dp(c,14));
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xEF26394D,0xE6101B29});
        bg.setCornerRadius(dp(c,30));bg.setStroke(dp(c,1),0x776BA9E8);pill.setBackground(bg);pill.setElevation(dp(c,12));
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.END;lp.x=dp(c,26);lp.y=dp(c,34);
        try{wm.addView(pill,lp);Holder h=new Holder(wm,pill);current=h;MAIN.postDelayed(()->{if(current==h)remove();},15000);}
        catch(WindowManager.BadTokenException|SecurityException ignored){current=null;}
    }
    private static void remove(){Holder h=current;current=null;if(h!=null)try{h.wm.removeView(h.view);}catch(IllegalArgumentException ignored){}}
    private static int dp(Context c,int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    private static final class Holder{final WindowManager wm;final TextView view;Holder(WindowManager w,TextView v){wm=w;view=v;}}
}
