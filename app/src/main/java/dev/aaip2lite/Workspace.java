package dev.aaip2lite;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;
import org.json.*;
public final class Workspace {
 public final String id;public final File dir;
 public Workspace(File root,String name) throws IOException {
  if(!name.matches("[A-Za-z0-9_-]{1,64}"))throw new IOException("شناسهٔ فضای کاری باید انگلیسی، عدد یا خط تیره باشد");
  id=name;dir=new File(root,name);if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("ساخت فضای کاری ناموفق بود");
 }
 public File file(String relative) throws IOException {
  File f=new File(dir,relative).getCanonicalFile();String base=dir.getCanonicalPath()+File.separator;
  if(!f.getPath().startsWith(base))throw new IOException("مسیر خارج از فضای کاری");return f;
 }
 public void write(String path,String value) throws Exception {
  byte[] raw=value.getBytes(StandardCharsets.UTF_8);if(raw.length>2097152)throw new IOException("فایل بزرگ‌تر از حد مجاز است");
  File f=file(path);f.getParentFile().mkdirs();if(f.isFile()){File b=file(".history/"+UUID.randomUUID()+".bak");b.getParentFile().mkdirs();Files.copy(f.toPath(),b.toPath());}
  File temp=new File(f.getPath()+".partial");Files.write(temp.toPath(),raw);Files.move(temp.toPath(),f.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
 }
 public String read(String path) throws Exception {File f=file(path);if(f.length()>2097152)throw new IOException("فایل بزرگ است");return new String(Files.readAllBytes(f.toPath()),StandardCharsets.UTF_8);}
 public void appendChat(String role,String text) throws Exception {JSONObject o=new JSONObject().put("role",role).put("content",text).put("time",System.currentTimeMillis());try(FileOutputStream f=new FileOutputStream(file("chat.jsonl"),true)){f.write((o+"\n").getBytes(StandardCharsets.UTF_8));}}
 public String recent() throws Exception {
  File f=file("chat.jsonl");if(!f.exists())return "";if(f.length()>2097152)return "تاریخچهٔ حجیم روی دیسک محفوظ است؛ برای بازیابی از جست‌وجوی حافظه استفاده کن.";
  String[] rows=read("chat.jsonl").split("\n");StringBuilder s=new StringBuilder();for(int i=Math.max(0,rows.length-6);i<rows.length;i++){JSONObject x=new JSONObject(rows[i]);String text=x.optString("content");s.append(x.optString("role")).append(": ").append(text.substring(0,Math.min(500,text.length()))).append('\n');}return s.toString();
 }
}
