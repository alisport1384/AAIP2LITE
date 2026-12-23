package dev.aaip2lite;
import org.junit.Test;import static org.junit.Assert.*;
public class CalculationPlanTest {
 @Test public void actualUserFacingVariantsBypassModel(){String[] q={"2+2","۲+۲","٢+٢","۲ + ۲ چنده؟","حاصل ۲+۲","لطفاً ۲+۲ را حساب کن","Calculate 2 + 2. Reply with the digit only.","What is 2+2?","حساب کن: ۲×۲","2 plus 2","۲ به علاوه ۲"};for(String s:q){CalculationPlan.Plan p=CalculationPlan.plan(s);assertTrue(s,p.arithmetic);assertNotNull(s,p.expression);assertEquals(s,"4",Calculator.calculate(p.expression));}}
 @Test public void decimalAndPercentOf(){String[][] qs={{"۰٫۱+۰٫۲","0.3"},{"۱۲٫۵ ÷ ۲","6.25"},{"۲۰ درصد ۲۵۰ چنده؟","50"},{"20 percent of 250","50"}};for(String[] s:qs){CalculationPlan.Plan p=CalculationPlan.plan(s[0]);assertNotNull(s[0],p.expression);assertEquals(s[1],Calculator.calculate(p.expression));}}
 @Test public void noScrapingWordProblemsOrUnprovenAdvancedMath(){for(String q:new String[]{"علی ۵ سیب داشت و ۲ سیب داد چند سیب دارد؟","200+10%","2^10","جذر ۹","انتگرال x","دو به علاوه دو","calculate sin(1)","(2+2)=5","2026-12-04","2 to the power 5"}){CalculationPlan.Plan p=CalculationPlan.plan(q);assertTrue(q,p.arithmetic);assertNull(q,p.expression);assertTrue(CalculationPlan.answer(p).contains("حدس"));}}
 @Test public void malformedExpressionsFailNotBecomeValid(){for(String q:new String[]{"1..","1..2","2**3","1/0"}){CalculationPlan.Plan p=CalculationPlan.plan(q);assertTrue(q,p.arithmetic);assertTrue(q,CalculationPlan.answer(p).contains("انجام نشد"));}}
 @Test public void ordinaryConversationNotHijacked(){for(String q:new String[]{"سلام","یک شعر بنویس","پایتخت فنلاند کجاست؟","امروز چه خبر است؟","برای اندروید ۱۵ توضیح بده","قیمت امروز دلار چنده؟"})assertFalse(q,CalculationPlan.plan(q).arithmetic);}
 @Test public void errorsAndRecurringResultsHonestlyLabelled(){assertTrue(CalculationPlan.answer(CalculationPlan.plan("1/3")).contains("≈"));assertTrue(CalculationPlan.answer(CalculationPlan.plan("1/0")).contains("صفر"));}
}
