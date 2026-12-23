package dev.aaip2lite;
import java.time.*;import java.util.Date;
import org.junit.Test;import static org.junit.Assert.*;
import com.ibm.icu.text.DateFormat;import com.ibm.icu.util.ULocale;
public class ClockReplyTest {
 private String reply(String q,String instant,String zone){return ClockReply.answer(q,Clock.fixed(Instant.parse(instant),ZoneId.of(zone)),(time,z)->{DateFormat f=DateFormat.getDateInstance(DateFormat.FULL,new ULocale("fa_IR@calendar=persian"));f.setTimeZone(com.ibm.icu.util.TimeZone.getTimeZone(z.getId()));return f.format(Date.from(time));});}
 @Test public void screenshotRoutesToLocalClock(){for(String q:new String[]{"امروز چه تاریخه","امروز چه تاریخیه؟","تاریخ امروز چنده؟","امروز چند شنبه است؟","ساعت چنده؟","الان ساعت چنده؟","what time is it?","what is the date today?"})assertTrue(q,RequestPlan.clock(q));}
 @Test public void otherTasksAreNotHijacked(){for(String q:new String[]{"امروز چه خبر است؟","قیمت امروز دلار؟","تاریخ انتشار اندروید امروز اعلام شد؟","تاریخ ایران را توضیح بده","فردا ساعت چند باید بیدار شوم؟","ساعت لندن چنده؟"})assertFalse(q,RequestPlan.clock(q));}
 @Test public void persianNewYearAndGregorianActualClock(){String s=reply("امروز چه تاریخه","2025-03-21T08:00:00Z","Asia/Tehran");assertTrue(s.contains("2025-03-21"));assertTrue(s.contains("۱۴۰۴"));assertTrue(s.contains("فروردین"));assertTrue(s.contains("Asia/Tehran"));}
 @Test public void timezoneBoundaryNotServerDate(){String s=reply("امروز چه تاریخه","2025-03-20T22:00:00Z","Asia/Tehran");assertTrue(s.contains("2025-03-21"));}
 @Test public void tomorrowUsesCalendarDateNotFixed86400(){String s=reply("فردا چه تاریخیه","2025-03-29T12:00:00Z","Europe/Helsinki");assertTrue(s.contains("2025-03-30"));}
 @Test public void clockReportsSourceAndActualLocalTime(){String s=reply("ساعت چنده؟","2025-03-21T08:00:00Z","Asia/Tehran");assertTrue(s.contains("11:30:00"));assertTrue(s.contains("ساعت دستگاه"));}
}
