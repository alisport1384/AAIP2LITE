package dev.aaip2lite;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.UUID;
public final class Memory extends SQLiteOpenHelper {
 public Memory(Context c){super(c,"knowledge.db",null,1);}
 public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE cards(id TEXT PRIMARY KEY, workspace TEXT, title TEXT, body TEXT, source TEXT, category TEXT, state TEXT, synced INTEGER DEFAULT 0)");}
 public void onUpgrade(SQLiteDatabase d,int a,int b){}
 public JSONObject add(String w,String title,String body,String source,String category,String state) throws Exception {
  if(body.length()>12000||title.length()>200)throw new IllegalArgumentException("کارت بزرگ است");
  JSONObject c=new JSONObject().put("id",UUID.randomUUID().toString()).put("workspace",w).put("title",title).put("body",body).put("source",source).put("category",category).put("state",state);
  insert(c,false);return c;
 }
 public void insert(JSONObject c,boolean synced){getWritableDatabase().execSQL("INSERT OR IGNORE INTO cards VALUES(?,?,?,?,?,?,?,?)",new Object[]{c.optString("id"),c.optString("workspace"),c.optString("title"),c.optString("body"),c.optString("source"),c.optString("category","general"),c.optString("state","proposed"),synced?1:0});}
 private JSONObject row(Cursor c) throws Exception {return new JSONObject().put("id",c.getString(0)).put("workspace",c.getString(1)).put("title",c.getString(2)).put("body",c.getString(3)).put("source",c.getString(4)).put("category",c.getString(5)).put("state",c.getString(6));}
 public JSONArray search(String workspace,String query) throws Exception {
  String word=query.trim().split("\\s+")[0].replace("%", "").replace("_", "");JSONArray a=new JSONArray();
  try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM cards WHERE workspace=? AND (body LIKE ? OR title LIKE ?) LIMIT 5",new String[]{workspace,"%"+word+"%","%"+word+"%"})){while(c.moveToNext())a.put(row(c));}return a;
 }
 public JSONArray pending(String w) throws Exception {JSONArray a=new JSONArray();try(Cursor c=getReadableDatabase().rawQuery("SELECT * FROM cards WHERE workspace=? AND synced=0 LIMIT 20",new String[]{w})){while(c.moveToNext())a.put(row(c));}return a;}
 public void synced(String id){getWritableDatabase().execSQL("UPDATE cards SET synced=1 WHERE id=?",new Object[]{id});}
}
