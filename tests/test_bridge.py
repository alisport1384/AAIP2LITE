import sys,tempfile,unittest,json,threading,urllib.request,urllib.error
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'bridge'))
from agent import Tools,calculate,make_handler,ThreadingHTTPServer
class BridgeTests(unittest.TestCase):
 def setUp(self):self.temp=tempfile.TemporaryDirectory();self.tools=Tools(self.temp.name)
 def tearDown(self):self.temp.cleanup()
 def test_paths(self):
  for path in ['../../secret','/etc/passwd','../other/a']:
   with self.assertRaises(ValueError):self.tools.path('work',path)
  with self.assertRaises(ValueError):self.tools.path('../bad','a')
 def test_symlink(self):
  base=self.tools.workspace('work');(base/'link').symlink_to('/etc')
  with self.assertRaises(ValueError):self.tools.path('work','link/passwd')
 def test_file_roundtrip_backup(self):
  self.tools.call('w','file.write',{'path':'notes/a.txt','text':'سلام'})
  self.assertEqual(self.tools.call('w','file.read',{'path':'notes/a.txt'})['text'],'سلام')
  self.tools.call('w','file.write',{'path':'notes/a.txt','text':'new'})
  self.assertEqual(len(list((self.tools.workspace('w')/'.history').glob('*.bak'))),1)
 def test_unknown(self):
  with self.assertRaises(ValueError):self.tools.call('w','fake.tool',{})
 def test_shell_requires_approval(self):
  if 'bash.run' in self.tools.capabilities()['tools']:
   with self.assertRaises(PermissionError):self.tools.call('w','bash.run',{'command':'echo no'})
 def test_math(self):
  self.assertEqual(calculate('2+3*4'),14)
  from fractions import Fraction
  self.assertEqual(calculate('0.1+0.2'),Fraction(3,10))
  self.assertEqual(calculate('(1/3)*3'),1)
  self.assertEqual(calculate('1/3'),Fraction(1,3))
  self.assertEqual(calculate('8/4/2'),1)
  for expression in ['__import__("os").system("id")','9**999999','(1).__class__','[1]*999999']:
   with self.assertRaises((ValueError,SyntaxError)):calculate(expression)
 def test_svg_no_injection(self):
  self.tools.call('w','image.svg',{'text':'<script>alert(1)</script>','path':'image.svg'})
  text=self.tools.path('w','image.svg').read_text();self.assertNotIn('<script>',text)
 def test_no_diffusion_claim_when_unavailable(self):self.assertNotIn('image.diffusion',self.tools.capabilities()['tools'])
 def test_http_auth_and_call(self):
  server=ThreadingHTTPServer(('127.0.0.1',0),make_handler(self.tools,'test-only'))
  thread=threading.Thread(target=server.serve_forever,daemon=True);thread.start();url=f'http://127.0.0.1:{server.server_port}/tool'
  try:
   request=urllib.request.Request(url,data=b'{"tool":"capabilities"}',method='POST')
   with self.assertRaises(urllib.error.HTTPError) as e:urllib.request.urlopen(request)
   self.assertEqual(e.exception.code,401)
   request.add_header('Authorization','Bearer test-only');result=json.load(urllib.request.urlopen(request));self.assertTrue(result['ok']);self.assertFalse(result['result']['shell_is_sandboxed'])
  finally:server.shutdown();server.server_close();thread.join()
if __name__=='__main__':unittest.main()
