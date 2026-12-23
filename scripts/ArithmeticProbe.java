import dev.aaip2lite.*;
import java.io.*;import java.nio.charset.StandardCharsets;
/** One request per line. Used only for independent Python Fraction differential checks. */
public class ArithmeticProbe {
 public static void main(String[] args)throws Exception{BufferedReader in=new BufferedReader(new InputStreamReader(System.in,StandardCharsets.UTF_8));String line;while((line=in.readLine())!=null){try{CalculationPlan.Plan p=CalculationPlan.plan(line);if(!p.arithmetic){System.out.println("NOT_MATH");continue;}if(p.expression==null){System.out.println("REFUSED");continue;}Calculator.Result r=Calculator.evaluate(p.expression);System.out.println(r.numerator+"\t"+r.denominator+"\t"+r.decimal+"\t"+r.decimalExact);}catch(IllegalArgumentException|ArithmeticException e){System.out.println("ERROR");}}}
}
