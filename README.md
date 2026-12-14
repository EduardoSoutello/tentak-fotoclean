# Tentak FotoClean

[![Licença: MIT](https://img.shields.io/badge/Licen%C3%A7a-MIT-purple.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0%20%2B%20Jetpack%20Compose-7F52FF.svg)](https://kotlinlang.org)
[![Download APK](https://img.shields.io/badge/Download-APK%20v1.0.0-blue.svg)](https://github.com/EduardoSoutello/tentak-fotoclean/releases/download/v1.0.0/tentak-fotoclean-v1.0.0.apk)

Aplicativo Android nativo (**Kotlin + Jetpack Compose**) de código aberto para encontrar **fotos duplicadas e visualmente similares** diretamente no celular, com revisão rápida por gestos (**arrastar para a direita mantém**, **arrastar para a esquerda envia para a lista de exclusão**) e remoção segura pela API oficial do Android.

---

## Download do APK (Android 8+)

> **Baixar versão v1.0.0:** [**tentak-fotoclean-v1.0.0.apk**](https://github.com/EduardoSoutello/tentak-fotoclean/releases/download/v1.0.0/tentak-fotoclean-v1.0.0.apk) (`15,8 MB`)
>
> Todas as versões: [GitHub Releases](https://github.com/EduardoSoutello/tentak-fotoclean/releases/latest)

**Verificação de integridade (SHA-256):**
```text
1B564F5B9C081B27B78DAF8DB353B99A28C7EB3C3C948D87046970114209DA35
```

### Como instalar no celular Android
1. Baixe o arquivo `tentak-fotoclean-v1.0.0.apk` pelo link acima.
2. Toque no arquivo baixado e, se o Android pedir, autorize **"Instalar apps desconhecidos"** para o navegador ou gerenciador de arquivos.
3. Abra o **Tentak FotoClean** e conceda permissão de leitura de fotos da galeria.

---

## Funcionalidades

- **Detecção 100% local e offline:**
  - **Duplicadas exatas (`100%`):** identifica cópias idênticas combinando tamanho do arquivo + hash **SHA-256** rápido.
  - **Similares visuais (`dHash` 64 bits):** calcula o *difference hash* perceptual das imagens e agrupa fotos parecidas via distância de Hamming, com 3 níveis de sensibilidade (**Rigoroso**, **Equilibrado** e **Amplo**).
  - **Destaque automático da melhor foto:** sinaliza a imagem de **Melhor Qualidade** em cada grupo para facilitar a escolha.
- **Revisão rápida por gestos (Swipe):**
  - **Arrastar para a direita:** manter a foto.
  - **Arrastar para a esquerda:** enviar para a lista de exclusão.
  - Faixa comparativa das fotos do mesmo grupo para inspecionar lado a lado (com toque para ampliar) e botões de **Excluir**, **Desfazer** e **Manter**.
  - Alternância entre os modos **Duplicadas e Similares** e **Todas as Fotos**.
- **Lista de Exclusão segura:**
  - Nenhuma foto é apagada imediatamente ao arrastar: tudo fica em uma lista revisável com persistência local e cálculo de espaço (MB/GB) a liberar.
  - Permite recuperar fotos individualmente ou limpar toda a lista antes de confirmar.
  - A exclusão definitiva usa a API oficial do Android (`MediaStore.createDeleteRequest`), exigindo confirmação nativa do sistema.

---

## Como funciona

```mermaid
flowchart LR
  A["MediaStoreScanner<br/>Lê metadados da galeria"] --> B["ImageSimilarityEngine<br/>SHA-256 + dHash 64-bit"]
  B --> C["PhotoCleanerViewModel<br/>Agrupa duplicadas e similares"]
  C --> D["MainScreen (Compose)<br/>Swipe direita/esquerda + revisão"]
  D --> E["MediaStore.createDeleteRequest<br/>Confirmação nativa do Android"]
```

### Estrutura do projeto

```text
app/src/main/java/com/tentak/fotoclean/
├── MainActivity.kt                  # Ponto de entrada e permissões de galeria
├── data/
│   └── MediaStoreScanner.kt         # Leitura otimizada de imagens via MediaStore
├── engine/
│   └── ImageSimilarityEngine.kt     # Hash SHA-256, dHash 64 bits e agrupamento
├── model/
│   └── PhotoModels.kt               # Modelos de foto, grupo e nível de sensibilidade
└── ui/
    ├── MainScreen.kt                # Interface Jetpack Compose, swipe e lista de exclusão
    └── PhotoCleanerViewModel.kt     # Estado, fila de revisão e persistência local
```

---

## Privacidade e Permissões

O **Tentak FotoClean** **não possui permissão de acesso à internet** (`android.permission.INTERNET` não está declarada no `AndroidManifest.xml`). Todo o processamento acontece exclusivamente no aparelho, sem telemetria, anúncios ou envio de fotos para servidores externos.

| Permissão | Versão Android | Finalidade |
| :--- | :--- | :--- |
| `READ_MEDIA_IMAGES` | Android 13+ | Ler as fotos da galeria para análise de duplicidade |
| `READ_EXTERNAL_STORAGE` | Android 8 a 12 | Ler as fotos da galeria em versões anteriores ao Android 13 |
| `WRITE_EXTERNAL_STORAGE` | Android 8 a 10 | Permitir exclusão confirmada pelo usuário em versões legadas |

---

## Stack Técnica

- **Linguagem:** Kotlin 2.0 (JVM 17)
- **Interface:** Jetpack Compose + Material 3 + Coil
- **Compatibilidade:** `minSdk 26` (Android 8.0+) · `compileSdk / targetSdk 35`
- **Testes:** JUnit 4 (`ImageSimilarityEngineTest`)

---

## Como compilar e testar

### Pré-requisitos
- **JDK 17** (ex.: JetBrains Runtime / Android Studio JBR ou Eclipse Temurin 17)
- **Android SDK 35** configurado em `ANDROID_HOME` (ou `local.properties`)

### Comandos
```bash
# Rodar os testes unitários do motor de similaridade
./gradlew testDebugUnitTest

# Compilar o APK de depuração
./gradlew assembleDebug
```

O APK gerado ficará em `app/build/outputs/apk/debug/app-debug.apk`.

---

## Contribuição

Contribuições são bem-vindas! Abra uma *issue* para sugerir melhorias ou enviar um *pull request* com correções e novos recursos.

## Licença

Distribuído sob a licença [MIT](LICENSE) — livre para usar, estudar, modificar e redistribuir.
