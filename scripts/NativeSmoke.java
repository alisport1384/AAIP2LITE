import dev.aaip2lite.NativeEngine;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
public class NativeSmoke {
 static String escape(String s){return s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","");}
 public static void main(String[] args) throws Exception {
  StringBuilder results=new StringBuilder();
  try{
   NativeEngine.load(args[0],"",2048,2);
   String[] questions={"سلام اسمت چیه؟","Calculate 2 + 2. Reply with the digit only."};
   for(int i=0;i<questions.length;i++){
    long start=System.nanoTime();String prompt=NativeEngine.prompt("You are AAIP2LITE, a helpful assistant. Give a short direct answer in the user's language.",questions[i]);
    String answer=NativeEngine.complete(prompt,i==0?48:16,false,120);int[] p=NativeEngine.progress();
    if(answer.trim().isEmpty()||p[2]==0)throw new AssertionError("No generated output for "+questions[i]);
    if(i==1&&!answer.contains("4"))throw new AssertionError("Arithmetic smoke output not 4: "+answer);
    if(i>0)results.append(',');results.append("{\"question\":\"").append(escape(questions[i])).append("\",\"output\":\"").append(escape(answer)).append("\",\"prompt_tokens\":").append(p[1]).append(",\"generated_tokens\":").append(p[2]).append(",\"elapsed_ms\":").append((System.nanoTime()-start)/1000000).append(",\"note\":\"").append(escape(NativeEngine.resultNote())).append("\"}");
   }
   // Force a bounded timeout. It must identify CORE and preserve any produced bytes.
   boolean deadline=false;
   try{NativeEngine.complete(NativeEngine.prompt("Continue writing for a very long time.","word ".repeat(1000)),512,false,1);deadline=NativeEngine.resultNote().contains("deadline");}
   catch(IllegalStateException e){deadline=e.getMessage().contains("core")&&e.getMessage().contains("deadline")&&!e.getMessage().contains("critic");}
   if(!deadline)throw new AssertionError("Forced timeout not diagnosed as core deadline");
   String report="{\"scope\":\"Linux CPU, exact app JNI and Java NativeEngine, public reference model; not user's phone or critic\",\"model_details\":\""+escape(NativeEngine.modelDetails())+"\",\"tests\":["+results+"],\"forced_core_deadline_passed\":true}";
   Files.createDirectories(Path.of(args[1]).getParent());Files.writeString(Path.of(args[1]),report+"\n",StandardCharsets.UTF_8);System.out.println(report);
  }finally{NativeEngine.close();}
 }
}
