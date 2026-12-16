"""Incorporate the supplemental roster without changing the baseline descriptor test."""
import json
import sys
from pathlib import Path
root = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(root / 'tools'))
from audit_visual_catalog import audit
assets = root / 'android-app/app/src/main/assets'
report = audit(assets)
extra = {r.split('\t')[1] for r in (assets / 'knowledge21.tsv').read_text().splitlines() if r.startswith('D\t')}
report['herois_catalogo'] += len(extra)
report['herois_sem_referencia'] += sorted(extra - set(report['hero_ref_fora_catalogo']))
report['hero_ref_fora_catalogo'] = sorted(set(report['hero_ref_fora_catalogo']) - extra)
report['suplemento_parcial'] = '2.2.38'
print(json.dumps(report, ensure_ascii=False, indent=2))
