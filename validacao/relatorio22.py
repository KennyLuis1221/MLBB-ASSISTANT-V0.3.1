"""Resumo offline do trecho retido. Não extrai arquivos nem imprime anotações."""
import json
import math
from collections import Counter
from zipfile import ZipFile


def resumo(path):
    with ZipFile(path) as archive:
        if archive.namelist().count("sessao.jsonl") != 1:
            raise ValueError("Selecione uma sessão única ao exportar")
        with archive.open("sessao.jsonl") as source:
            limit = 4 * 1024 * 1024
            raw = source.read(limit + 1)
            if len(raw) > limit:
                raise ValueError("Sessão excede o limite de leitura")
    records = [json.loads(line) for line in raw.splitlines() if line.strip()]
    ids = {r["sessao"] for r in records}
    if len(ids) != 1 or not next(iter(ids)):
        raise ValueError("Sessão ausente ou misturada")
    events = Counter(r["evento"] for r in records)
    frames = [r["dados"] for r in records if r["evento"] == "quadro"]
    last = frames[-1] if frames else {}
    def stats(key, event="quadro"):
        xs = [r["dados"].get(key) for r in records if r["evento"] == event]
        xs = sorted(x for x in xs if type(x) in (int, float) and 0 <= x < math.inf)
        return dict(n=len(xs), **{f"p{q}": xs[math.ceil(q * len(xs) / 100) - 1]
                                   if xs else None for q in (50, 95, 99)})
    return dict(eventos=events, inicio_retido=bool(events["inicio"]),
                entrega_ms=stats("total_ms", "exibicao"), render_ms=stats("render_ms", "exibicao"), fim_retido=bool(events["fim"]),
                processamento_ms=stats("processamento_ms"), latencia_local_ms=stats("latencia_local_ms"),
                contadores_ultimo_quadro={k: last.get(k) for k in
                    ("quadros_recebidos", "quadros_descartados", "quadros_duplicados",
                     "quadros_fora_do_prazo", "primeira_decisao_ms")})


if __name__ == "__main__":
    import sys
    print(json.dumps(resumo(sys.argv[1]), indent=2, ensure_ascii=False))
