#!/bin/bash
set -euo pipefail
mkdir -p sample/classes
java -m jdk.compiler/com.sun.tools.javac.Main -d sample/classes common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/SculptedCrown.java tools/GroveSampler.java
java -cp sample/classes GroveSampler sample/content
python3 - <<'PY'
from pathlib import Path
import zipfile
folder=Path("sample/content")
functions=list(folder.rglob("*.mcfunction"))
assert len(functions)==30
with zipfile.ZipFile("RTF-Grove-Sampler-26.4.zip","w",compression=zipfile.ZIP_DEFLATED) as f:
 for p in sorted(folder.rglob("*")):
  if not p.is_file():continue
  entry=zipfile.ZipInfo(p.relative_to(folder).as_posix())
  entry.compress_type=zipfile.ZIP_DEFLATED
  f.writestr(entry,p.read_bytes())
PY
