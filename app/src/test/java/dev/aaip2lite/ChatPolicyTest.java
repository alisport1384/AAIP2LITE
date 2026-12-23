package dev.aaip2lite;
import org.junit.Test;
import static org.junit.Assert.*;
public class ChatPolicyTest {
 @Test public void smallTalkHasShortPrompt(){for(String q:new String[]{"سلام اسمت چیه؟","اسمت چیه؟","نام شما چیست؟","سلام"})assertTrue(q,ChatPolicy.conversational(q));assertFalse(ChatPolicy.conversational("یک فایل بساز"));assertTrue(ChatPolicy.conversationSystem().length()<200);}
 @Test public void defaultsAndRootMigration(){assertEquals(ChatPolicy.DEFAULT_EDGE,ChatPolicy.endpoint(""));assertEquals(ChatPolicy.DEFAULT_EDGE,ChatPolicy.endpoint("https://edgesearch-test-23568913.qwen-rag.workers.dev/"));}
 @Test public void customEndpointAndQuery(){assertEquals("https://example.com/search?lang=fa",ChatPolicy.endpoint("https://example.com/search?q=old&lang=fa"));}
 @Test public void rejectInsecureOrCredentialed(){for(String s:new String[]{"http://example.com","https://user:password@example.com/","not a URL"}){try{ChatPolicy.endpoint(s);fail(s);}catch(IllegalArgumentException expected){}}}
 @Test public void greetingsNeverSearch(){for(String q:new String[]{"سلام","سلام!","درود","hello","سلام خوبی؟"})for(String mode:new String[]{"auto","always","off"}){assertFalse(ChatPolicy.initialSearch(q,mode));assertFalse(ChatPolicy.allowWeb(q,mode));}}
 @Test public void conversationIsNotForcedSearch(){for(String q:new String[]{"یک شعر بنویس","ترجمه کن","آخرین خبر چیست؟"})assertFalse(ChatPolicy.initialSearch(q,"auto"));assertFalse(ChatPolicy.allowWeb("آخرین خبر چیست؟","off"));assertTrue(ChatPolicy.initialSearch("آخرین خبر چیست؟","always"));assertTrue(ChatPolicy.allowWeb("آخرین خبر چیست؟","auto"));}
 @Test public void greetingPrefixIsNotMisclassified(){assertFalse(ChatPolicy.greeting("سلام اخبار امروز چیست؟"));assertTrue(ChatPolicy.allowWeb("سلام اخبار امروز چیست؟","auto"));}
}
