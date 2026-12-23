"""Download the exact upstream source revision into ignored build dependencies."""
from pathlib import Path
import urllib.request,tarfile,io,hashlib,json
ROOT=Path(__file__).resolve().parents[1]
REV='a4e5552dbbb8128d5a3335b7dafba40a45a24eac'
def main():
 dest=ROOT/'third_party/llama.cpp'
 if (dest/'.source-revision').exists() and (dest/'.source-revision').read_text().strip()==REV:return
 data=urllib.request.urlopen(f'https://codeload.github.com/ggml-org/llama.cpp/tar.gz/{REV}',timeout=120).read()
 expected=json.loads((ROOT/'native-lock.json').read_text())['archive_sha256']
 assert hashlib.sha256(data).hexdigest()==expected,'Source archive checksum mismatch'
 dest.mkdir(parents=True,exist_ok=True)
 with tarfile.open(fileobj=io.BytesIO(data),mode='r:gz') as tar:
  for m in tar.getmembers():
   parts=Path(m.name).parts[1:]
   if not parts:continue
   if m.issym() or m.islnk():continue
   m.name=str(Path(*parts));tar.extract(m,dest,filter='data')
 (dest/'.source-revision').write_text(REV+'\n')
 print('Pinned llama.cpp source ready')
if __name__=='__main__':main()
