package dev.aaip2lite;
import java.net.URI;
import java.util.Locale;
/** Testable deterministic control policy, not an intent-classification model. */
public final class ChatPolicy {
 public static final String DEFAULT_EDGE="https://edgesearch-test-23568913.qwen-rag.workers.dev/api/v1/search";
 public static String endpoint(String input) {
  String s=input==null?"":input.trim();if(s.isEmpty())s=DEFAULT_EDGE;
  URI u=URI.create(s);
  if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getFragment()!=null)throw new IllegalArgumentException("نشانی EdgeSearch باید HTTPS معتبر و بدون اطلاعات ورود باشد");
  String path=u.getRawPath();if(path==null||path.isEmpty()||path.equals("/"))path="/api/v1/search";
  StringBuilder query=new StringBuilder();if(u.getRawQuery()!=null)for(String part:u.getRawQuery().split("&")){if(!part.matches("(?i)(q|query)(=.*)?")&&!part.isEmpty()){if(query.length()>0)query.append('&');query.append(part);}}
  return "https://"+u.getRawAuthority()+path+(query.length()>0?"?"+query:"");
 }
 public static boolean greeting(String message){String q=message.trim().toLowerCase(Locale.ROOT).replaceAll("[!؟?،,.\\s]+"," ").trim();return q.matches("سلام|سلام خوبی|سلام چطوری|درود|درود بر تو|hi|hello|hey|خوبی|چطوری|ممنون|مرسی|متشکرم");}
 /** Automatic mode never pre-searches. The model can request web.search for non-greetings. */
 public static boolean initialSearch(String message,String mode){return "always".equals(mode)&&!greeting(message);}
 public static boolean allowWeb(String message,String mode){return !"off".equals(mode)&&!greeting(message);}
 public static boolean conversational(String message){String q=message.trim().toLowerCase(Locale.ROOT);return greeting(q)||q.matches("(?s)(سلام[ ،!؟?]*)?(اسم[ت شما]*|نام[ت شما]*|تو کی|شما کی|خودت[ را]* معرفی).*?")||q.matches("(?s)(hi|hello)[ ,!]*(what.*name.*|who are you.*)");}
 public static String conversationSystem(){return "You are AAIP2LITE, a helpful assistant. Answer briefly in the user's language. Your name is AAIP2LITE. Do not invent facts.";}
 public static String clip(String text,int max){return text.length()>max?text.substring(0,max)+" [truncated]":text;}
}
