from conferir import resumo
import pytest


def dados():
    return dict(commit="abc", quadros_recebidos=1, quadros_validos=1, quadros_processados=1,
                quadros_descartados=0, quadros_fora_do_prazo=0, erros=0, token="privado")


def test_ausencia_de_medicao_nao_aprova_prazo():
    r = resumo(dados(), "abc")
    assert "Sem medição de entrega" in r["alertas"]
    assert "privado" not in str(r)


def test_rejeita_build_diferente_e_percentis_invertidos():
    with pytest.raises(ValueError):
        resumo(dados(), "xyz")
    with pytest.raises(ValueError):
        resumo(dict(dados(), entrega=dict(n=2,p50_ms=5,p95_ms=3,p99_ms=8,max_sessao_ms=8)), "abc")


def test_maximo_sobrevive_a_janela():
    r = resumo(dict(dados(), entrega=dict(n=300,p50_ms=4,p95_ms=5,p99_ms=9,max_sessao_ms=1001)), "abc")
    assert "Máximo acima de 1.000 ms em entrega" in r["alertas"]
