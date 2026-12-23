package dev.aaip2lite;
import org.json.*;
import java.io.IOException;
/** EdgeSearch actual schema: results[].snippets[], with partial engine failures. */
public final class SearchClient {
 public static String edge(String address,String query) throws Exception {
  String endpoint=ChatPolicy.endpoint(address);
  String raw=Net.request("GET",endpoint+(endpoint.contains("?")?"&":"?")+"q="+Net.encode(ChatPolicy.clip(query,300)),"",null);
  String result=parse(new JSONObject(raw));
  if(result.isEmpty())throw new IOException("EdgeSearch پاسخ JSON داد اما نتیجهٔ قابل استفاده نداشت");return result;
 }
 public static String parse(JSONObject response) throws Exception {
  JSONArray rows=response.optJSONArray("results");if(rows==null)throw new IOException("پاسخ جست‌وجو results ندارد؛ نشانی JSON API را بررسی کن");
  StringBuilder s=new StringBuilder();int count=0;
  for(int i=0;i<rows.length()&&count<3;i++){
   JSONObject row=rows.optJSONObject(i);if(row==null)continue;String url=row.optString("url");
   if(!url.startsWith("https://")&&!url.startsWith("http://"))continue;
   String text=row.optString("content",row.optString("snippet",""));JSONArray snippets=row.optJSONArray("snippets");
   if(text.isEmpty()&&snippets!=null){StringBuilder b=new StringBuilder();for(int j=0;j<Math.min(3,snippets.length());j++)b.append(snippets.optString(j)).append(' ');text=b.toString().trim();}
   s.append('[').append(++count).append("] ").append(ChatPolicy.clip(row.optString("title"),150)).append('\n').append(url).append('\n').append(ChatPolicy.clip(text,350)).append('\n');
  }
  return s.toString();
 }
}
