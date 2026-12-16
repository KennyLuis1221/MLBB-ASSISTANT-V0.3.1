# Buildmaster Mobile 0.22.0

Assistente experimental para Mobile Legends no Android 10 ou superior. Recomenda o próximo equipamento e explica a decisão a partir de informações visíveis. Processamento local, sem controle do jogo. O próprio jogo pode exigir conexão. O núcleo é o Strategic Memory Engine 22.0.

## Instalar com segurança

1. Entre no GitHub e baixe [Buildmaster-022-offline](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49843006990/artifacts/17021855737). Extraia o ZIP. O GitHub mantém os artefatos por prazo limitado.
2. Na pasta extraída, use `sha256sum -c SHA256SUMS.txt` ou `Get-FileHash .\Buildmaster-Mobile-0.22.0.apk` no PowerShell. Compare o APK com [o hash publicado](evidencias/v22/apk/SHA256SUMS.txt).
3. **Esta compilação usa certificado diferente da V0.21.** O Android recusa a atualização direta. Preserve a instalação anterior se precisar dos seus dados. Use outro aparelho de teste sem esse pacote. A desinstalação apaga dados privados. Não há restauração automática de configurações, calibrações ou memória. Exporte diagnósticos se necessário e guarde separadamente as fontes das calibrações e o catálogo de origem.
4. Use o instalador do Android com autorização temporária para a fonte escolhida ou `adb install Buildmaster-Mobile-0.22.0.apk` em dispositivo autorizado. Abra **Configurações → Testar reconhecimento com capturas** para ensaiar mídia autorizada em modo avião. Para projeção, toque em **Iniciar painel flutuante** e confirme as permissões. Pause e encerre a sessão no próprio painel. Use a sobreposição apenas onde for permitida.

## Validação de campo

[Primeiro teste no Xiaomi e exportação do ZIP](CAMPO22.md). Ative o registro antes de iniciar a captura e exporte antes de começar outra sessão.

## O que foi comprovado

[Relatório estratégico e limitações](V022.md) · [Matriz de qualidade](MATRIZ.md) · [Testes e telas](TEST_REPORT.md) · [Mudanças](CHANGELOG.md)

[Procedimento físico](VALIDACAO_ANDROID.md) · [Diagnósticos](DIAGNOSTICS.md) · [Ensaios reproduzíveis](validacao/README.md) · [Histórico da V0.21](V021.md)

Não foram medidos acertos em partidas reais, estabilidade no HyperOS e tempo até recomendação útil em celular. A base de conhecimento é parcial. Confira o preço, o inventário e os efeitos vigentes antes da compra.

## Assinatura de validação

O identificador continua `com.mlbb.assistant.validation`, versão interna 23. O [certificado debug v2](evidencias/v22/apk/assinatura.txt) da compilação automática é efêmero. Para futuras séries de teste, o responsável pode configurar uma chave dedicada de validação compatível com o formato debug do Android, alias androiddebugkey, em BUILDMASTER_VALIDATION_DEBUG_BASE64 nos Secrets do repositório. Base64 não protege chaves por si só. Nunca use uma chave de produção. Guarde cópia privada segura, revise o código antes de liberar segredos e limite quem pode alterar o workflow.

Execute manualmente o [workflow](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/blob/139c413/.github/workflows/sme.yml) em uma revisão confiável com stable_validation marcado. A opção exige o segredo e valida o alias. Compare a impressão SHA-256 do certificado entre as versões antes de usar `adb install -r`. Mantenha o pacote e aumente o versionCode. A chave persistente não foi configurada nem usada nesta entrega. O primeiro APK com essa chave inicia outra série de assinatura.

## Código e compilação

[Execução Android](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49843006990) · [Fontes da compilação](https://github.com/KennyLuis1221/MLBB-ASSISTANT-V0.3.1/actions/runs/49843006990/artifacts/17020068538) · [Revisão do APK](evidencias/v22/apk/COMMIT.txt)

O arquivo de fontes do CI corresponde ao commit da compilação. Os relatórios desta branch foram finalizados depois. Use JDK 17, SDK 35, Build Tools 35.0.0 e Gradle 8.9. A primeira compilação baixa dependências. Para reproduzir a revisão sem alterações, extraia o ZIP interno e execute na raiz das fontes.

```bash
cd android-app
gradle --no-daemon -PmlbbCommit=139c413ec1027c82cf651cd7a073dbee04c600b8 :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Se modificar o projeto, registre a revisão correspondente. A assinatura de uma nova compilação altera seu hash.
