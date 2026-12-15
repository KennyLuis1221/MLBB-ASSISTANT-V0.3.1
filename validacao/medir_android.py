"""Coleta apenas indicadores agregados do próprio assistente e do dispositivo via ADB."""
import argparse
import csv
import re
import subprocess
import time
from pathlib import Path

PACKAGE = "com.mlbb.assistant.validation"
FIELDS = ("segundos", "pss_kib", "cpu_pct", "bateria_pct", "temperatura_bateria_c", "termico")


def metrics(mem, cpu, battery, thermal):
    def number(pattern, text):
        value = re.search(pattern, text, flags=re.MULTILINE)
        return float(value[1]) if value else None
    pss = number(r"TOTAL PSS:\s*(\d+)", mem)
    if pss is None:
        pss = number(r"^\s*TOTAL\s+(\d+)\s", mem)
    temp = number(r"^\s*temperature:\s*(-?\d+)", battery)
    level = number(r"^\s*level:\s*(\d+)", battery)
    scale = number(r"^\s*scale:\s*(\d+)", battery)
    return {
        "pss_kib": pss,
        "cpu_pct": number(r"^\s*([\d.]+)%\s+\d+/" + re.escape(PACKAGE) + r":\s", cpu),
        "bateria_pct": 100*level/scale if scale and level is not None else None,
        "temperatura_bateria_c": None if temp is None else temp/10,
        "termico": number(r"^\s*Thermal Status:\s*(\d+)", thermal),
    }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("saida", type=Path)
    parser.add_argument("--serial")
    parser.add_argument("--minutos", type=int, default=30)
    parser.add_argument("--intervalo", type=int, default=30)
    args = parser.parse_args()
    if args.minutos < 1 or args.intervalo < 5:
        parser.error("Use pelo menos um minuto e intervalo de cinco segundos")
    adb = ["adb"] + (["-s", args.serial] if args.serial else [])

    def read(*cmd):
        try:
            result = subprocess.run(adb + ["shell", *cmd], text=True, capture_output=True, timeout=12)
            return result.stdout if result.returncode == 0 else ""
        except subprocess.TimeoutExpired:
            return ""

    if "package:" not in read("pm", "path", PACKAGE):
        parser.error("Verifique o dispositivo autorizado e a instalação do SME")
    with args.saida.open("x", newline="", encoding="utf-8") as output:
        writer = csv.DictWriter(output, fieldnames=FIELDS)
        writer.writeheader()
        start = time.monotonic()
        for due in range(0, args.minutos*60+1, args.intervalo):
            time.sleep(max(0, start + due - time.monotonic()))
            stamp = round(time.monotonic() - start, 1)
            row = metrics(read("dumpsys", "meminfo", PACKAGE), read("dumpsys", "cpuinfo"),
                          read("dumpsys", "battery"), read("dumpsys", "thermalservice"))
            writer.writerow(dict(segundos=stamp, **row))
            output.flush()


if __name__ == "__main__":
    main()
