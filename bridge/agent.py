#!/usr/bin/env python3
"""Optional, authenticated loopback tool bridge. Trusted-user shell, NOT a sandbox.
Only standard library is required. SymPy/Pillow/Tesseract/sd-cli are optional.
"""
import argparse, ast, base64, hashlib, hmac, html, importlib.util, json, math, os
from pathlib import Path
import re, secrets, signal, subprocess, tempfile, threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MAX_FILE=2*1024*1024
MAX_HTTP=4*1024*1024
NAME=re.compile(r'^[A-Za-z0-9_-]{1,64}$')
class Tools:
 def __init__(self,root,config=None):
  self.root=Path(root).resolve();self.root.mkdir(parents=True,exist_ok=True);self.config=config or {};self.lock=threading.Lock()
 def workspace(self,w):
  if not NAME.fullmatch(w):raise ValueError('Invalid workspace ID')
  p=self.root/w;p.mkdir(exist_ok=True);return p
 def path(self,w,name):
  if not isinstance(name,str) or not name or '\x00' in name:raise ValueError('Invalid path')
  base=self.workspace(w);p=(base/name).resolve()
  if p==base or base not in p.parents:raise ValueError('Path outside workspace')
  return p
 def run(self,w,argv,timeout=30):
  # A working directory is not a filesystem or network sandbox.
  with tempfile.TemporaryFile() as log:
   p=subprocess.Popen(argv,cwd=self.workspace(w),stdout=log,stderr=subprocess.STDOUT,start_new_session=True,env={k:v for k,v in os.environ.items() if k not in ['HF_TOKEN','GITHUB_TOKEN','TAVILY_API_KEY','AAIP2LITE_BRIDGE_TOKEN']})
   try:p.wait(timeout=timeout)
   except subprocess.TimeoutExpired:
    os.killpg(p.pid,signal.SIGKILL);p.wait();raise TimeoutError('Tool timeout; process group killed')
   log.seek(0);raw=log.read(65537)
   return {'exit_code':p.returncode,'output':raw[:65536].decode('utf-8','replace'),'truncated':len(raw)>65536}
 def capabilities(self):
  import shutil
  tools=['file.list','file.read','file.write','file.snapshot','math.calculate','image.svg']
  for executable,names in [('bash',['bash.run']),('git',['git.clone','git.status','git.diff']),('tesseract',['image.ocr'])]:
   if shutil.which(executable):tools+=names
  if importlib.util.find_spec('PIL'):tools+=['image.info','image.resize']
  if importlib.util.find_spec('sympy'):tools+=['math.symbolic']
  if Path(self.config.get('sd_cli','/not-configured')).is_file() and Path(self.config.get('sd_model','/not-configured')).is_file():tools+=['image.diffusion']
  return {'tools':tools,'shell_is_sandboxed':False,'free_image_modes':['image.svg','image.diffusion (requires local weights and executable)'],'api_fees':False}
 def call(self,w,name,a):
  if name not in self.capabilities()['tools']:raise ValueError('Tool unavailable: '+name)
  if name=='file.list':
   rows=[]
   for p in self.workspace(w).rglob('*'):
    if p.is_file() and not p.is_symlink() and '.git' not in p.parts:
     try:self.path(w,str(p.relative_to(self.workspace(w))))
     except ValueError:continue
     rows.append({'path':str(p.relative_to(self.workspace(w))),'bytes':p.stat().st_size})
    if len(rows)>=1000:break
   return rows
  if name=='file.read':
   p=self.path(w,a['path'])
   if p.stat().st_size>MAX_FILE:raise ValueError('File too large')
   return {'path':a['path'],'text':p.read_text()}
  if name=='file.write':
   p=self.path(w,a['path']);raw=a['text'].encode()
   if len(raw)>MAX_FILE:raise ValueError('File too large')
   p.parent.mkdir(parents=True,exist_ok=True)
   if p.exists():
    old=p.read_bytes()
    if len(old)>MAX_FILE:raise ValueError('Existing file too large for backup')
    backups=self.workspace(w)/'.history';backups.mkdir(exist_ok=True);(backups/(secrets.token_hex(8)+'.bak')).write_bytes(old)
   tmp=p.with_name(p.name+'.tmp');tmp.write_bytes(raw);tmp.replace(p);return {'written':a['path'],'bytes':len(raw)}
  if name=='file.snapshot':
   rows=[];size=0
   for row in self.call(w,'file.list',{}):
    if row['path'].startswith('.history/') or row['bytes']>MAX_FILE:continue
    p=self.path(w,row['path']);data=p.read_bytes();size+=len(data)
    if size>MAX_FILE:break
    rows.append({'path':row['path'],'base64':base64.b64encode(data).decode(),'sha256':hashlib.sha256(data).hexdigest()})
   return {'files':rows,'partial':len(rows)!=len(self.call(w,'file.list',{}))}
  if name=='math.calculate':return {'value':str(calculate(a['expression'])),'precision':'exact rational; no binary floating-point or intermediate rounding'}
  if name=='math.symbolic':
   # Never sympify arbitrary input: that API can evaluate Python. Use our AST allowlist.
   import sympy as s
   expression=safe_expression(a['expression'],symbolic=True)
   op=a.get('operation','simplify')
   if op=='simplify':result=s.simplify(expression)
   elif op=='differentiate':result=s.diff(expression,s.Symbol(a.get('variable','x')))
   elif op=='integrate':result=s.integrate(expression,s.Symbol(a.get('variable','x')))
   else:raise ValueError('Unsupported symbolic operation')
   return {'result':str(result)[:20000]}
  if name=='image.svg':
   p=self.path(w,a.get('path','outputs/image.svg'));p.parent.mkdir(parents=True,exist_ok=True)
   title=html.escape(str(a.get('text','AAIP2LITE'))[:1000]);color=a.get('color','#78edc6')
   if not re.fullmatch('#[0-9A-Fa-f]{6}',color):raise ValueError('Invalid color')
   p.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="768" height="512"><rect width="768" height="512" fill="#101e2a"/><circle cx="384" cy="180" r="85" fill="{color}"/><text x="384" y="340" text-anchor="middle" fill="white" font-size="24">{title}</text></svg>')
   return {'path':str(p.relative_to(self.workspace(w))),'mode':'free local SVG, not diffusion or photorealistic generation'}
  if name in ['image.info','image.resize']:
   from PIL import Image
   Image.MAX_IMAGE_PIXELS=20000000
   with Image.open(self.path(w,a['path'])) as im:
    if name=='image.info':return {'width':im.width,'height':im.height,'format':im.format,'mode':im.mode}
    target=self.path(w,a.get('output','outputs/resized.png'));target.parent.mkdir(parents=True,exist_ok=True)
    im.thumbnail((min(2048,max(1,int(a.get('width',1024)))),min(2048,max(1,int(a.get('height',1024))))));im.save(target,format='PNG')
   return {'path':str(target.relative_to(self.workspace(w)))}
  if name=='image.ocr':
   lang=a.get('language','fas+eng')
   if not re.fullmatch('[a-z+_]{2,30}',lang):raise ValueError('Invalid language')
   return self.run(w,['tesseract',str(self.path(w,a['path'])),'stdout','-l',lang],60)
  if name=='image.diffusion':
   if not a.get('approved'):raise PermissionError('Explicit resource-use approval required')
   p=self.path(w,a.get('output','outputs/generated.png'));p.parent.mkdir(parents=True,exist_ok=True)
   result=self.run(w,[self.config['sd_cli'],'-m',self.config['sd_model'],'-p',str(a['prompt'])[:2000],'-o',str(p),'--width','256','--height','256','--steps','8','--threads','2'],180)
   result.update(path=str(p.relative_to(self.workspace(w))),mode='local diffusion; no API billing');return result
  if name=='bash.run':
   if not a.get('approved'):raise PermissionError('Explicit trusted-shell approval required')
   command=a['command']
   if not isinstance(command,str) or len(command)>6000:raise ValueError('Invalid command')
   return self.run(w,['bash','-lc',command],min(60,max(1,int(a.get('timeout',20)))))
  if name.startswith('git.'):
   if name=='git.clone':
    if not a.get('approved'):raise PermissionError('Clone approval required')
    url=a['url']
    if not re.fullmatch(r'https://[A-Za-z0-9.-]+/[A-Za-z0-9_./-]+',url) or '..' in url.split('/'):raise ValueError('Only credential-free HTTPS Git URLs accepted')
    target=self.path(w,a['path']);target.parent.mkdir(parents=True,exist_ok=True)
    return self.run(w,['git','-c','core.hooksPath=/dev/null','clone','--depth','1','--',url,str(target)],60)
   p=self.path(w,a['path'])
   return self.run(w,['git','-c','core.hooksPath=/dev/null','-C',str(p),'status' if name=='git.status' else 'diff','--no-ext-diff'] if name=='git.diff' else ['git','-C',str(p),'status','--short'],20)
  raise ValueError('Unknown tool')

