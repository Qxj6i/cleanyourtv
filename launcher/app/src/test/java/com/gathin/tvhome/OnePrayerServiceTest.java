package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class OnePrayerServiceTest {
    @Test public void nextAlarmIsFutureAndWithinNextDay(){
        long now=1_797_000_000_000L;
        OnePrayerService.Event e=OnePrayerService.nextEvent(24.7136,46.6753,"Asia/Riyadh",now);
        assertNotNull(e);assertTrue(e.atMillis>now);assertTrue(e.atMillis-now<26L*60*60*1000);
    }
    @Test public void calculatorConvertsLocalPrayerMinutesToEpoch() {
        java.util.TimeZone zone=java.util.TimeZone.getTimeZone("Asia/Riyadh");
        java.util.Calendar day=java.util.Calendar.getInstance(zone);
        day.set(2026,java.util.Calendar.DECEMBER,20,0,0,0);day.set(java.util.Calendar.MILLISECOND,0);
        long at=OnePrayerCalculator.toEpochMillis(day,330);
        java.util.Calendar result=java.util.Calendar.getInstance(zone);result.setTimeInMillis(at);
        assertEquals(5,result.get(java.util.Calendar.HOUR_OF_DAY));assertEquals(30,result.get(java.util.Calendar.MINUTE));
    }
    @Test public void formatsTwelveAndTwentyFourHourTimes(){
        assertEquals("05:07",OnePrayerService.formatTime(307,true));
        assertEquals("5:07 AM",OnePrayerService.formatTime(307,false));
        assertEquals("12:00 AM",OnePrayerService.formatTime(0,false));
    }
    @Test public void countdownIsClampedAndFormatted(){
        assertEquals("0:00",OnePrayerService.formatCountdown(-50000));
        assertEquals("2:05",OnePrayerService.formatCountdown(125L*60000));
    }
    @Test public void rejectsInvalidCoordinates(){
        try{OnePrayerService.nextEvent(91,0,"Asia/Riyadh",System.currentTimeMillis());fail("invalid latitude accepted");}
        catch(IllegalArgumentException expected){}
    }
}
