package dev.aaip2lite;
import java.nio.charset.StandardCharsets;
public final class NativeEngine {
 static { System.loadLibrary("aaip2lite"); }
 public static native void load(String core,String adapter,int context,int threads);
 private static native byte[] generate(byte[] prompt,int maxTokens,boolean critic,int timeoutSeconds);
 public static native int[] progress();
 public static native void stop();
 public static native void close();
 public static String complete(String prompt,int tokens,boolean critic){return complete(prompt,tokens,critic,critic?20:120);}
 public static String complete(String prompt,int tokens,boolean critic,int seconds){return new String(generate(prompt.getBytes(StandardCharsets.UTF_8),tokens,critic,seconds),StandardCharsets.UTF_8);}
 public static String prompt(String system,String user){return "<|im_start|>system\n"+system+"<|im_end|>\n<|im_start|>user\n"+user+"<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";}
}
