"""Resuma um diagnóstico Android por sessão sem copiar texto livre nem identificadores."""
import argparse
import json
from pathlib import Path


def resumo(data, commit):
    if data.get("commit") != commit:
        raise ValueError("O commit do diagnóstico difere do build solicitado")
    def inteiro(d, k, default=None):
        n = d.get(k, default)
        if type(n) is not int or n < 0:
            raise ValueError(f"Contador ausente ou inválido em {k}")
        return n
    alerts = []
    counts = {k: inteiro(data, k) for k in (
        "quadros_recebidos", "quadros_validos", "quadros_processados",
        "quadros_descartados", "quadros_fora_do_prazo", "erros")}
    for k in ("entrega_visual_sem_medicao", "entregas_acima_da_meta"):
        counts[k] = inteiro(data, k, 0)
    if not counts["quadros_recebidos"]:
        alerts.append("Sem quadros recebidos. Confira projeção e visibilidade.")
    elif not counts["quadros_validos"]:
        alerts.append("Nenhum quadro válido. Confira foco, formato e conteúdo.")
    elif not counts["quadros_processados"]:
        alerts.append("Nenhuma publicação local. Confira prazos e interrupções.")
    if counts["quadros_fora_do_prazo"] or counts["entregas_acima_da_meta"]:
        alerts.append("Há atrasos ou descartes por prazo.")
    if counts["entrega_visual_sem_medicao"]:
        alerts.append("Há entregas sem confirmação de renderização.")
    windows = {}
    for name in ("processamento", "publicacao", "intervalos", "entrega", "expirados"):
        if name not in data:
            if name != "expirados":
                alerts.append("Sem medição de " + name)
            continue
        fields = ("n", "p50_ms", "p95_ms", "p99_ms", "max_sessao_ms")
        window = {k: inteiro(data[name], k) for k in fields}
        times = list(window.values())[1:]
        if not 1 <= window["n"] <= 300 or times != sorted(times):
            raise ValueError("Distribuição inconsistente em " + name)
        windows[name] = window
        if times[-1] > 1000:
            alerts.append("Máximo acima de 1.000 ms em " + name)
    return {"contadores": counts, "janelas": windows, "alertas": alerts}


if __name__ == "__main__":
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("arquivo", type=Path)
    p.add_argument("--commit", required=True)
    args = p.parse_args()
    try:
        data = json.loads(args.arquivo.read_text(encoding="utf-8"))
        print(json.dumps(resumo(data, args.commit), indent=2, ensure_ascii=False))
    except (OSError, ValueError, AttributeError, TypeError) as error:
        p.error(str(error))
