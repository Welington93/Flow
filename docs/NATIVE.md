# Flow — versão nativa (Android)

App Android **nativo** em Kotlin + Jetpack Compose, sem WebView.
É um recomeço: o APK híbrido (Capacitor, pasta `apk/`) continua existindo
até o nativo ficar pronto. Os dois usam o mesmo `applicationId`
(`com.welington.flow`) e a mesma chave release, então o nativo instala por
cima do híbrido quando o usuário trocar.

> **Sem mapa por enquanto** — por decisão do usuário (2026-12-09), a
> versão nativa começa SEM mapa (nem 2D nem 3D). O mapa 2D estilo jogo e
> o cenário 3D isométrico ficam para depois. A base é: Cards/Missões,
> Ficha, Calendário, Ouro (do jogo), Muse, dados locais, login do Google
> e IA por API.

## 1. Stack

| Peça | Versão |
|---|---|
| Kotlin | 2.1.20 |
| Android Gradle Plugin | 8.7.3 |
| Gradle | 8.11.1 (via `gradle/actions/setup-gradle` no CI) |
| Java | 21 (CI) |
| Compose BOM | 2024.10.01 (Material 3) |
| compileSdk / targetSdk | 35, minSdk 26 |
| Room (KSP) | 2.7.1 |
| DataStore Preferences | 1.1.1 |
| Navigation Compose | 2.8.0 |
| play-services-auth | 21.3.0 |
| OkHttp | 4.12.0 |

O build **só roda no GitHub Actions** (`.github/workflows/build-native.yml`):
a VM da Muse não tem Java/Android SDK. O workflow faz
`gradle :app:assembleRelease` e publica o artefato
`flow-native-release-apk`. Sem os segredos da chave release, o build
usa a chave debug para assinar (só para teste).

## 2. Estrutura

```
native/
  settings.gradle.kts / build.gradle.kts / gradle.properties
  gradle/libs.versions.toml
  app/
    build.gradle.kts
    src/main/AndroidManifest.xml
    src/main/kotlin/com/welington/flow/
      MainActivity.kt        # host + navegação inferior (5 abas)
      FlowApp.kt             # Application + container manual de DI
      data/
        Models.kt            # entidades Room
        FlowDatabase.kt      # DAOs + banco (flow.db, versão 1)
        Repositories.kt      # regras de XP/ouro e acesso a dados
        SettingsStore.kt     # DataStore: chave Gemini, modelo, client ID
      ui/
        theme/Theme.kt       # paleta Flow (pergaminho, dourado, noite)
        Dates.kt             # fuso America/Campo_Grande, formatos
        MissionsScreen.kt    # Cards do dia + Missões diárias
        CharacterScreen.kt   # Ficha do Personagem + Conta Google
        CalendarScreen.kt    # grade do mês
        GoldScreen.kt        # Ouro do jogo
        MuseScreen.kt        # chat da assistente + energia + memória
        Components.kt        # StatBar, SectionTitle, FlowCard...
      auth/GoogleAuthManager.kt  # login Google + sync da Agenda
      ai/
        AssistantService.kt  # interface + fábrica (Gemini ou local)
        GeminiAssistant.kt   # chamada à API Gemini
        LocalAssistant.kt    # assistente local por regras
        AiContext.kt         # contexto enviado à IA
    src/main/res/            # cores, tema, strings, ícone do app
```

## 3. O que foi portado

- **Cards/Missões**: eventos do dia em cards grandes, com nome, horário,
  status, play, tarefas com checkbox e timer por tarefa, concluir,
  encerrar e criar missão. Missões diárias no topo (até 3, das áreas),
  com placar "x/3 concluídas".
- **Ficha do Personagem**: nível, barra de XP, sequência de dias, HP e
  Mana, Ouro, áreas em desenvolvimento (adicionar/excluir) e Conta Google.
- **Calendário**: grade do mês com bolinhas nos dias com eventos, detalhe
  do dia e criação de missão.
