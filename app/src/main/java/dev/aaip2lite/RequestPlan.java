package dev.aaip2lite;
import java.util.Locale;
/** Local routing selects a small schema; tool execution remains permission-validated. */
public final class RequestPlan {
 public static String normalized(String q){return q.toLowerCase(Locale.ROOT).replace('ي','ی').replace('ك','ک').replace('\u200c',' ').replaceAll("\\s+"," ").trim();}
 private static boolean any(String q,String... words){for(String word:words)if(q.contains(word))return true;return false;}
 public static boolean clock(String raw){String q=normalized(raw);
  if(any(q,"انتشار","تولد","تاریخچه","تاریخ ایران","تاریخ جهان","خبر","قیمت","هوا","جلسه","release","birthday","history","آموزش","کد","بنویس","تبدیل","نیویورک","لندن","توکیو","new york","london","بیدار","باید","بهتر","wake","meeting","should"))return false;
  if(q.matches("[؟?! .]*(ساعت چنده|ساعت چند است|تاریخ چنده|چه روزیه|what time is it|what is the date|what's the date)[؟?! .]*"))return true;
  return any(q,"امروز","فردا","دیروز","الان","today","tomorrow","yesterday")&&any(q,"تاریخ","چندمه","چندم","چند شنبه","چندشنبه","چه روز","ساعت","date","time","day is");
 }
 public static int dayOffset(String raw){String q=normalized(raw);return any(q,"پس فردا","پسفردا")?2:any(q,"فردا","tomorrow")?1:any(q,"دیروز","yesterday")?-1:0;}
 public static boolean wantsTime(String raw){return any(normalized(raw),"ساعت","time");}
 public static boolean wantsHistory(String raw){return any(normalized(raw),"قبلی","قبل","ادامه","همون","همان","این را","اون","دوباره","آن را","continue","again","previous","that"," it");}
 public static boolean wantsMemory(String raw){return any(normalized(raw),"حافظه","یادت","پروژه","workspace","memory");}
 public static boolean wantsWeb(String raw){return any(normalized(raw),"جستجو","جست و جو","جست‌وجو","اینترنت","وب","منبع","آخرین","جدیدترین","خبر","قیمت","آب و هوا","search","latest","news","weather","today's price");}
 public static String tools(String raw,boolean webAllowed){String q=normalized(raw);StringBuilder s=new StringBuilder();
  if(any(q,"فایل","file","پوشه","folder"))s.append("file.list {},file.read {path},file.write {path,text};");
  if(any(q,"محاسبه","حساب کن","calculate","ریاضی"))s.append("math.calculate {expression};");
  if(any(q,"حافظه","یادت","memory"))s.append("memory.search {query},memory.propose {title,body,source,category};");
  if(any(q,"تصویر","عکس","image","svg"))s.append("image.svg {text,path};");
  if(any(q,"پایتون","python","bash","ترمینال","اجرای کد","اسکریپت"))s.append("bash.run {command,timeout} (optional trusted bridge);");
  if(any(q,"git","گیت","کلون"))s.append("git.clone {url,path},git.status {path},git.diff {path} (optional bridge);");
  if(webAllowed&&wantsWeb(raw))s.append("web.search {query};");return s.toString();
 }
 public static String system(String catalog){String base=ChatPolicy.conversationSystem();return catalog.isEmpty()?base:base+"\nبرای فراخوانی ابزار فقط JSON با کلیدهای tool و args؛ در غیر این صورت پاسخ عادی. نتیجه را جعل نکن. "+catalog;}
 private RequestPlan(){}
}
