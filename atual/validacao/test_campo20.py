import json
from campo20 import field_report


def test_trade_with_wrong_owner_and_unavailable_balance(tmp_path):
    samples = []
    for n in (1, 2):
        player = dict(jogador_id="abc", equipe="Aliado", heroi="Layla", lado_indice=0,
                      linha_indice=0, slots=[dict(slot=6, estado="ITEM_CONFIRMED",
                                                 item="Boots" if n == 1 else "Swift Boots")])
        expected = dict(partida="m", quadro=n, placar=True, jogadores=[player], saldo=100)
        observed = dict(quadro=n, sha256=str(n)*64, placar_atual=True,
                        jogadores=[dict(player, jogador_id=str(n))])
        (tmp_path / f"e{n}").write_text(json.dumps(expected))
        (tmp_path / f"o{n}").write_text(json.dumps({"quadros": [observed]}))
        samples.append(dict(partida="m", quadro=n, esperado=f"e{n}", observado=f"o{n}",
                            origem="teste", conjunto="avaliacao"))
    metrics = field_report(samples, tmp_path)["metricas"]
    assert metrics["associacao_slot_6"]["recall"] == .5
    assert metrics["associacao_slot_1"]["recall"] is None
    assert metrics["mudanca_de_slot"]["fn"] == 1
    assert metrics["saldo"]["abstencao"] == 1
