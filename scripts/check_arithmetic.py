"""Reproducible differential test: production Java vs independent Python Fraction oracle.
No model, network, or third-party evaluator computes expected arithmetic results.
"""
import random,subprocess,json,os,tempfile,sys
from pathlib import Path
from fractions import Fraction
from decimal import Decimal,localcontext,ROUND_HALF_EVEN
ROOT=Path(__file__).resolve().parents[1]
def main():
 rng=random.Random(140413);vectors=[]
 def expr(depth):
  if depth==0 or rng.random()<.25:
   n=rng.randint(-99999,99999);scale=rng.randint(0,4)
   return ('('+str(n)+'/'+str(10**scale)+')',Fraction(n,10**scale)) if scale else (str(n),Fraction(n))
  left,a=expr(depth-1);right,b=expr(depth-1);op=rng.choice('+-*/')
  if op=='/' and b==0:b=Fraction(1);right='1'
  return '('+left+op+right+')', {'+':lambda:a+b,'-':lambda:a-b,'*':lambda:a*b,'/':lambda:a/b}[op]()
 for _ in range(6000):
  s,f=expr(rng.randint(1,4))
  if len(s)<=190:vectors.append((s,f))
 fixed=[('2+2',Fraction(4)),('0.1+0.2',Fraction(3,10)),('(1/3)*3',Fraction(1)),('1/3+1/3+1/3',Fraction(1)),('8/4/2',Fraction(1)),('1/3',Fraction(1,3)),('-2/-6',Fraction(1,3)),('999999999999999999999999999999+1',Fraction(10**30))]
 vectors=fixed+vectors
 cases=[]
 for s,f in vectors:
  cases.append((s,f))
  # Exercise the same planner used by MainActivity, not only Calculator.evaluate.
  if len(s)<150:cases.append(('Calculate '+s+'. Reply with the digit only.',f))
 for s,f in fixed:
  fa=s.translate(str.maketrans('0123456789.*/','۰۱۲۳۴۵۶۷۸۹٫×÷'));ar=s.translate(str.maketrans('0123456789','٠١٢٣٤٥٦٧٨٩'))
  cases.extend([(fa,f),(ar,f)])
 invalid=['1/0','0/0','1/(2-2)','1..2','1..','2**3','2^3','2(3)','(1+2','2+3)','1e3','1,234','sqrt(4)','200+10%','علی ۵ سیب داشت و ۲ سیب داد چند سیب دارد؟','2026-12-04','2 to the power 5','calculate sin(1)','sin(1)','۲۰٪','20%','2026-12-04?','1,234.5','1e-3','9'*101,'('*21+'1'+')'*21,'0.'+'0'*100+'1','1+'*101+'1']
 for s in invalid:cases.append((s,None))
 with tempfile.TemporaryDirectory(prefix='aaip2lite-arithmetic-') as temp:
  source=ROOT/'app/src/main/java/dev/aaip2lite'
  subprocess.run(['javac','-encoding','UTF-8','-d',temp,str(source/'Calculator.java'),str(source/'CalculationPlan.java'),str(ROOT/'scripts/ArithmeticProbe.java')],check=True)
  result=subprocess.run(['java','-Dfile.encoding=UTF-8','-cp',temp,'ArithmeticProbe'],input='\n'.join(s for s,_ in cases)+'\n',text=True,encoding='utf-8',capture_output=True,timeout=60,check=True)
 lines=result.stdout.splitlines();assert len(lines)==len(cases),(len(lines),len(cases))
 failures=[];exact_count=0;rounded_count=0
 for (s,want),line in zip(cases,lines):
  try:
   if want is None:
    assert line in ('ERROR','REFUSED'),line
    continue
   parts=line.split('\t');assert len(parts)==4,line
   n,d,decimal,exact=parts;got=Fraction(int(n),int(d));assert got==want,(got,want)
   assert int(d)>0
   if exact=='true':assert Fraction(decimal)==want;exact_count+=1
   else:
    den=want.denominator
    for factor in (2,5):
     while den%factor==0:den//=factor
    assert den!=1,'Terminating decimal incorrectly marked approximate'
    with localcontext() as ctx:
     ctx.prec=34;ctx.rounding=ROUND_HALF_EVEN
     expected=Decimal(want.numerator)/Decimal(want.denominator)
     assert Decimal(decimal)==expected,(decimal,expected)
    rounded_count+=1
  except (AssertionError,ValueError) as e:failures.append({'request':s,'actual':line,'failure':str(e)})
 sys.path.insert(0,str(ROOT/'bridge'))
 from agent import calculate
 bridge_failures=[]
 for expression,want in vectors:
  try:assert calculate(expression)==want
  except Exception as e:bridge_failures.append({'expression':expression,'failure':str(e)})
 failures.extend(bridge_failures)
 report={'scope':'Production Java Calculator and user request planner vs Python Fraction/Decimal independent oracle; not arbitrary LLM mathematics','seed':140413,'cases':len(cases),'independent_bridge_fraction_cases':len(vectors),'arithmetic_cases':len(cases)-len(invalid),'invalid_or_unsupported_cases':len(invalid),'exact_decimal_cases':exact_count,'explicit_approximate_decimal_cases':rounded_count,'failures':failures,'all_passed':not failures,'guarantees_all_math':False}
 (ROOT/'reports/arithmetic-differential.json').write_text(json.dumps(report,ensure_ascii=False,indent=2)+'\n');print(json.dumps(report,ensure_ascii=False,indent=2));assert not failures,'Arithmetic differential failures'
if __name__=='__main__':main()
