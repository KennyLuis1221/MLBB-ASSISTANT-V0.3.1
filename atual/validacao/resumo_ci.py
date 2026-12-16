"""Resume artefatos do CI baixados em resultados, API-29 e API-35."""
import argparse
from collections import Counter
from datetime import datetime, timedelta
import json
from pathlib import Path
import re
import xml.etree.ElementTree as ET

START = "Start process bitmap"
END = "OCR process succeeded"
LOG = re.compile(r"^\S+\s+(\d\d:\d\d:\d\d\.\d+)\s+(\d+)\s+\d+\s+\w PipelineManager: (.*)")


def cycles(lines):
    pending = {}
    intervals = []
    unmatched = 0
    for line in lines:
        found = LOG.match(line)
        if not found:
            continue
        timestamp, pid, message = found.groups()
        instant = datetime.strptime(timestamp, "%H:%M:%S.%f")
        if START in message:
            unmatched += pid in pending
            pending[pid] = instant
        elif END in message:
            start = pending.pop(pid, None)
            if start is None:
                unmatched += 1
                continue
            if instant < start:
                instant += timedelta(days=1)
            intervals.append(round((instant-start).total_seconds()*1000))
    return intervals, unmatched + len(pending)


def report(path):
    result = {}
    for label in ("resultados", "API-29", "API-35"):
        folder = path / label
        tests = [ET.parse(p).getroot() for p in sorted(folder.rglob("TEST-*.xml"))]
        if not tests:
            raise ValueError(f"Sem resultados em {folder}")
        output = {k: sum(int(s.get(k, 0)) for s in tests)
                  for k in ("tests", "skipped", "errors", "failures")}
        output["casos"] = sorted(t.get("name") for suite in tests for t in suite.iter("testcase"))
        if label == "resultados":
            output["lint"] = Counter(i.get("severity") for f in folder.rglob("lint-results-*.xml")
                                     for i in ET.parse(f).getroot().iter("issue"))
        else:
            output["ocr_ms"] = []
            output["eventos_sem_par"] = 0
            for f in sorted(folder.rglob("logcat-*CapturePanelTest*.txt")):
                samples, missing = cycles(f.read_text(errors="replace").splitlines())
                output["ocr_ms"].extend(samples)
                output["eventos_sem_par"] += missing
        result[label] = output
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("diretorio", type=Path)
    print(json.dumps(report(parser.parse_args().diretorio), indent=2, ensure_ascii=False))
