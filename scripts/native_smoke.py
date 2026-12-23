"""Actual app JNI CPU smoke with a fresh public pinned model. Does not access older projects."""
from pathlib import Path
import json,hashlib,urllib.request,subprocess,os,shutil
ROOT=Path(__file__).resolve().parents[1]
def main():
 lock=json.loads((ROOT/'scripts/reference-model-lock.json').read_text())
 cache=Path(os.environ.get('AAIP2LITE_TEST_CACHE',str(Path.home()/'.cache/aaip2lite-native')));cache.mkdir(parents=True,exist_ok=True)
 model=cache/lock['filename']
 def valid():return model.exists() and model.stat().st_size==lock['bytes'] and hashlib.file_digest(model.open('rb'),'sha256').hexdigest()==lock['sha256']
 if not valid():
  url=f"https://huggingface.co/{lock['repository']}/resolve/{lock['revision']}/{lock['filename']}"
  req=urllib.request.Request(url,headers={'User-Agent':'AAIP2LITE-reference-smoke/0.1.2'})
  with urllib.request.urlopen(req,timeout=180) as src,model.open('wb') as dst:shutil.copyfileobj(src,dst,1024*1024)
  assert valid(),'Reference model checksum mismatch'
 build=cache/'build';cmake=os.environ.get('CMAKE','cmake')
 subprocess.run([cmake,'-S',str(ROOT/'app/src/main/cpp'),'-B',str(build),'-DCMAKE_BUILD_TYPE=Release'],check=True)
 subprocess.run([cmake,'--build',str(build),'-j',os.environ.get('AAIP2LITE_BUILD_JOBS','2')],check=True)
 commands=json.loads((build/'compile_commands.json').read_text())
 assert any('ggml' in x['file'] and '-O3' in x['command'] for x in commands),'Tensor kernel optimization absent'
 classes=cache/'classes';classes.mkdir(exist_ok=True)
 subprocess.run(['javac','-encoding','UTF-8','-d',str(classes),str(ROOT/'app/src/main/java/dev/aaip2lite/NativeEngine.java'),str(ROOT/'app/src/main/java/dev/aaip2lite/ChatPolicy.java'),str(ROOT/'app/src/main/java/dev/aaip2lite/RequestPlan.java'),str(ROOT/'app/src/main/java/dev/aaip2lite/PromptBudget.java'),str(ROOT/'scripts/NativeSmoke.java'),str(ROOT/'scripts/LatencySmoke.java')],check=True)
 lib=list(build.rglob('libaaip2lite.so'));assert len(lib)==1,lib
 subprocess.run(['java','-Dfile.encoding=UTF-8','-Djava.library.path='+str(lib[0].parent),'-cp',str(classes),'NativeSmoke',str(model),str(ROOT/'reports/native-reference-smoke.json')],check=True,timeout=300)
 subprocess.run(['java','-Dfile.encoding=UTF-8','-Djava.library.path='+str(lib[0].parent),'-cp',str(classes),'LatencySmoke',str(model),str(ROOT/'reports/native-latency-smoke.json')],check=True,timeout=300)
if __name__=='__main__':main()
