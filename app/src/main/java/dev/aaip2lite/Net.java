package dev.aaip2lite;
import java.net.*;import java.io.*;import java.nio.charset.StandardCharsets;
public final class Net {
 public static String request(String method,String address,String token,String body) throws Exception {
  URL url=new URL(address);
  for(int hop=0;hop<6;hop++){
   if(!url.getProtocol().equals("https")&&!(url.getProtocol().equals("http")&&url.getHost().equals("127.0.0.1")&&url.getPort()==8765))throw new IOException("نشانی شبکه مجاز نیست");
   HttpURLConnection c=(HttpURLConnection)url.openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(15000);c.setReadTimeout(45000);c.setRequestMethod(method);c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","Mozilla/5.0 (Android) AAIP2LITE/0.1.1");
   if(!token.isEmpty()&&(url.getHost().equals("huggingface.co")||(url.getHost().equals("127.0.0.1")&&url.getPort()==8765)))c.setRequestProperty("Authorization","Bearer "+token);
   if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type",url.getPath().contains("/commit/")?"application/x-ndjson":"application/json");try(OutputStream o=c.getOutputStream()){o.write(body.getBytes(StandardCharsets.UTF_8));}}
   int code=c.getResponseCode();
   if(code>=300&&code<400&&method.equals("GET")){String next=c.getHeaderField("Location");c.disconnect();url=new URL(url,next);continue;}
   try(InputStream in=code<400?c.getInputStream():c.getErrorStream()){
    ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while(in!=null&&(n=in.read(buf))!=-1){if(b.size()+n>4194304)throw new IOException("پاسخ شبکه بیش از حد بزرگ است");b.write(buf,0,n);}
    if(code>=400)throw new IOException("HTTP "+code+" — اتصال/مجوز یا سرویس را بررسی کن");return b.toString("UTF-8");
   }finally{c.disconnect();}
  }throw new IOException("تعداد تغییر مسیر زیاد است");
 }
 public static String encode(String x) throws Exception{return URLEncoder.encode(x,"UTF-8").replace("+","%20");}
}
