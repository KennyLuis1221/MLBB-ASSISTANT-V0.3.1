# Android 0.18.0 de validação

[Execução 49536044948](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49536044948) · [Pacote com ambas as edições](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49536044948/artifacts/16878125031) · [Instalação e ensaio](VALIDACAO_ANDROID.md)

A compilação usa `7f50bd866a544eec1c67237fcddb82addc367d5d`, código de versão 19, API mínima 29, alvo 35. O fluxo atual é development-v023.yml. Commits posteriores de documentação e validação não integram o APK. As fontes Android materializadas localmente foram comparadas recursivamente com o ZIP da execução, sem diferença. Também coincidiram os fontes do servidor, excluídos caches Python.

| Edição | Pacote | INTERNET | SHA-256 do APK |
|---|---|---|---|
| Base | com.mlbb.assistant.validation | Ausente | `008d0d400e16175bc1152a0bb67b578c5bc9923e3bb761ee8f757efa7b17e123` |
| IA | com.mlbb.assistant.ia.validation | Presente | `9a868dfbd67a4e00852a7db243543b3c7c59606e9752edfdab578bef073a8cd8` |

Ambos passaram no apksigner com assinatura v2 Android Debug. O SHA-256 do certificado é `1b419ca2be481d163e6e1c03ce21afaefd96bedef80d0d0e736cbc7fa0187851`. O pacote foi baixado e verificado novamente com sha256sum. [Saídas de assinatura, manifesto e hashes](evidencias/operacional/)

Um certificado debug de outra execução pode impedir atualização mesmo com o mesmo identificador. Preserve a instalação existente se houver divergência. Use outro aparelho para o ensaio ou exporte os dados e avalie o impacto antes de remover uma edição antiga. Não houve publicação de release. O link de artefato requer acesso ao GitHub e está sujeito à retenção do Actions.
