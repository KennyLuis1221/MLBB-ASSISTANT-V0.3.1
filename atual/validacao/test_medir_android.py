from medir_android import metrics


def test_ausencia_nao_vira_zero():
    assert all(v is None for v in metrics("", "", "", "").values())


def test_coleta_somente_processo_exato():
    sample = metrics("TOTAL PSS: 91200", "2% 12/com.mlbb.assistant.validation:other:\n"
                     "3.5% 13/com.mlbb.assistant.validation: 1% user",
                     "level: 15\nscale: 20\ntemperature: 370", "Thermal Status: 2")
    assert sample == dict(pss_kib=91200, cpu_pct=3.5, bateria_pct=75,
                          temperatura_bateria_c=37, termico=2)
