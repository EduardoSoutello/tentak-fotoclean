# Tentak FotoClean

Aplicativo Android nativo (Kotlin + Jetpack Compose) para encontrar **fotos duplicadas e visualmente similares** diretamente no celular, com revisão rápida por gestos (**arrastar para a direita mantém**, **arrastar para a esquerda envia para a lista de exclusão**) e gerenciamento seguro antes de apagar definitivamente.

## Funcionalidades

- **Detecção 100% local e offline:**
  - **Duplicadas exatas:** identifica cópias idênticas por tamanho + hash SHA-256 rápido (`100%`).
  - **Similares visuais:** utiliza `dHash` de 64 bits (distância de Hamming) com 3 níveis de sensibilidade (**Rigoroso**, **Equilibrado** e **Amplo**) e destaque automático da foto de **Melhor Qualidade** em cada grupo.
- **Revisão por gestos (Swipe):**
  - **Arrastar para a direita:** manter a foto.
  - **Arrastar para a esquerda:** adicionar à lista de exclusão.
  - Faixa comparativa das fotos do mesmo grupo para inspecionar lado a lado (toque para ampliar), além de botões de **Excluir**, **Desfazer** e **Manter**.
  - Alternância entre os modos **Duplicadas e Similares** e **Todas as Fotos**.
- **Gerenciamento seguro da Lista de Exclusão:**
  - Persistência local da lista mesmo ao fechar o app, com cálculo de espaço (MB/GB) a liberar.
  - Recuperação individual ou total das fotos marcadas por engano.
  - Exclusão definitiva via API oficial do Android (`MediaStore.createDeleteRequest`), exigindo confirmação do sistema.

## Stack

- **Linguagem:** Kotlin 2.0
- **UI:** Jetpack Compose + Material 3 + Coil
- **Android:** `minSdk 26` (Android 8+), `compileSdk / targetSdk 35`
- **Testes:** JUnit 4 (`ImageSimilarityEngineTest`)

## Como compilar

```bash
./gradlew testDebugUnitTest assembleDebug
```

O APK de depuração será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Licença

Distribuído sob a licença [MIT](LICENSE).
