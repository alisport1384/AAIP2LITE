package dev.aaip2lite;
import android.util.Base64;import org.json.*;import java.io.*;import java.nio.charset.StandardCharsets;import java.nio.file.Files;
public final class ToolRouter {
 public interface Approval {boolean allow(String operation);}
 private final Workspace w;private final Memory memory;private final Vault vault;private final Approval approval;
 public ToolRouter(Workspace w,Memory m,Vault v,Approval a){this.w=w;memory=m;vault=v;approval=a;}
 public JSONObject bridge(String name,JSONObject args) throws Exception {
  String token=vault.get("bridge");if(token.isEmpty())throw new IllegalStateException("Bridge جفت نشده است");
  JSONObject response=new JSONObject(Net.request("POST","http://127.0.0.1:8765/tool",token,new JSONObject().put("workspace",w.id).put("tool",name).put("args",args).toString()));
  if(!response.optBoolean("ok"))throw new IOException(response.optString("error"));return response;
 }
 public String catalog() throws Exception {
  String local="file.list {}, file.read {path}, file.write {path,text}, memory.search {query}, memory.propose {title,body,source,category}, math.calculate {expression}, image.svg {text,path}";
  if(!vault.get("bridge").isEmpty()){try{local+="; optional bridge: "+bridge("capabilities",new JSONObject()).getJSONObject("result").getJSONArray("tools");}catch(Exception e){local+="; bridge unavailable";}}
  return local;
 }
 private void confirm(String operation) {if(!approval.allow(operation))throw new SecurityException("کاربر اجرای ابزار را نپذیرفت");}
 public Object call(String name,JSONObject a) throws Exception {
  if(name.equals("memory.search"))return memory.search(w.id,a.getString("query"));
  if(name.equals("memory.propose")){confirm("ثبت کارت پیشنهادی در حافظهٔ همین workspace؟\n"+a.optString("title"));return memory.add(w.id,a.getString("title"),a.getString("body"),a.optString("source"),a.optString("category","general"),"proposed");}
  if(name.equals("math.calculate")){Calculator.Result r=Calculator.evaluate(CalculationPlan.normalize(a.getString("expression")));return new JSONObject().put("expression",a.getString("expression")).put("result",r.display()).put("numerator",r.numerator).put("denominator",r.denominator).put("decimal",r.decimal).put("decimal_exact",r.decimalExact).put("precision","exact rational intermediate arithmetic; recurring decimal approximation: DECIMAL128");}
  if(name.equals("file.list")){JSONArray list=new JSONArray();walk(w.dir,"",list);return list;}
  if(name.equals("file.read"))return w.read(a.getString("path"));
  if(name.equals("file.write")){confirm("ویرایش فایل با نسخهٔ پشتیبان؟\n"+a.getString("path")+"\n"+a.getString("text").substring(0,Math.min(1000,a.getString("text").length())));w.write(a.getString("path"),a.getString("text"));return "written with backup";}
  if(name.equals("image.svg")){confirm("ساخت تصویر برداری رایگان در workspace؟");String path=a.optString("path","outputs/image.svg");if(!path.endsWith(".svg"))throw new IOException("پسوند باید svg باشد");String text=a.optString("text").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");w.write(path,"<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"768\" height=\"512\"><rect width=\"768\" height=\"512\" fill=\"#10202d\"/><circle cx=\"384\" cy=\"160\" r=\"90\" fill=\"#78edc6\"/><text x=\"384\" y=\"330\" fill=\"white\" text-anchor=\"middle\" font-size=\"24\">"+text+"</text></svg>");return "Free local SVG saved: "+path+"; not diffusion";}
  if(!(name.equals("bash.run")||name.startsWith("git.")||name.startsWith("image.")||name.equals("math.symbolic")))throw new IOException("ابزار ناشناخته یا غیرفعال: "+name);
  confirm("اجرای ابزار بیرونی در محیط مورد اعتماد Termux؟\n"+name+"\n"+a+"\nاین محیط sandbox امنیتی نیست. فایل‌های ورودی لازم را جدا همگام کن.");
  a.remove("approved");a.put("approved",true);Object result=bridge(name,a).get("result");
  // Explicitly copy bounded bridge outputs back. Refuse path escapes; never send secrets.
  JSONObject snapshot=bridge("file.snapshot",new JSONObject()).getJSONObject("result");JSONArray fs=snapshot.getJSONArray("files");
  for(int i=0;i<fs.length();i++){JSONObject f=fs.getJSONObject(i);byte[] data=Base64.decode(f.getString("base64"),Base64.DEFAULT);File dest=w.file("bridge/"+f.getString("path"));dest.getParentFile().mkdirs();Files.write(dest.toPath(),data);}
  return new JSONObject().put("result",result).put("outputs_copied_under","bridge/").put("snapshot_partial",snapshot.optBoolean("partial"));
 }
 private void walk(File d,String prefix,JSONArray out) throws Exception {File[] fs=d.listFiles();if(fs==null)return;for(File f:fs){if(out.length()>=200)return;String name=prefix+f.getName();w.file(name);if(f.isDirectory()){if(!f.getName().equals(".history"))walk(f,name+"/",out);}else out.put(new JSONObject().put("path",name).put("bytes",f.length()));}}
 public void sendFile(String relative) throws Exception {confirm("ارسال این فایل به محیط ابزار Termux؟\n"+relative);String text=w.read(relative);bridge("file.write",new JSONObject().put("path",relative).put("text",text));}
}
