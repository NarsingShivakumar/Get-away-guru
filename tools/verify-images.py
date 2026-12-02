#!/usr/bin/env python3
from pathlib import Path
import json, sys
seed = Path(__file__).resolve().parents[1] / "src/main/resources/seed"
paths = json.loads((seed / "image-inventory.json").read_text())
packages = json.loads((seed / "packages.json").read_text())
if len(paths) != 276 or len(set(paths)) != 276 or len(packages) != 243 or any(p["image"] not in paths for p in packages):
    sys.exit("Catalog manifest mismatch")
missing = []
for name in paths:
    f = seed / name
    if not f.is_file() or not 0 < f.stat().st_size <= 5*1024*1024:
        missing.append(name)
if missing:
    print(f"Missing or invalid-size image files: {len(missing)}", file=sys.stderr)
    print("\n".join(missing), file=sys.stderr)
    sys.exit(1)
print(f"Verified {len(paths)} image files and {len(packages)} package mappings. Spring Boot will additionally validate binary image signatures.")