def safe_expression(expression,symbolic=False):
 if not isinstance(expression,str) or len(expression)>300:raise ValueError('Expression too large')
 tree=ast.parse(expression,mode='eval');nodes=list(ast.walk(tree))
 if len(nodes)>70:raise ValueError('Expression too complex')
 if symbolic:
  import sympy as s
  funcs={'sin':s.sin,'cos':s.cos,'sqrt':s.sqrt,'log':s.log,'exp':s.exp};names={'x':s.Symbol('x'),'y':s.Symbol('y'),'pi':s.pi,'e':s.E}
 else:funcs={k:getattr(math,k) for k in ['sin','cos','sqrt','log','exp']};names={'pi':math.pi,'e':math.e}
 def visit(n):
  if isinstance(n,ast.Expression):return visit(n.body)
  if isinstance(n,ast.Constant) and type(n.value) in (int,float):
   if abs(n.value)>1e12:raise ValueError('Number exceeds limit')
   return s.Rational(str(n.value)) if symbolic else n.value
  if isinstance(n,ast.Name) and n.id in names:return names[n.id]
  if isinstance(n,ast.UnaryOp) and isinstance(n.op,(ast.USub,ast.UAdd)):return -visit(n.operand) if isinstance(n.op,ast.USub) else visit(n.operand)
  if isinstance(n,ast.BinOp) and isinstance(n.op,(ast.Add,ast.Sub,ast.Mult,ast.Div,ast.Pow,ast.Mod)):
   l,r=visit(n.left),visit(n.right)
   if isinstance(n.op,ast.Pow):
    if not isinstance(n.right,ast.Constant) or abs(float(r))>10:raise ValueError('Power exceeds limit')
    v=l**r
   elif isinstance(n.op,ast.Add):v=l+r
   elif isinstance(n.op,ast.Sub):v=l-r
   elif isinstance(n.op,ast.Mult):v=l*r
   elif isinstance(n.op,ast.Div):v=l/r
   else:v=l%r
   if not symbolic and (not math.isfinite(v) or abs(v)>1e100):raise ValueError('Result exceeds limit')
   return v
  if isinstance(n,ast.Call) and isinstance(n.func,ast.Name) and n.func.id in funcs and len(n.args)==1 and not n.keywords:return funcs[n.func.id](visit(n.args[0]))
  raise ValueError('Unsupported expression syntax')
 return visit(tree)
