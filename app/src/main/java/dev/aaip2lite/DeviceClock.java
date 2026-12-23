package dev.aaip2lite;
import android.icu.text.DateFormat;
import android.icu.util.ULocale;
import java.time.Clock;
import java.util.Date;
/** Public Android ICU Persian calendar; no remote request or model dependency. */
public final class DeviceClock {
 public static String answer(String question){return ClockReply.answer(question,Clock.systemDefaultZone(),(instant,zone)->{
  DateFormat f=DateFormat.getDateInstance(DateFormat.FULL,new ULocale("fa_IR@calendar=persian"));
  f.setTimeZone(android.icu.util.TimeZone.getTimeZone(zone.getId()));return f.format(Date.from(instant));
 });}
 private DeviceClock(){}
}
