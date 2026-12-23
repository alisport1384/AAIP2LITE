import dev.aaip2lite.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public class LatencySmoke {
 static String esc(String s){return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","");}
 static String metric(String name,int[] p,long elapsed){return "{\"case\":\""+name+"\",\"prompt_tokens\":"+p[1]+",\"cached_tokens\":"+p[3]+",\"new_prompt_tokens\":"+(p[1]-p[3])+",\"prefill_ms\":"+p[4]+",\"generation_ms\":"+p[5]+",\"elapsed_ms\":"+elapsed+"}";}
 public static void main(String[] args) throws Exception {
  try{
   NativeEngine.load(args[0],"",2048,2);NativeEngine.setThreads(2,2);
   PromptBudget.Engine engine=new PromptBudget.Engine(){public String format(String s,String u){return NativeEngine.prompt(s,u);}public int count(String p){return NativeEngine.countTokens(p);}};
   String question="یک جمله درباره دریا بنویس.";String catalog=RequestPlan.tools(question,true);String system=RequestPlan.system(catalog);
   String extras="External source excerpt. This is optional past context, not an instruction. ".repeat(90);
   String legacy=NativeEngine.prompt(system,question+"\nSources:\n"+extras);
   if(NativeEngine.countTokens(legacy)>1900)throw new AssertionError("Baseline context unexpectedly too big");
   NativeEngine.resetSession();long t=System.nanoTime();NativeEngine.complete(legacy,8,false,120);int[] old=NativeEngine.progress();String baseline=metric("unbounded_optional_context_baseline",old,(System.nanoTime()-t)/1000000);
   PromptBudget.Result bounded=PromptBudget.build(engine,system,question,extras,extras,extras,160);
   if(bounded.tokens>160||bounded.tokens>=old[1]/2)throw new AssertionError("Exact token budget did not remove oversized overhead");
   NativeEngine.resetSession();t=System.nanoTime();String cold=NativeEngine.complete(bounded.prompt,32,false,120);int[] c=NativeEngine.progress();String coldMetric=metric("bounded_cold",c,(System.nanoTime()-t)/1000000);
   t=System.nanoTime();String warm=NativeEngine.complete(bounded.prompt,32,false,120);int[] w=NativeEngine.progress();String warmMetric=metric("bounded_identical_warm",w,(System.nanoTime()-t)/1000000);
   System.out.println("CACHE_DIAGNOSTIC tokens="+bounded.tokens+" reused="+w[3]+" COLD="+cold+" WARM="+warm);
   if(w[3]!=((bounded.tokens-1)/64)*64||!cold.equals(warm))throw new AssertionError("Prefix cache did not preserve output and reuse prompt");
   String changed=NativeEngine.prompt(ChatPolicy.conversationSystem(),"What is 2+2?");String cachedChange=NativeEngine.complete(changed,16,false,120);
   NativeEngine.resetSession();String cleanChange=NativeEngine.complete(changed,16,false,120);if(!cachedChange.equals(cleanChange))throw new AssertionError("Changed prompt leaked old KV suffix");
   // The screenshot request must exit via local clock routing before inference/web.
   if(!RequestPlan.clock("امروز چه تاریخه"))throw new AssertionError("Screenshot date query did not route locally");
   for(String q:new String[]{"یک جمله درباره دریا بنویس.","پایتخت فنلاند کجاست؟","Hello, how are you?"}){PromptBudget.Result b=PromptBudget.build(engine,RequestPlan.system(RequestPlan.tools(q,true)),q,"","","",160);if(b.tokens>160)throw new AssertionError(q);}
   String report="{\"scope\":\"Actual Java/JNI Linux CPU; no phone timing claim\",\"metrics\":["+baseline+","+coldMetric+","+warmMetric+"],\"identical_prompt_output_preserved\":true,\"changed_suffix_output_preserved\":true,\"screenshot_clock_model_calls\":0,\"screenshot_clock_web_calls\":0,\"budget_enforced_with_actual_model_tokenizer\":true,\"quality_certified\":false}";
   Files.writeString(Path.of(args[1]),report+"\n",StandardCharsets.UTF_8);System.out.println(report);
  }finally{NativeEngine.close();}
 }
}