def calculate(expr):
 # Match the Android four-operation contract. Parse decimal text, never AST float values.
 from fractions import Fraction
 if not isinstance(expr,str) or not 0<len(expr)<=200 or not re.fullmatch(r'[0-9.()+*/\s-]+',expr):raise ValueError('Only bounded four-operation arithmetic is supported')
 tree=ast.parse(expr.strip(),mode='eval')
 def visit(n,depth=0):
  if depth>20:raise ValueError('Expression too deep')
  if isinstance(n,ast.Expression):return visit(n.body,depth)
  if isinstance(n,ast.Constant) and type(n.value) in (int,float):
   text=ast.get_source_segment(expr.strip(),n)
   if len(text.replace('.','').lstrip('0'))>100 or ('.' in text and len(text.split('.')[1])>100):raise ValueError('Number too large')
   return Fraction(text)
  if isinstance(n,ast.UnaryOp) and isinstance(n.op,(ast.USub,ast.UAdd)):
   v=visit(n.operand,depth+1);return -v if isinstance(n.op,ast.USub) else v
  if isinstance(n,ast.BinOp) and isinstance(n.op,(ast.Add,ast.Sub,ast.Mult,ast.Div)):
   a,b=visit(n.left,depth+1),visit(n.right,depth+1)
   if isinstance(n.op,ast.Add):v=a+b
   elif isinstance(n.op,ast.Sub):v=a-b
   elif isinstance(n.op,ast.Mult):v=a*b
   else:v=a/b
   if len(str(abs(v.numerator)))>1024 or len(str(v.denominator))>1024:raise ValueError('Result too large')
   return v
  raise ValueError('Unsupported arithmetic syntax')
 return visit(tree)

def make_handler(tools,token):
 class Handler(BaseHTTPRequestHandler):
  def log_message(self,*args):pass
  def do_POST(self):
   if self.path!='/tool':self.send_error(404);return
   if not hmac.compare_digest(self.headers.get('Authorization',''),'Bearer '+token):self.send_error(401);return
   try:
    n=int(self.headers.get('Content-Length','0'))
    if n<1 or n>MAX_HTTP:raise ValueError('Invalid request size')
    body=json.loads(self.rfile.read(n));name=body['tool'];args=body.get('args',{});w=body.get('workspace','default')
    with tools.lock:result=tools.capabilities() if name=='capabilities' else tools.call(w,name,args)
    raw=json.dumps({'ok':True,'result':result},ensure_ascii=False).encode();status=200
   except Exception as e:raw=json.dumps({'ok':False,'error':str(e)[:500]}).encode();status=400
   self.send_response(status);self.send_header('Content-Type','application/json');self.send_header('Content-Length',str(len(raw)));self.end_headers();self.wfile.write(raw)
 return Handler

def main():
 parser=argparse.ArgumentParser();parser.add_argument('--port',type=int,default=8765);parser.add_argument('--home',default=str(Path.home()/'.aaip2lite'));a=parser.parse_args()
 home=Path(a.home);home.mkdir(parents=True,exist_ok=True);os.chmod(home,0o700)
 path=home/'bridge-token'
 if not path.exists():path.write_text(secrets.token_urlsafe(32));path.chmod(0o600)
 token=path.read_text().strip();config=json.loads((home/'config.json').read_text()) if (home/'config.json').exists() else {}
 print('AAIP2LITE loopback bridge ready. Pair using token in '+str(path)+'. Not a shell sandbox.',flush=True)
 ThreadingHTTPServer(('127.0.0.1',a.port),make_handler(Tools(home/'workspaces',config),token)).serve_forever()
if __name__=='__main__':main()
