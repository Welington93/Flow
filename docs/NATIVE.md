# Flow — versão nativa (Android)

App Android **nativo** em Kotlin + Jetpack Compose, sem WebView.
É um recomeço: o APK híbrido (Capacitor, pasta `apk/`) continua existindo
até o nativo ficar pronto. Os dois usam o mesmo `applicationId`
(`com.welington.flow`) e a mesma chave release, então o nativo instala por
cima do híbrido quando o usuário trocar.

Versão atual: **0.2.0-native** (versionCode 5).

> **Sem mapa por enquanto** — por decisão do usuário (2026-12-09), a
> versão nativa começa SEM mapa (nem 2D nem 3D). O mapa 2D estilo jogo e
> o cenário 3D isométrico ficam para depois. A base é: Cards/Missões,
> Ficha, Calendário, Ouro (do jogo), Muse, dados locais, login do Google
> e IA por API.

> **⚠️ Personagens extras — SÓ no APK.** O APK nativo tem 4 heróis para
> escolher (Trickster, Sylas, Lyra e Kael); o Flow continua só com o
> Trickster. Quando o APK for sincronizado com o Flow depois, os
> personagens extras DEVEM ser preservados — **nunca apagá-los numa
> sincronização**. A escolha fica salva no aparelho (DataStore,
> `hero_id`) e não existe no Flow.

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
      MainActivity.kt        # host + navegação inferior (5 abas) + rota Ajustes
      FlowApp.kt             # Application + container manual de DI
      data/
        Models.kt            # entidades Room (banco versão 2)
        FlowDatabase.kt      # DAOs + banco (flow.db)
        GameRules.kt         # regras puras: bestiário, cenas, títulos, escala
        Heroes.kt            # catálogo de heróis — SÓ no APK (ver aviso acima)
        Repositories.kt      # GameEngine: ledger de XP/ouro, combo, dano, chefe
        SettingsStore.kt     # DataStore: chave Gemini, modelo, client ID,
                             #   herói, modo escuro, escala de trabalho
      ui/
        theme/Theme.kt       # paleta exata do Flow (theme.css) + DM Sans/Marcellus
        Dates.kt             # fuso America/Campo_Grande, formatos
        MissionsScreen.kt    # Cards do dia + Missões diárias
        CharacterScreen.kt   # Ficha do Personagem + herói + Conta Google
        CalendarScreen.kt    # grade do mês
        GoldScreen.kt        # Ouro do jogo
        MuseScreen.kt        # chat da assistente + energia + memória
        SettingsScreen.kt    # Configurações: Dano, Escala, modo escuro
        Components.kt        # StatBar, SectionTitle, FlowCard (moldura dupla)...
      auth/GoogleAuthManager.kt  # login Google + sync da Agenda
      ai/
        AssistantService.kt  # interface + fábrica (Gemini ou local)
        GeminiAssistant.kt   # chamada à API Gemini
        LocalAssistant.kt    # assistente local por regras
        AiContext.kt         # contexto enviado à IA
    src/main/res/
      font/                  # DM Sans (400–900) + Marcellus, TTFs embutidos
      drawable-nodpi/        # arte Genshin: 4 heróis + 16 cenas
