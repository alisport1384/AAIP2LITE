"""Download only this project's observed run artifact, dropping auth on redirects."""
import urllib.request,urllib.error,json,zipfile,io,time,hashlib,sys
from pathlib import Path
class NoRedirect(urllib.request.HTTPRedirectHandler):
 def redirect_request(self,*args):return None
def main():
 root=Path(__file__).resolve().parents[1];run=json.loads((root/'reports/ci-result.json').read_text());assert run['conclusion']=='success'
 token=Path('/home/user/.cache/aaip2lite-github').read_text().strip();base='https://api.github.com/repos/alisport1384/AAIP2LITE'
 request=urllib.request.Request(base+'/actions/runs/'+str(run['id'])+'/artifacts',headers={'Authorization':'Bearer '+token})
 artifacts=json.load(urllib.request.urlopen(request))['artifacts'];dest=Path('/home/user/AAIP2LITE-delivery');dest.mkdir(exist_ok=True)
 for artifact in artifacts:
  if artifact['name']!='AAIP2LITE-debug-and-evidence':continue
  request=urllib.request.Request(artifact['archive_download_url']+'?nonce='+str(time.time_ns()),headers={'Authorization':'Bearer '+token})
  try:response=urllib.request.build_opener(NoRedirect).open(request)
  except urllib.error.HTTPError as e:
   if e.code!=302:raise
   response=urllib.request.urlopen(e.headers['Location'],timeout=90)
  z=zipfile.ZipFile(io.BytesIO(response.read()));checks=None;apks={}
  for name in z.namelist():
   if name.endswith('apk-sha256.txt'):checks=z.read(name).decode()
   if name.endswith('.apk'):apks[Path(name).name]=z.read(name)
   if name.endswith('native-reference-smoke.json') or name.endswith('native-optimization.json') or name.endswith('native-latency-smoke.json') or name.endswith('arithmetic-differential.json'):(root/'reports'/Path(name).name).write_bytes(z.read(name))
   if (('test-results/' in name or 'androidTest-results/' in name) and name.endswith('.xml')) or name.endswith('lint-results-debug.xml') or name.endswith('signing-certificate.txt'):
    target=root/'reports/hotfix';target.mkdir(exist_ok=True);(target/Path(name).name).write_bytes(z.read(name))
  assert apks and checks
  hashes={Path(line.split()[-1]).name:line.split()[0] for line in checks.splitlines()}
  results=[]
  for filename,apk in apks.items():
   digest=hashlib.sha256(apk).hexdigest();assert digest==hashes[filename]
   (dest/filename).write_bytes(apk)
   results.append({'filename':filename,'apk_bytes':len(apk),'sha256':digest})
  evidence={'run_id':run['id'],'url':run['url'],'source_commit':run['sha'],'conclusion':run['conclusion'],'artifacts':results,'checksum_verified_against_ci':True,'device_tested':False,'semantic_quality_certified':False}
  (root/'reports/apk-hotfix-evidence.json').write_text(json.dumps(evidence,indent=2)+'\n');(dest/'SHA256SUMS-0.1.4.txt').write_text(''.join(x['sha256']+'  '+x['filename']+'\n' for x in results));print(json.dumps(evidence,indent=2))
if __name__=='__main__':main()
