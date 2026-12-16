import json
from zipfile import ZipFile
import pytest
from relatorio22 import resumo


def pacote(path, ids):
    with ZipFile(path, 'w') as z:
        z.writestr("notas.jsonl", "privado")
        z.writestr("sessao.jsonl", "\n".join(json.dumps(dict(
            sessao=s, evento="quadro", dados=dict(processamento_ms=i)))
            for i,s in enumerate(ids)))


def test_rotacao(tmp_path):
    path = tmp_path / "teste.zip"
    pacote(path, ["a"] * 10)
    out = resumo(path)
    assert not out["inicio_retido"]
    assert out["processamento_ms"] == dict(n=10, p50=4, p95=9, p99=9)
    assert out["latencia_local_ms"]["p50"] is None
    assert "privado" not in str(out)


def test_mistura(tmp_path):
    path = tmp_path / "teste.zip"
    pacote(path, ["a", "b"])
    with pytest.raises(ValueError):
        resumo(path)
