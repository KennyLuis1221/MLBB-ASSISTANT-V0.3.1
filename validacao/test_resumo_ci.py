from resumo_ci import cycles, START, END


def test_cycles_never_match_another_process():
    def log(t, pid, label):
        return f"12-16 {t} {pid} 100 D PipelineManager: {label}"
    assert cycles([log("23:59:59.900", 1, START), log("00:00:00.050", 2, END),
                   log("00:00:00.301", 1, END), log("00:00:01.250", 2, START)]) == ([401], 2)
