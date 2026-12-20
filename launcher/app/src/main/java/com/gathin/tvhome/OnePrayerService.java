package com.gathin.tvhome;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** Offline prayer calculations and one-shot local alarms; no persistent background service. */
final class OnePrayerService {
    static final String KEY_ENABLED="one_prayer_alerts_enabled";
    static final String ACTION_ALARM="com.gathin.tvhome.ONE_PRAYER_ALARM";
    static final String EXTRA_PRAYER="prayer_name";
    private static final String CITY="one_prayer_city", LAT="one_prayer_lat", LON="one_prayer_lon", ZONE="one_prayer_timezone";
    private static final int REQUEST=7314;
    static final class City {
        final String id,zone; final double lat,lon;
        City(String id,double lat,double lon,String zone){this.id=id;this.lat=lat;this.lon=lon;this.zone=zone;}
    }
    static final class Event { final long atMillis; final int nameRes; Event(long at,int name){atMillis=at;nameRes=name;} }
    static final class Dashboard {
        final String city,nextPrayer; final long nextAt; final String[] times;
        Dashboard(String c,String n,long a,String[] t){city=c;nextPrayer=n;nextAt=a;times=t;}
    }
    private static final City[] CITIES={
        new City("jazan",16.8894,42.5511,"Asia/Riyadh"),new City("riyadh",24.7136,46.6753,"Asia/Riyadh"),
        new City("makkah",21.3891,39.8579,"Asia/Riyadh"),new City("jeddah",21.4858,39.1925,"Asia/Riyadh"),
        new City("madinah",24.5247,39.5692,"Asia/Riyadh"),new City("dammam",26.4207,50.0888,"Asia/Riyadh"),
        new City("dubai",25.2048,55.2708,"Asia/Dubai"),new City("cairo",30.0444,31.2357,"Africa/Cairo")
    };
    private OnePrayerService(){}
    static City[] cities(){return CITIES.clone();}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(Config.SETTINGS_NAME,Context.MODE_PRIVATE);}
    static boolean alertsEnabled(Context c){return prefs(c).getBoolean(KEY_ENABLED,false);}
    static boolean configured(Context c){SharedPreferences p=prefs(c);return p.contains(LAT)&&p.contains(LON)&&p.contains(ZONE);}
    static String cityLabel(Context c){return configured(c)?cityLabel(c,prefs(c).getString(CITY,"")):c.getString(R.string.one_prayer_choose_city);}
    static String cityLabel(Context c,String id){
        int r=0;
        switch(id){case "jazan":r=R.string.one_prayer_city_jazan;break;case "riyadh":r=R.string.one_prayer_city_riyadh;break;
        case "makkah":r=R.string.one_prayer_city_makkah;break;case "jeddah":r=R.string.one_prayer_city_jeddah;break;
        case "madinah":r=R.string.one_prayer_city_madinah;break;case "dammam":r=R.string.one_prayer_city_dammam;break;
        case "dubai":r=R.string.one_prayer_city_dubai;break;case "cairo":r=R.string.one_prayer_city_cairo;break;}
        return r==0?c.getString(R.string.one_prayer_custom_coordinates):c.getString(r);
    }
    static void saveCity(Context c,City city){prefs(c).edit().putString(CITY,city.id).putString(ZONE,city.zone)
        .putFloat(LAT,(float)city.lat).putFloat(LON,(float)city.lon).apply();}
    static void saveCustom(Context c,double lat,double lon,String zone){
        if(!Double.isFinite(lat)||!Double.isFinite(lon)||lat< -90||lat>90||lon< -180||lon>180||zone==null||zone.trim().isEmpty())
            throw new IllegalArgumentException("Invalid coordinates");
        prefs(c).edit().putString(CITY,"custom").putString(ZONE,zone).putFloat(LAT,(float)lat).putFloat(LON,(float)lon).apply();
    }
    static Dashboard dashboard(Context c,long now){
        if(!configured(c))return null;
        SharedPreferences p=prefs(c);double lat=p.getFloat(LAT,0),lon=p.getFloat(LON,0);
        TimeZone zone=TimeZone.getTimeZone(p.getString(ZONE,TimeZone.getDefault().getID()));
        Calendar date=Calendar.getInstance(zone);date.setTimeInMillis(now);
        OnePrayerCalculator.Times t=OnePrayerCalculator.calculate(date,lat,lon,zone.getOffset(now)/3600000d,
                OnePrayerCalculator.Method.UMM_AL_QURA,false,1);
        double[] mins={t.fajr,t.dhuhr,t.asr,t.maghrib,t.isha};String[] times=new String[5];
        boolean h24=android.text.format.DateFormat.is24HourFormat(c);
        for(int i=0;i<5;i++)times[i]=formatTime(mins[i],h24);
        Event next=nextEvent(lat,lon,zone.getID(),now);
        return next==null?null:new Dashboard(cityLabel(c),c.getString(next.nameRes),next.atMillis,times);
    }
    static Event nextEvent(double lat,double lon,String zoneId,long now){
        if(!Double.isFinite(lat)||!Double.isFinite(lon)||lat< -90||lat>90||lon< -180||lon>180||zoneId==null)
            throw new IllegalArgumentException("Invalid location");
        TimeZone zone=TimeZone.getTimeZone(zoneId);Calendar midnight=Calendar.getInstance(zone);midnight.setTimeInMillis(now);
        midnight.set(Calendar.HOUR_OF_DAY,0);midnight.set(Calendar.MINUTE,0);midnight.set(Calendar.SECOND,0);midnight.set(Calendar.MILLISECOND,0);
        int[] names={R.string.one_prayer_fajr,R.string.one_prayer_dhuhr,R.string.one_prayer_asr,R.string.one_prayer_maghrib,R.string.one_prayer_isha};
        for(int d=0;d<3;d++){
            Calendar date=(Calendar)midnight.clone();date.add(Calendar.DAY_OF_YEAR,d);
            double offset=zone.getOffset(date.getTimeInMillis())/3600000d;
            OnePrayerCalculator.Times t=OnePrayerCalculator.calculate(date,lat,lon,offset,OnePrayerCalculator.Method.UMM_AL_QURA,false,1);
            double[] m={t.fajr,t.dhuhr,t.asr,t.maghrib,t.isha};
            for(int i=0;i<5;i++){if(!Double.isFinite(m[i]))continue;Calendar at=(Calendar)date.clone();at.add(Calendar.MINUTE,(int)Math.round(m[i]));
                if(at.getTimeInMillis()>now+1000)return new Event(at.getTimeInMillis(),names[i]);}
        }
        return null;
    }
    static String formatTime(double minutes,boolean h24){
        if(!Double.isFinite(minutes))return "--:--";
        int m=Math.floorMod((int)Math.round(minutes),1440);Calendar c=Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.set(2000,Calendar.JANUARY,1,m/60,m%60,0);
        SimpleDateFormat f=new SimpleDateFormat(h24?"HH:mm":"h:mm a",Locale.getDefault());f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(c.getTime());
    }
    static String formatCountdown(long millis){long n=Math.max(0,millis/60000),h=n/60,m=n%60;return String.format(Locale.getDefault(),"%d:%02d",h,m);}
    static void schedule(Context c){
        if(!alertsEnabled(c)||!configured(c)){cancel(c);return;}
        SharedPreferences p=prefs(c);Event e=nextEvent(p.getFloat(LAT,0),p.getFloat(LON,0),p.getString(ZONE,TimeZone.getDefault().getID()),System.currentTimeMillis());
        if(e==null){cancel(c);return;}
        Intent i=new Intent(c,OnePrayerAlarmReceiver.class).setAction(ACTION_ALARM).putExtra(EXTRA_PRAYER,c.getString(e.nameRes));
        PendingIntent pi=PendingIntent.getBroadcast(c,REQUEST,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);if(a==null)return;
        if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.S && a.canScheduleExactAlarms()) a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,e.atMillis,pi);\n        else if(Build.VERSION.SDK_INT>=Build.VERSION_CODES.M) a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,e.atMillis,pi);\n        else a.set(AlarmManager.RTC_WAKEUP,e.atMillis,pi);
    }
    static void cancel(Context c){
        Intent i=new Intent(c,OnePrayerAlarmReceiver.class).setAction(ACTION_ALARM);
        PendingIntent pi=PendingIntent.getBroadcast(c,REQUEST,i,PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
        if(pi!=null){AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);if(a!=null)a.cancel(pi);pi.cancel();}
    }
}
