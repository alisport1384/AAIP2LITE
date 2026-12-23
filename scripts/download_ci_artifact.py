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
  z=zipfile.ZipFile(io.BytesIO(response.read()));checks=None;apk=None
  for name in z.namelist():
   if name.endswith('apk-sha256.txt'):checks=z.read(name).decode()
   if name.endswith('.apk'):apk=z.read(name)
   if ('test-results/' in name and name.endswith('.xml')) or name.endswith('lint-results-debug.xml'):
    target=root/'reports/hotfix';target.mkdir(exist_ok=True);(target/Path(name).name).write_bytes(z.read(name))
  assert apk and checks;digest=hashlib.sha256(apk).hexdigest();assert digest==checks.split()[0]
  filename='AAIP2LITE-0.1.1-alpha-debug.apk';(dest/filename).write_bytes(apk)
  evidence={'run_id':run['id'],'url':run['url'],'source_commit':run['sha'],'conclusion':run['conclusion'],'apk_bytes':len(apk),'sha256':digest,'checksum_verified_against_ci':True,'device_tested':False,'semantic_quality_certified':False}
  (root/'reports/apk-hotfix-evidence.json').write_text(json.dumps(evidence,indent=2)+'\n');(dest/'SHA256SUMS-0.1.1.txt').write_text(digest+'  '+filename+'\n');print(json.dumps(evidence,indent=2))
if __name__=='__main__':main()
