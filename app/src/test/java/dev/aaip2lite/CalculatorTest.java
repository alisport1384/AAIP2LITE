package dev.aaip2lite;
import org.junit.Test;import static org.junit.Assert.*;
public class CalculatorTest {
 @Test public void precedenceAndAssociativity(){String[][] cases={{"2+2","4"},{"2+3*4","14"},{"(2+3)*4","20"},{"8/4/2","1"},{"8/(4/2)","4"},{"10-3-2","5"},{"2*-3","-6"},{"-(-2)","2"},{".5+.25","0.75"},{"1.","1"}};for(String[] c:cases)assertEquals(c[0],c[1],Calculator.calculate(c[0]));}
 @Test public void noBinaryFloatingPointOrIntermediateRounding(){String[][] cases={{"0.1+0.2","0.3"},{"(1/3)*3","1"},{"1/3+1/3+1/3","1"},{"(10/7)*7-10","0"},{"1/49*49","1"},{"1/8","0.125"},{"-0.000","0"},{"1000000000000000000000000000001+1","1000000000000000000000000000002"}};for(String[] c:cases)assertEquals(c[0],c[1],Calculator.calculate(c[0]));}
 @Test public void recurringHasExactFractionAndMarkedApproximation(){Calculator.Result r=Calculator.evaluate("1/3");assertEquals("1",r.numerator);assertEquals("3",r.denominator);assertFalse(r.decimalExact);assertTrue(r.display().contains("≈"));assertTrue(r.display().contains("۳۴"));}
 @Test public void denominatorPositiveAndFractionReduced(){Calculator.Result r=Calculator.evaluate("2/-6");assertEquals("-1",r.numerator);assertEquals("3",r.denominator);}
 @Test public void terminatingFractionIsExact(){Calculator.Result r=Calculator.evaluate("1/40");assertTrue(r.decimalExact);assertEquals("0.025",r.decimal);}
 @Test public void invalidNeverSilentlyRepaired(){String[] values={""," ","1..2","1..","2**3","2^3","2%3","sqrt(4)","1e3","1,234","2(3)","(2+3","2+3)","1/0","0/0","1/(2-2)","NaN","Infinity","1;System.exit(0)","١+٢","2++","*3","."};for(String s:values){try{Calculator.evaluate(s);fail(s);}catch(IllegalArgumentException|ArithmeticException expected){}}}
 @Test public void resourceLimitsRejectWithoutOverflow(){for(String s:new String[]{"9".repeat(101),"0."+"0".repeat(100)+"1","(".repeat(21)+"1"+")".repeat(21),"-".repeat(21)+"1","1+".repeat(101)+"1"}){try{Calculator.evaluate(s);fail(s);}catch(IllegalArgumentException|ArithmeticException expected){}}}
}
