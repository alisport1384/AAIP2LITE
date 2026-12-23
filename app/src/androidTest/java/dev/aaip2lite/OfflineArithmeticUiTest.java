package dev.aaip2lite;
import android.content.Context;import android.view.*;import android.widget.*;
import androidx.test.core.app.ActivityScenario;import androidx.test.platform.app.InstrumentationRegistry;import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;import org.junit.runner.RunWith;import static org.junit.Assert.*;
/** Real Android Activity/button/display path, with no GGUF and web mode set to always. */
@RunWith(AndroidJUnit4.class)
public class OfflineArithmeticUiTest {
 @Before public void workspaceWithoutModels(){Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();assertFalse(new java.io.File(c.getFilesDir(),"models/core.gguf").exists());c.getSharedPreferences("settings",0).edit().putString("workspace","arithmetic_ui").putString("web_mode","always").putBoolean("critic_enabled",true).commit();}
 private EditText input(View v){if(v instanceof EditText)return (EditText)v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){EditText e=input(((ViewGroup)v).getChildAt(i));if(e!=null)return e;}return null;}
 private Button send(View v){if(v instanceof Button&&((Button)v).getText().toString().equals("ارسال"))return (Button)v;if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){Button b=send(((ViewGroup)v).getChildAt(i));if(b!=null)return b;}return null;}
 private String latest(View v,String prefix){String found="";if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(prefix))found=((TextView)v).getText().toString();if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){String child=latest(((ViewGroup)v).getChildAt(i),prefix);if(!child.isEmpty())found=child;}return found;}
 @Test public void actualButtonShowsVerifiedArithmeticOfflineWithoutLoadedModel(){try(ActivityScenario<MainActivity> a=ActivityScenario.launch(MainActivity.class)){
  String[][] vectors={{"Calculate 2 + 2. Reply with the digit only.","نتیجه: 4\n"},{"۲+۳×۴","نتیجه: 14\n"},{"(۱÷۳)×۳","نتیجه: 1\n"},{"۰٫۱+۰٫۲","نتیجه: 0.3\n"},{"20 percent of 250","نتیجه: 50\n"},{"1/3","1/3 (≈"},{"1/0","تقسیم بر صفر"},{"200+10%","پاسخ عددی حدس نمی‌زنم"},{"2^10","خارج از دامنه"},{"1e3","پاسخ عددی حدس نمی‌زنم"},{"1,234","پاسخ عددی حدس نمی‌زنم"},{"sqrt(4)","پاسخ عددی حدس نمی‌زنم"},{"۲۰٪","پاسخ عددی حدس نمی‌زنم"},{"علی ۵ سیب داشت و ۲ سیب داد چند سیب دارد؟","پاسخ عددی حدس نمی‌زنم"}};
  for(String[] v:vectors)a.onActivity(activity->{View root=activity.getWindow().getDecorView();assertNotNull(input(root));input(root).setText(v[0]);assertTrue(send(root).performClick());String shown=latest(root,"حساب بررسی‌شده:");assertTrue(v[0]+" => "+shown,shown.contains(v[1]));assertEquals("",input(root).getText().toString());});
 }}
 @Test public void screenshotDateAlsoWorksWithNoModelAndAlwaysWeb(){try(ActivityScenario<MainActivity> a=ActivityScenario.launch(MainActivity.class)){a.onActivity(activity->{View root=activity.getWindow().getDecorView();input(root).setText("امروز چه تاریخه");send(root).performClick();String shown=latest(root,"ابزار ساعت دستگاه:");assertTrue(shown,shown.contains(java.time.LocalDate.now().toString()));assertTrue(shown.contains("منبع: ساعت دستگاه"));});}}
}
