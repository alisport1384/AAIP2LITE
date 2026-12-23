"""Check generated Android compile commands, not just declared CMake options."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[1];reports=[]
for path in (root/'app/.cxx').rglob('compile_commands.json'):
 entries=json.loads(path.read_text());kernels=[e for e in entries if '/ggml' in e['file'] and e['file'].endswith(('.cpp','.c'))]
 assert kernels, 'No ggml tensor kernels found: '+str(path)
 for e in kernels:
  command=e.get('command',' '.join(e.get('arguments',[])))
  options=re.findall(r'(?:^|\s)(-O\S+)',command)
  assert options and options[-1] in ['-O3','-O2','-Ofast'],'Non-optimized kernel: '+e['file']+' '+str(options)
 reports.append({'compile_commands':str(path.relative_to(root)),'optimized_kernel_files':len(kernels),'verified':True})
assert reports,'No actual Android compile commands found'
(root/'reports/native-optimization.json').write_text(json.dumps(reports,indent=2)+'\n');print(json.dumps(reports,indent=2))
