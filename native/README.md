# Flow — versão nativa (Android)

App Android **nativo** em Kotlin + Jetpack Compose, sem WebView.
O APK híbrido (Capacitor, pasta `apk/`) continua existindo até o nativo
ficar pronto; os dois usam o mesmo `applicationId` (`com.welington.flow`)
e a mesma chave release, então o nativo instala por cima do híbrido.

Documentação completa da arquitetura, do que foi portado e do que falta:
[`docs/NATIVE.md`](../docs/NATIVE.md).

## Estrutura

- `app/src/main/kotlin/com/welington/flow/` — código-fonte
  - `data/` — Room (banco local), repositórios, DataStore
  - `ui/` — telas Compose (Missões, Ficha, Calendário, Ouro, Muse) e tema
  - `auth/` — login do Google + leitura da Agenda
  - `ai/` — assistente por API (Gemini) com fallback local
- `app/src/main/res/` — recursos (cores e tema seguem os tokens do Figma)

## Build

O build roda no GitHub Actions (`.github/workflows/build-native.yml`):
Java 21, Gradle 8.11.1, `gradle :app:assembleRelease`. O APK release
assinado sai como artefato `flow-native-release-apk`. Sem a chave release
nos segredos, o build usa a chave debug para a assinatura (só para teste).
