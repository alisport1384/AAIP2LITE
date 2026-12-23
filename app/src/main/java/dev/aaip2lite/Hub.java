package dev.aaip2lite;
import android.util.Base64;import org.json.*;
public final class Hub {
 public static final String MEMORY_REPO="AliErfun/AAIP2LITE";
 public static String repo(String id){if(!id.matches("[A-Za-z0-9_-]+/[A-Za-z0-9_.-]+"))throw new IllegalArgumentException("HF repo must be owner/name");return id;}
 public static String path(String path) throws Exception {StringBuilder b=new StringBuilder();for(String s:path.split("/")){if(s.equals("..")||s.isEmpty())throw new IllegalArgumentException("Invalid HF path");if(b.length()>0)b.append('/');b.append(Net.encode(s));}return b.toString();}
 public static String read(String id,String file,String token) throws Exception {return Net.request("GET","https://huggingface.co/datasets/"+repo(id)+"/resolve/main/"+path(file),token,null);}
 public static void upload(JSONObject card,String token) throws Exception {
  if(token.isEmpty())throw new IllegalArgumentException("توکن نوشتن حافظه وارد نشده است");
  JSONObject metadata=new JSONObject(Net.request("GET","https://huggingface.co/api/datasets/"+MEMORY_REPO,token,null));
  if(!metadata.optBoolean("private"))throw new IllegalStateException("مقصد حافظه باید خصوصی بماند");
  String target="cards/"+card.getString("workspace")+"/"+card.getString("id")+".json";
  JSONObject header=new JSONObject().put("key","header").put("value",new JSONObject().put("summary","AAIP2LITE knowledge card"));
  JSONObject file=new JSONObject().put("key","file").put("value",new JSONObject().put("path",target).put("encoding","base64").put("content",Base64.encodeToString(card.toString().getBytes("UTF-8"),Base64.NO_WRAP)));
  Net.request("POST","https://huggingface.co/api/datasets/"+MEMORY_REPO+"/commit/main",token,header+"\n"+file+"\n");
 }
 public static JSONArray pull(String workspace,String token) throws Exception {
  JSONArray result=new JSONArray();String folder="cards/"+workspace;
  JSONArray rows=new JSONArray(Net.request("GET","https://huggingface.co/api/datasets/"+MEMORY_REPO+"/tree/main/"+path(folder)+"?limit=100",token,null));
  for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);String p=row.optString("path");if(row.optString("type").equals("file")&&p.endsWith(".json")&&row.optLong("size")<30000){JSONObject card=new JSONObject(read(MEMORY_REPO,p,token));if(card.optString("workspace").equals(workspace))result.put(card);}}
  return result;
 }
}
