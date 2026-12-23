package dev.aaip2lite;
import org.junit.Test;import static org.junit.Assert.*;
public class PromptBudgetTest {
 private final PromptBudget.Engine engine=new PromptBudget.Engine(){public String format(String s,String u){return s+"|"+u;}public int count(String p){return p.codePointCount(0,p.length());}};
 @Test public void optionalDataCannotGrowUnbounded(){PromptBudget.Result p=PromptBudget.build(engine,"system","actual question","source ".repeat(500),"history ".repeat(500),"memory ".repeat(500),160);assertTrue(p.tokens<=160);assertTrue(p.prompt.contains("actual question"));assertTrue(p.contextReduced);}
 @Test public void plainMessagesDoNotFillBudget(){PromptBudget.Result p=PromptBudget.build(engine,"system","سلام","","","",160);assertTrue(p.tokens<40);assertFalse(p.contextReduced);}
 @Test public void neverSilentlyCutUserQuestion(){try{PromptBudget.build(engine,"system","q".repeat(200),"","","",160);fail();}catch(IllegalArgumentException expected){}}
 @Test public void supplementaryUnicodePreserved(){PromptBudget.Result p=PromptBudget.build(engine,"s","q","😀".repeat(300),"","",64);assertTrue(p.tokens<=64);assertFalse(p.prompt.endsWith("\ud83d"));}
 @Test public void relevantSchemaIsSmall(){String names=RequestPlan.tools("یک فایل ایجاد کن",false);assertTrue(names.contains("file.write"));assertFalse(names.contains("bash.run"));assertFalse(names.contains("git.clone"));assertFalse(names.contains("web.search"));}
}