- **Ouro**: **só o ouro do jogo** — saldo dourado do RPG ganho em missões
  e no progresso, com histórico do livro-razão. Não há gestão de dinheiro
  real: sem categorias de lançamento, sem orçamento, sem contas fixas,
  sem dívidas, sem metas de economia (decisão do usuário, 2026-12-09).
- **Muse (assistente)**: chat com histórico no aparelho, check-in de
  energia 1–5, Memória (adicionar/esquecer), configurações da IA.
  Padrão Gemini `gemini-3.8-flash` (ver `apk/AI_SETUP.md`); sem chave,
  assistente local por regras (criar evento, missões, ouro, energia,
  lembrar). A Muse real não pode ser embutida.
- **Login do Google**: lê só a "Minha Agenda" (Calendar API, só leitura),
  com cache local. Sem as credenciais configuradas (ver
  `apk/GOOGLE_SETUP.md`), usa a agenda local. O client ID é placeholder
  no código (`YOUR_GOOGLE_OAUTH_CLIENT_ID`).
- **Regras de XP/ouro** (iguais às do Flow): play no horário +10 XP/+5
  ouro; concluir evento +20 XP/+20 ouro; dia completo +30 XP/+30 ouro e
  +1 dia de sequência; missão diária +15 XP/+15 ouro; nível a cada
  100 XP. Só o tempo das tarefas conta. Apagar evento/tarefa não tira
  XP nem ouro já ganhos.
- **Dados só no aparelho**: Room (`flow.db`) + DataStore. Nada sai do
  aparelho sem chave de IA configurada.

## 4. O que falta

- **Mapa 2D estilo jogo** (reino com os lugares das missões, Trickster
  andando pelos eventos na sequência da agenda) — próxima etapa.
- **Cenário 3D isométrico** — etapa seguinte ao mapa 2D.
- **Arte Genshin**: as 6 imagens de referência estão em
  `~/workspace/flow-figma-genshin/` (vila, floresta, Trickster, mapa,
  cenas de Estudo e Treino). São arquivos binários e não entraram neste
  push (o push por snapshot só aceita texto UTF-8): subir pela interface
  web do GitHub para `native/app/src/main/res/drawable-nodpi/` e ligar
  nas telas. Por enquanto o app usa a paleta e o ícone vetorial.
- Notificações/alarme 5 min antes dos eventos (hoje só no Flow web).
- Clima (chover no mapa quando chove de verdade) — depende do mapa.
- Tema escuro, sincronização de escrita na Agenda (hoje só leitura),
  testes automatizados.
- Publicação na Play Store (conta de desenvolvedor; o APK já é o mesmo
  formato e a mesma assinatura do híbrido).

## 5. Limites conhecidos

- **3D**: esta versão não tem 3D por decisão de escopo. E, de forma
  geral, 3D no nível do Genshin Impact não é alcançável com este stack:
  o Genshin usa motor de jogo profissional com modelos 3D feitos à mão
  por uma equipe grande. No nativo, o caminho para um 3D melhor seria
  um motor (Unity/Unreal) ou modelos `.glb` feitos no Blender — fora do
  alcance da Muse sozinha. O que o nativo ganha já é: renderização
  direta no hardware, sem a camada da WebView, o que deixa animações e
  mapas mais fluidos e abre caminho para ideias futuras.
- **Sync da Agenda**: `replaceDayFromCalendar` substitui os eventos do
  dia pelos do Google — eventos criados só no aparelho no mesmo dia são
  apagados no sync. Confirmar com o usuário se devem sobreviver.
- **Timer de tarefa**: o tempo decorrido é salvo ao pausar e ao sair da
  tela; se o app for morto com o timer rodando, o tempo desde o último
  salvamento pode se perder.
- **Login do Google**: só funciona após criar os Client IDs conforme
  `apk/GOOGLE_SETUP.md` (Web + Android, com o SHA-1 da chave release).
- **Build local**: não é possível na VM da Muse (sem Java/SDK); o
  primeiro build real acontece no GitHub Actions após este push.
