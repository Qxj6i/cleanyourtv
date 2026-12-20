package com.gathin.tvhome;
import org.junit.Test;
import static org.junit.Assert.*;
public class OnePrayerServiceTest {
    @Test public void nextAlarmIsFutureAndWithinNextDay(){
        long now=1_797_000_000_000L;
        OnePrayerService.Event e=OnePrayerService.nextEvent(24.7136,46.6753,"Asia/Riyadh",now);
        assertNotNull(e);assertTrue(e.atMillis>now);assertTrue(e.atMillis-now<26L*60*60*1000);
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
