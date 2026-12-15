"""Gera o TSV importável a partir de uma árvore materializada, sem alterar o APK."""
import argparse
from pathlib import Path
import tempfile
import subprocess
import sys
import shutil
import hashlib

PIN = "f87524ba1b0af913142fd9f88c5251838326c019"
BASE = "d0d96e8ecdd62553bfee83a7f75f8dbac4ad86c0"
ASSET = Path("android-app/app/src/main/assets/strategy13.tsv")


def statistical(line):
    columns = line.split("\t")
    return columns[0] in ("C", "Y") or (columns[0] == "B" and columns[4] in ("played", "guide"))


def generate(root):
    original = (root / ASSET).read_bytes()
    if hashlib.sha256(original).hexdigest() != "ab996854f853d910d41b63a615f97cb915b784787859fe26f696464afed99be2":
        raise ValueError("Catálogo base inesperado")
    with tempfile.TemporaryDirectory() as temp:
        tmp = Path(temp)
        (tmp / ASSET).parent.mkdir(parents=True)
        for folder in ("v0_13", "v0_13_1"):
            shutil.copytree(root / "updates" / folder, tmp / "updates" / folder)
        importer = tmp / "updates/v0_13/import_data.py"
        script = importer.read_text().replace(BASE, PIN)
        script = script.replace("d=json.loads(raw)", """import hashlib
assert hashlib.sha1(b'blob '+str(len(raw)).encode()+bytes([0])+raw).hexdigest()=='8a27f563363d8cdb95a0e546501377bc6232116a'
d=json.loads(raw)""")
        importer.write_text(script)
        subprocess.run([sys.executable, str(importer)], cwd=tmp, check=True)
        new = [r for r in (tmp / ASSET).read_text().splitlines() if statistical(r)]
    rows = [r for r in original.decode().splitlines() if not statistical(r)]
    rows[0] = "V\t2026-12-14\t" + PIN
    return ("\n".join(rows + new) + "\n").encode()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("materializado", type=Path)
    parser.add_argument("saida", type=Path)
    args = parser.parse_args()
    result = generate(args.materializado)
    with args.saida.open("xb") as f:
        f.write(result)
    print(hashlib.sha256(result).hexdigest())
