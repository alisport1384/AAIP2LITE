package dev.aaip2lite;
import java.time.*;
import java.time.format.DateTimeFormatter;
/** Injected clock/calendar makes local facts independently testable without an LLM or network. */
public final class ClockReply {
 public interface PersianDate {String format(Instant instant,ZoneId zone);}
 public static String answer(String question,Clock clock,PersianDate formatter){
  ZonedDateTime now=ZonedDateTime.now(clock);ZoneId zone=clock.getZone();int offset=RequestPlan.dayOffset(question);ZonedDateTime date=now.plusDays(offset);
  String label=offset==0?"امروز":offset==1?"فردا":offset==-1?"دیروز":"پس‌فردا";
  String result=label+": "+formatter.format(date.toInstant(),zone)+"\nمیلادی: "+date.format(DateTimeFormatter.ISO_LOCAL_DATE);
  if(RequestPlan.wantsTime(question))result+="\nساعت فعلی: "+now.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
  return result+"\nمنبع: ساعت دستگاه · "+zone.getId()+"\nبدون جست‌وجو یا اجرای مدل؛ صحت تنظیم ساعت گوشی فرض شده است.";
 }
 private ClockReply(){}
}