```

## 3. O que foi portado

- **Cards/Missões**: eventos do dia em cards grandes em carrossel, com
  cena Genshin por atividade, nome, horário, status, inimigo da área
  com barra de HP, play/pausar/retomar/concluir, Recomeçar e Cancelar
  (os mesmos controles do Flow), tarefas com checkbox e timer por
  tarefa (segurar o timer edita os minutos), concluir, criar missão.
  O card atual mostra o retrato do herói escolhido. Missões diárias
  no topo (até 3, das áreas), com placar "x/y concluídas", inimigo e
  HP — a conclusão é automática, quando o dano cobre o HP (sem
  checkbox manual).
- **Ficha do Personagem**: retrato do herói (só um, sem duplicação),
  título (Aprendiz → Lenda), nível, barra de XP, sequência de dias,
  HP e Mana, Ouro em moedas, chefe da semana (X/Y áreas), conquistas
  (barco/roupa/ilhas douradas), botão Descansar, áreas em
  desenvolvimento (adicionar) e Conta Google. A engrenagem ao lado do
  avatar abre as Configurações, como no Flow.
- **Heróis (só no APK)**: Trickster, O Sábio (padrão); Sylas, o velho
  sábio; Lyra, a Arqueira; Kael, o Guardião. Escolha na Ficha, salva
  no aparelho. Ver o aviso no topo deste documento.
- **Calendário**: grade do mês com bolinhas nos dias com eventos, detalhe
  do dia e criação de missão.
- **Ouro**: **só o ouro do jogo** — saldo em moedas ganho em missões e
  no progresso, com histórico do livro-razão. Não há gestão de dinheiro
  real: sem categorias de lançamento, sem orçamento, sem contas fixas,
  sem dívidas, sem metas de economia (decisão do usuário, 2026-12-09).
- **Muse (assistente)**: chat com histórico no aparelho, check-in de
  energia 1–5 + Responder, Memória (adicionar/esquecer), configurações
  da IA. Padrão Gemini `gemini-3.8-flash` (ver `apk/AI_SETUP.md`); sem
  chave, assistente local por regras (criar evento, missões, ouro,
  energia, lembrar). A Muse real não pode ser embutida. A assistente
  não lança gastos.
- **Login do Google**: lê só a "Minha Agenda" (Calendar API, só leitura),
  com cache local. Sem as credenciais configuradas (ver
  `apk/GOOGLE_SETUP.md`), usa a agenda local. O client ID do cliente Web
  "Flow Web" já vem configurado como padrão no código e pode ser trocado
  na Ficha do personagem.
- **Ajustes**: Dano (uma linha por área, todas as áreas), Escala de
  trabalho (data-âncora, período e horas de trabalho) e modo escuro.
  Sem tiles de Assistente/Comércio — eles vivem na barra de baixo.
- **Dados só no aparelho**: Room (`flow.db`, versão 2) + DataStore.
  Nada sai do aparelho sem chave de IA configurada.

## 4. Regras do jogo (as 20 decisões de 2026-12-09, portadas)

Implementadas no `GameEngine` (`data/Repositories.kt`) e em
`data/GameRules.kt`. Toda concessão de XP/ouro passa pelo `xp_ledger`
(idempotente por chave), então toque duplo, re-play ou recomeço nunca
faram nada.

| # | Regra | Como ficou no nativo |
|---|---|---|
| 1 | Ouro de jogo com ledger; sem XP de dinheiro, sem Gastador | `GoldLedger` + `XpLedger`; play +5, concluir +20, dia +30, missão diária +15, em moedas, nunca R$; sem financeiro |
| 2 | Sono sem bônus; só o dia novo restaura o HP | HP/Mana derivados do dia; Dormir não dá bônus |
| 3 | Chefe da semana: derrota automática | Todas as áreas com ≥1 atividade na semana (seg–dom) → +100 XP, sem botão |
| 4 | Títulos Aprendiz → Lenda | Aprendiz (1), Aventureiro (2), Cavaleiro (4), Herói (7), Lenda (10) |
| 5 | −10 XP só para missão diária | Na virada do dia, cada missão diária não finalizada tira 10 XP |
| 6 | Combo zera na virada; sem farm | `RpgState` com a data do combo; play sobre sessão finalizada ou recomeçar não soma combo; o combo só sobe quando o play realmente paga |
| 7 | Combo dobra o dano por tarefas | Dano por tarefas ×2 com combo ativo |
| 8 | Sem golpes manuais | Nenhum botão +1/+5/+10; dano só do timer das tarefas |
| 9 | Play até 5 min antes vale +10 | Tolerância ±5 min do início; conta para o combo |
| 10 | Épica dobra só play e finish | ×2 no +10 e no +20; dia +30, +5 de tarefa e XP de inimigo não dobram |
| 11 | Tela de Dano para todas as áreas | Editor em Ajustes → Dano lista todas as áreas |
| 12 | Qualquer timer decorrido conta dano | `damageMs` soma o decorrido mesmo sem concluir a tarefa |
| 13 | Dano pela palavra-chave da tarefa | Dano vai para a área da palavra-chave da tarefa, não do evento |
| 14 | Inimigo do card = monstro da área | Bestiário de 14 monstros × 5 níveis, por hash estável da área |
| 15 | Desempate só com XP dos últimos 14 dias | Seleção das missões diárias ordena por última atividade e XP de 14 dias |
| 16 | Desmarcar remove +5, dano e XP | Ao tirar o tique: estorna o +5 e zera o dano contado da tarefa |
| 17 | Sequência só quebra com missões não concluídas | Dia sem missões não quebra nem conta; só quebra com missões pendentes |
| 18 | Escala configurável | Ajustes → Escala; 12×36 padrão, âncora 2026-12-06, período 48h |
| 19 | Nada do grupo (a) da auditoria | Sem jornada, Campanha, financeiro, Casa, Metas, Atributos, clima, mapa; sem "Encerrar" duplicado (só "Concluir") |
| 20 | Sem textos explicativos (T1–T14) | Telas sem parágrafos que ensinam o jogo |

Botões removidos da base nativa nesta versão, por não existirem no Flow
atual: **"Encerrar"** (duplicado com "Concluir", em `MissionsScreen`),
o **checkbox manual das missões diárias** (a conclusão é automática,
pelo dano), e o **botão de excluir área** na Ficha (o Flow não tem
excluir área na Ficha). Botões do Flow que faltavam e foram
acrescentados para espelhar: **Pausar/Retomar**, **Recomeçar** (com
confirmação), **Cancelar** (com confirmação, manda para o Reagendar),
**De novo** (jogar de novo após concluir) e **Descansar** na Ficha.
A única coisa a mais no APK é a escolha de personagem.

## 5. Visual

- **Paleta exata do Flow** (`theme.css`, tema claro): fundo `#ece5d8`,
  superfície `#fbf8ef`, texto `#333d55`, dourado `#9c7c2e`, linha
  dourada pálida `#d3bc8e`, borda `#c2a45c`, HP verde, Mana azul.
  Tema escuro com os tokens `[data-theme="dark"]` do mesmo arquivo.
  Cards com a moldura dupla dourada do Genshin.
