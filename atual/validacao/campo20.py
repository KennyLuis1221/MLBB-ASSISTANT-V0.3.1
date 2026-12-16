"""Adiciona associações e transições ao relatório padrão de replays autorizados."""
import argparse
import json
from collections import defaultdict
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "tools"))
from score_real_captures import (Scores, evaluate, load, index_rows, slots_of, visible_item,
                                 EMPTY, MISATTRIBUTED, frame_for)
from audit_visual_catalog import ALIASES, read_refs


def field_report(rows, root):
    report = evaluate(rows, root)
    if not report["amostras"]:
        raise ValueError("Nenhum quadro independente de avaliação")
    groups = defaultdict(Scores)
    histories = {}
    assignments = defaultdict(dict)
    used = set()
    exports = {}
    for sample in sorted(rows, key=lambda r: (r["partida"], r["quadro"])):
        if sample["conjunto"] != "avaliacao":
            continue
        path = root / sample["observado"]
        if path not in exports:
            exports[path] = load(path)
        frame = frame_for(exports[path], sample["quadro"])
        if frame.get("duplicado") or frame["sha256"] in used:
            continue
        used.add(frame["sha256"])
        match = sample["partida"]
        truth = load(root / sample["esperado"])
        predicted = index_rows(frame["jogadores"]) if frame["placar_atual"] else {}
        if truth.get("saldo") is not None:
            groups["saldo"].add(truth["saldo"], frame.get("saldo"))
        for position, player in index_rows(truth["jogadores"]).items():
            name = player.get("jogador_id")
            if not name or not player.get("heroi") or not player.get("equipe"):
                continue
            obs = predicted.get(position, {})
            alias = obs.get("jogador_id")
            consistent = all(obs.get(k) == player[k] for k in ("heroi", "equipe"))
            mapping = assignments[match]
            if consistent and alias and alias not in mapping.values():
                mapping.setdefault(name, alias)
            owner = consistent and alias and mapping.get(name) == alias
            slots = slots_of(obs)
            for idx, slot in slots_of(player).items():
                key = (match, name, idx)
                expected = visible_item(slot)
                if expected is None:
                    histories.pop(key, None)
                    continue
                observed = visible_item(slots.get(idx, ("NOT_OBSERVED", None)))
                if observed is not None and not owner:
                    observed = MISATTRIBUTED
                if expected != EMPTY:
                    groups[f"associacao_slot_{idx}"].add(expected, observed)
                if key in histories and histories[key] != expected:
                    groups["mudanca_de_slot"].add(expected, observed)
                histories[key] = expected
    for index in range(1, 7):
        groups[f"associacao_slot_{index}"]
    groups["saldo"]
    groups["mudanca_de_slot"]
    report["metricas"].update({k: v.report() for k, v in groups.items()})
    heroes, items = read_refs(Path(__file__).resolve().parents[1] / "android-app/app/src/main/assets/references_v7.txt")
    report["sem_amostra"] = {}
    for k, names in (("herois", heroes), ("heroi_proprio", heroes),
                     ("deteccao_itens", {ALIASES.get(n, n) for n in items})):
        classes = report["metricas"][k]["classes"]
        report["sem_amostra"][k] = sorted(n for n in names if not classes.get(n, {}).get("amostras"))
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("manifesto", type=Path)
    file = parser.parse_args().manifesto
    print(json.dumps(field_report(load(file), file.parent), ensure_ascii=False, indent=2))
