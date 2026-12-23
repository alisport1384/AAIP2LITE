package dev.aaip2lite;
import java.util.Locale;
import java.util.regex.*;
/** Conservative extraction: never scrape selected digits out of a word problem. */
public final class CalculationPlan {
 public static final class Plan {public final boolean arithmetic;public final String expression;Plan(boolean a,String e){arithmetic=a;expression=e;}}
 public static String normalize(String raw){StringBuilder b=new StringBuilder();for(char c:raw.toCharArray()){if(c>='۰'&&c<='۹')c=(char)('0'+c-'۰');else if(c>='٠'&&c<='٩')c=(char)('0'+c-'٠');else if(c=='٫')c='.';else if(c=='٪')c='%';else if(c=='×'||c=='✕')c='*';else if(c=='÷')c='/';else if(c=='−'||c=='–')c='-';else if(c=='ي')c='ی';else if(c=='ك')c='ک';else if(c=='\u200c')c=' ';b.append(c);}return b.toString().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ").trim();}
 public static Plan plan(String raw){
  String s=normalize(raw),original=s;
  // Only known request wrappers are removed, never arbitrary prose or punctuation.
  s=s.replaceFirst("^(لطفا |لطفاً |please )","");
  s=s.replaceFirst("^(calculate|compute|evaluate|what is|what's|حساب کن|محاسبه کن|محاسبه|حاصل|نتیجه)[: ]+","");
  s=s.replaceFirst("(?i)[.؟?،,؛; ]*(reply with (the )?(digit|number|result) only|just (the )?(answer|number)|فقط (عدد|جواب|نتیجه)( را)?( بگو| بنویس)?)\\.?$","");
  s=s.replaceFirst("[؟? ]*(چند می شود|چند میشود|چنده|چند است|چند میشه|چند می شه|را حساب کن|رو حساب کن|را محاسبه کن|حساب کن|محاسبه کن)[؟?!. ]*$","");
  s=s.replaceFirst("[؟?! ]+$","").replaceFirst("\\s*=\\s*$","").trim();
  boolean explicit=original.matches("(?s)^(?:please |لطفاً |لطفا )?(calculate|compute|evaluate|حساب کن|محاسبه کن|محاسبه|حاصل|نتیجه)[: ].*")||original.matches("(?s).*(حساب کن|محاسبه کن)[؟?!. ]*$");
  if(!explicit&&s.matches("[0-9]{4}[-/][0-9]{1,2}[-/][0-9]{1,2}"))return new Plan(true,null);
  s=s.replace("به علاوه","+").replace("بعلاوه","+").replace("منهای","-").replace("ضربدر","*").replace("تقسیم بر","/").replaceAll("\\bplus\\b","+").replaceAll("\\bminus\\b","-").replaceAll("\\btimes\\b","*").replace("divided by","/");
  // Explicit percent-of has one defined meaning. Contextual percentage additions are rejected.
  Matcher percent=Pattern.compile("^([+-]?[0-9]+(?:\\.[0-9]+)?) (?:درصد|percent of|% of) ([+-]?[0-9]+(?:\\.[0-9]+)?)$").matcher(s);
  if(percent.matches())s="("+percent.group(1)+"/100)*("+percent.group(2)+")";
  if(s.matches("[0-9.()+*/\\s-]+")&&s.matches("(?s).*[0-9].*"))return new Plan(true,s);
  boolean arithmetic=original.matches("(?s).*[0-9]\\s*[+*/^%=×÷-]\\s*[0-9(].*")||original.matches("(?s).*(محاسبه|حساب کن|جمع|تفریق|ضرب|تقسیم|درصد|ریاضی|معادله|انتگرال|مشتق|جذر|توان|به علاوه|منهای|calculate|compute|arithmetic|percent|square root|squared|cubed|power|solve|integral|derivative).*" );
  if(original.matches("(?s).*[0-9].*")&&original.matches("(?s).*(چند|چقدر|چقد|چه تعداد|how many|how much|plus|minus|times|divided by).*"))arithmetic=true;
  if(original.matches("(?s).*[0-9](?:[eE][+-]?[0-9]|[,٬][0-9]|\\s*%).*")||original.matches("(?s).*\\b(sqrt|sin|cos|tan|log|exp)\\s*\\(.*"))arithmetic=true;
  return new Plan(arithmetic,null);
 }
 public static String answer(Plan p){if(p.expression==null)return "پاسخ عددی حدس نمی‌زنم. عبارت مبهم یا خارج از دامنهٔ موتور حساب است. فعلاً چهارعمل اصلی، اعشار و پرانتز پشتیبانی می‌شود؛ مثلاً (12.5+7)/3. برای درصد بنویس «۲۰ درصد ۲۵۰». توان، توابع، مسئلهٔ متنی و درصدِ مبهم خودکار محاسبه نمی‌شوند.";
  try{Calculator.Result r=Calculator.evaluate(p.expression);return "عبارت: "+p.expression+"\nنتیجه: "+r.display()+"\nمنبع: موتور حساب قطعی؛ محاسبات میانی کسر دقیق، بدون مدل یا وب.";}catch(IllegalArgumentException|ArithmeticException e){return "محاسبه انجام نشد: "+e.getMessage()+"\nهیچ جواب عددی حدسی تولید نشد.";}
 }
 private CalculationPlan(){}
}
