package dev.aaip2lite;
import java.nio.charset.StandardCharsets;
public final class NativeEngine {
 static { System.loadLibrary("aaip2lite"); }
 public static native void load(String core,String adapter,int context,int threads);
 private static native byte[] generate(byte[] prompt,int maxTokens,boolean critic,int timeoutSeconds);
 private static native byte[] format(byte[] system,byte[] user);
 private static native byte[] partial();
 private static native byte[] statusNote();
 private static native byte[] details();
 private static native int count(byte[] prompt);
 public static int countTokens(String prompt){return count(prompt.getBytes(StandardCharsets.UTF_8));}
 public static native void setThreads(int generation,int batch);
 public static native int[] progress();
 public static native void resetSession();
 public static native void stop();
 public static native void close();
 private static String decode(byte[] bytes){return new String(bytes,StandardCharsets.UTF_8);}
 public static String partialText(){return decode(partial());}
 public static String resultNote(){return decode(statusNote());}
 public static String modelDetails(){return decode(details());}
 public static String complete(String prompt,int tokens,boolean critic){return complete(prompt,tokens,critic,critic?20:120);}
 public static String complete(String prompt,int tokens,boolean critic,int seconds){return decode(generate(prompt.getBytes(StandardCharsets.UTF_8),tokens,critic,seconds));}
 public static String prompt(String system,String user){return decode(format(system.getBytes(StandardCharsets.UTF_8),user.getBytes(StandardCharsets.UTF_8)));}
}