- **Fontes embutidas** (`res/font/`): DM Sans 400/500/600/700/800/900
  (`dm_sans_regular/medium/semibold/bold/extrabold/black.ttf`) e
  Marcellus 400 (`marcellus_regular.ttf`), baixadas do Google Fonts
  (TTFs estáticos, magic `00 01 00 00` conferido). Marcellus nos
  títulos/display, DM Sans no resto, números tabulares nos timers.
- **Arte** (`res/drawable-nodpi/`): `hero_trickster`, `hero_sylas`,
  `hero_lyra`, `hero_kael` e as cenas `scene_estudo`, `scene_treino`,
  `scene_oracao`, `scene_trabalho`, `scene_cozinha`, `scene_limpeza`,
  `scene_organizacao`, `scene_preparacao`, `scene_hidro`,
  `scene_deslocamento`, `scene_descanso`, `scene_refeicao`,
  `scene_dormir`, `scene_geral`, `scene_vila`, `scene_floresta`.
  Não usados: `scene_estudo_alt`, `scene_treino_alt` (variantes
  antigas) e `scene_mapa` (o app não tem mapa). O retrato do herói
  aparece no card atual e na Ficha; as cenas ilustram os cards.
- Estilo visual: anime 3D cel-shaded estilo Genshin, traço adulto e
  sério, roupa detalhada, cores vivas. Nada de chibi, nada infantil.

## 6. O que falta

- **Mapa 2D estilo jogo** (reino com os lugares das missões, Trickster
  andando pelos eventos na sequência da agenda) — próxima etapa.
- **Cenário 3D isométrico** — etapa seguinte ao mapa 2D.
- **Reagendar**: o Cancelar marca o evento como cancelado e ele aparece
  na lista do dia no Calendário, mas ainda não há a seção Reagendar
  com "Voltar pra linha do tempo" e "Substituir" do Flow.
- **Excluir missão**: existe no repositório, mas ainda sem botão na tela
  (no Flow fica nas opções de editar do evento).
- Notificações/alarme 5 min antes dos eventos (hoje só no Flow web).
- Clima (chover no mapa quando chove de verdade) — depende do mapa.
- Sincronização de escrita na Agenda (hoje só leitura),
  testes automatizados.
- Publicação na Play Store (conta de desenvolvedor; o APK já é o mesmo
  formato e a mesma assinatura do híbrido).

## 7. Limites conhecidos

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
- **Migração do banco**: a versão 2 do Room usa
  `fallbackToDestructiveMigration` — quem tinha a v1 (builds 0.1.0)
  perde os dados locais ao atualizar para a 0.2.0.
- **Derrota do inimigo**: quando o dano cai abaixo do HP depois de uma
  derrota (ex.: desmarcar uma tarefa), o inimigo continua marcado como
  vencido e o XP fica — coerente com "apagar não tira o XP já ganho".
