package dev.aaip2lite;
import java.math.*;
/** Bounded arithmetic grammar; no eval, code execution, symbols or functions. */
public final class Calculator {
 private final String s;private int i=0,depth=0;
 private Calculator(String x){s=x;}
 public static String calculate(String x){if(x.length()>200)throw new IllegalArgumentException("Expression too long");Calculator p=new Calculator(x);BigDecimal n=p.sum();p.space();if(p.i!=x.length())throw new IllegalArgumentException("Unsupported syntax");return n.stripTrailingZeros().toPlainString();}
 private void space(){while(i<s.length()&&Character.isWhitespace(s.charAt(i)))i++;}
 private boolean eat(char c){space();if(i<s.length()&&s.charAt(i)==c){i++;return true;}return false;}
 private BigDecimal bound(BigDecimal n){if(n.precision()>100||Math.abs(n.scale())>100)throw new IllegalArgumentException("Number too large");return n;}
 private BigDecimal sum(){BigDecimal n=product();for(;;){if(eat('+'))n=bound(n.add(product()));else if(eat('-'))n=bound(n.subtract(product()));else return n;}}
 private BigDecimal product(){BigDecimal n=atom();for(;;){if(eat('*'))n=bound(n.multiply(atom()));else if(eat('/'))n=bound(n.divide(atom(),MathContext.DECIMAL128));else return n;}}
 private BigDecimal atom(){if(++depth>20)throw new IllegalArgumentException("Too deep");try{if(eat('-'))return atom().negate();if(eat('+'))return atom();if(eat('(')){BigDecimal n=sum();if(!eat(')'))throw new IllegalArgumentException("Missing bracket");return n;}space();int start=i;while(i<s.length()&&((s.charAt(i)>='0'&&s.charAt(i)<='9')||s.charAt(i)=='.'))i++;if(start==i)throw new IllegalArgumentException("Expected number");return bound(new BigDecimal(s.substring(start,i)));}finally{depth--;}}
}
