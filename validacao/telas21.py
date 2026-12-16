"""Tempos de exibição da Activity registrados pelo sistema durante a instrumentação."""
import json
from pathlib import Path
import re
import sys
root = Path(sys.argv[1])
rx = re.compile(r'Displayed com\.mlbb\.assistant\.validation/com\.mlbb\.assistant\.MainActivity.*?\+(?:(\d+)s)?(\d+)ms')
result = {}
for api in ('API-29', 'API-35'):
    result[api] = {}
    for log in sorted((root / api).rglob('logcat-*CapturePanelTest*.txt')):
        name = log.stem.rsplit('-', 1)[1]
        result[api][name] = [1000*int(a or 0)+int(b) for a,b in rx.findall(log.read_text(errors='replace'))]
print(json.dumps(result,indent=2))
