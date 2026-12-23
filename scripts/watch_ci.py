"""Privately observe this repository's latest workflow. Never prints credentials."""
import urllib.request,json,time,sys
from pathlib import Path
TOKEN=Path('/home/user/.cache/aaip2lite-github').read_text().strip()
API='https://api.github.com/repos/alisport1384/AAIP2LITE'
def get(path):
 req=urllib.request.Request(API+path,headers={'Authorization':'Bearer '+TOKEN,'Accept':'application/vnd.github+json'})
 with urllib.request.urlopen(req,timeout=30) as r:return json.load(r)
def main():
 sha=sys.argv[1];last='';start=time.time()
 while time.time()-start<2400:
  runs=get('/actions/runs?per_page=10')['workflow_runs'];matching=[r for r in runs if r['head_sha']==sha]
  if matching:
   r=matching[0];jobs=get('/actions/runs/'+str(r['id'])+'/jobs')['jobs']
   state=json.dumps({'id':r['id'],'sha':sha,'status':r['status'],'conclusion':r['conclusion'],'url':r['html_url'],'jobs':[{'name':j['name'],'status':j['status'],'conclusion':j['conclusion'],'steps':[{'name':s['name'],'status':s['status'],'conclusion':s['conclusion']} for s in j.get('steps',[])]} for j in jobs]},indent=2)
   if state!=last:print(state,flush=True);last=state
   if r['status']=='completed':
    Path('reports/ci-result.json').write_text(state+'\n');return
  time.sleep(20)
 print('Watch timeout; build outcome not verified',flush=True)
if __name__=='__main__':main()
