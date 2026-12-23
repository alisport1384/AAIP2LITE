package dev.aaip2lite;
import java.math.*;
/** Bounded four-operation rational arithmetic. No intermediate rounding, eval or functions. */
public final class Calculator {
 public static final class Result {
  public final String numerator,denominator,decimal;public final boolean decimalExact;
  Result(Fraction f){numerator=f.n.toString();denominator=f.d.toString();BigDecimal a=new BigDecimal(f.n),b=new BigDecimal(f.d);String value;boolean exact;
   try{value=a.divide(b).stripTrailingZeros().toPlainString();exact=true;}catch(ArithmeticException recurring){value=a.divide(b,MathContext.DECIMAL128).stripTrailingZeros().toPlainString();exact=false;}decimal=value;decimalExact=exact;
  }
  public String display(){return decimalExact?decimal:numerator+"/"+denominator+" (≈ "+decimal+"؛ اعشار گرد‌شده به ۳۴ رقم معنادار)";}
 }
 private static final class Fraction {
  final BigInteger n,d;
  Fraction(BigInteger a,BigInteger b){if(b.signum()==0)throw new ArithmeticException("تقسیم بر صفر تعریف نشده است");if(b.signum()<0){a=a.negate();b=b.negate();}BigInteger g=a.gcd(b);n=a.divide(g);d=b.divide(g);if(n.abs().toString().length()>1024||d.toString().length()>1024)throw new IllegalArgumentException("محاسبه از حد مجاز اندازه خارج است");}
  Fraction add(Fraction b){return new Fraction(n.multiply(b.d).add(b.n.multiply(d)),d.multiply(b.d));}
  Fraction negate(){return new Fraction(n.negate(),d);}
  Fraction multiply(Fraction b){return new Fraction(n.multiply(b.n),d.multiply(b.d));}
  Fraction divide(Fraction b){return new Fraction(n.multiply(b.d),d.multiply(b.n));}
 }
 private final String s;private int i=0,depth=0;
 private Calculator(String x){s=x;}
 public static Result evaluate(String x){if(x==null||x.isEmpty()||x.length()>200)throw new IllegalArgumentException("طول عبارت باید بین۱و۲۰۰نویسه باشد");Calculator p=new Calculator(x);Fraction n=p.sum();p.space();if(p.i!=x.length())throw new IllegalArgumentException("قالب پشتیبانی نمی‌شود؛ فقط ارقام، اعشار، پرانتز و + - * / مجاز است");return new Result(n);}
 public static String calculate(String x){return evaluate(x).display();}
 private void space(){while(i<s.length()&&Character.isWhitespace(s.charAt(i)))i++;}
 private boolean eat(char c){space();if(i<s.length()&&s.charAt(i)==c){i++;return true;}return false;}
 private Fraction sum(){Fraction n=product();for(;;){if(eat('+'))n=n.add(product());else if(eat('-'))n=n.add(product().negate());else return n;}}
 private Fraction product(){Fraction n=atom();for(;;){if(eat('*'))n=n.multiply(atom());else if(eat('/'))n=n.divide(atom());else return n;}}
 private Fraction atom(){if(++depth>20)throw new IllegalArgumentException("پرانتز یا علامت‌های تو در تو بیش از حد مجاز است");try{if(eat('-'))return atom().negate();if(eat('+'))return atom();if(eat('(')){Fraction n=sum();if(!eat(')'))throw new IllegalArgumentException("پرانتز بسته نشده است");return n;}space();int start=i;while(i<s.length()&&((s.charAt(i)>='0'&&s.charAt(i)<='9')||s.charAt(i)=='.'))i++;if(start==i)throw new IllegalArgumentException("عدد لازم است");BigDecimal n=new BigDecimal(s.substring(start,i));if(n.precision()>100||n.scale()>100)throw new IllegalArgumentException("عدد بیش از حد مجاز است");return new Fraction(n.unscaledValue(),BigInteger.TEN.pow(n.scale()));}finally{depth--;}}
}
