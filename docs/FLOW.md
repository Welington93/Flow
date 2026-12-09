# Flow — Documentação completa

Documentação do app Flow (Painel de Hoje), com toda a lógica, para trabalho conjunto no GitHub e no APK.
Versão da documentação: **2026-12-09** (edição em lote das regras do jogo). App principal: `painel-de-hoje` (Flow). Cópia PWA separada: publicada em https://Welington93.github.io/Flow/. APK: repositório `Welington93/Flow`, pastas `apk/` (híbrido) e `native/` (nativo).

> Esta documentação descreve o comportamento atual do Flow. Um app novo de outra pessoa começa vazio: sem eventos, sem tarefas, sem XP, sem áreas. Nenhum dado pessoal do usuário original faz parte do app.
>
> Nomes técnicos em inglês: os itens do Flow são nomeados em inglês neste documento (entre crases), com os nomes que os programadores usam, para a IA localizar cada item na tela com precisão. O texto do app para o usuário continua em português.

---

## 1. Visão geral

O Flow transforma a agenda do dia numa rota jogável, tema One Piece, em aquarela, sem pixelado. O herói é o **Trickster, O Sábio** — jovem, óculos redondo de armação um pouco mais grossa, manto verde com runas, cajado de madeira. O herói tem história própria, separada da história do usuário: os Contrários racharam o Coração do Reino e o Trickster viaja sozinho para juntar os pedaços. O usuário não é o herói: é o **comandante** — cada ação no painel (dar play, fazer uma tarefa, concluir uma missão) é um comando de jogo, como apertar botões para comandar o herói.

- A vista inicial é **Cards** (`Cards`): um card grande por evento, em ordem de horário, com nome, horário, status, timer ao vivo, play e tarefas, cada um com o desenho em aquarela da batalha do Trickster contra o inimigo da missão.
- Ao abrir, a sequência de Cards rola sozinha até o **card de agora** (missão acontecendo no momento, ou ao vivo, próxima ou última do dia, nessa ordem) — só foco visual, sem abrir detalhes nem batalha.
- Sem textos explicativos no app: só o essencial. O usuário clica e descobre o que cada coisa faz.
- O painel atualiza sozinho de manhã, sem precisar instalar nada.
- Não há mapa 2D nem Jogo 3D no Flow. A referência visual do Flow é o **Quadro** — o artefato "Telas do Flow" (slug `telas-do-flow`), com as telas do Flow no visual atual.

### Artefatos

| Artefato | Tipo | Uso |
|---|---|---|
| Flow (`painel-de-hoje`) | App fullstack (TypeScript, React, servidor com banco), com sincronização com o Google Agenda | Painel principal do usuário |
| Quadro (`telas-do-flow`) | Artefato "Telas do Flow" | Referência visual do Flow — o visual do Quadro tem que ser igual ao do Flow |
| PWA (`painel-de-hoje-pwa` / site publicado) | App estático, offline, dados no aparelho | Cópia idêntica ao Flow, para compartilhar por link. Começa vazia, sem puxar agenda nem eventos de ninguém |
| APK (`apk/` no repo `Welington93/Flow`) | Capacitor, build no GitHub Actions | Mesmo app empacotado como aplicativo Android, com login do Google, offline e IA por API (Gemini) |
| APK nativo (`native/` no repo `Welington93/Flow`) | Kotlin, build no GitHub Actions | App Android nativo (v0.1.0-native), base: Cards, Ficha, Calendário, Ouro e Muse, sem mapa |

O painel principal NÃO deve ser transformado em PWA. A cópia PWA é separada e idêntica em lógica e estética.

---

## 2. Fonte dos eventos — Google Agenda

- Ler só o calendário principal do usuário, a **"Minha Agenda"** no Google Agenda. Ignorar todos os outros calendários, mesmo que apareçam desativados na visualização.
- Sincronização nos dois sentidos: o painel lê a agenda e também escreve nela (criar, editar e cancelar eventos no painel reflete no Google Agenda). A escrita foi implementada em 2026-12-04, mas **não pôde ser confirmada na checagem** — depende do teste do usuário criando ou editando um evento no painel.
- Se o usuário apagar um evento direto no Google Agenda, ele deve desaparecer por completo do painel, sem deixar rastros na rota, no Calendário, no ramal do cancelado, em sessão, tarefas ou XP.
- A escala de trabalho é configurável em Ajustes (padrão **12×36**: 12h de trabalho e 36h de folga). Em dia de trabalho, um evento configurado pode ser excluído da agenda do dia.

### Limites conhecidos das cópias

- A cópia PWA compartilhável não puxa o Google Agenda: usa agenda local (criar, editar e cancelar eventos dentro do painel, dados salvos no aparelho, começando vazia). A assistente dela é local, por regras — não é a Muse de verdade.
- O APK lê a agenda com login do Google (ver seção 15); sem as credenciais configuradas, ele usa a agenda local em cache.

---

## 3. Arquitetura

### Flow (fullstack)

- Cliente: React 19 + TypeScript, Tailwind CSS, TanStack Query (`client/src/App.tsx`, `client/src/assets/`).
- Servidor: Bun, ações tipadas com Zod (`server/src/actions.ts`), banco SQLite via Drizzle ORM (`server/src/schema.ts`, `app.db`).
- Ações de leitura e escrita: `getToday`, `controlSession`, `setTaskDone`, `setTaskTimerRun`, `loadTaskMinutesByArea`, `ensureDevelopingAreas`, entre outras. Não há ações mortas sem chamador no servidor: as ações de jornada, Campanha, financeiro, Casa, Metas, Atributos e clima foram removidas em 2026-12-09.
- Sessões de evento guardam play/pausa, tempo feito e XP concedido. Cache por dia/mês para atribuir tarefas a datas e áreas.
- Arte em aquarela gerada e guardada em `client/src/assets/`: `scene-*.webp` (cenas de batalha dos cards), `avatar-trickster.webp`.

### PWA (estático)

- Arquivos em `~/workspace/flow-pwa/`: `index.html`, `app.js`, `styles.css`, `manifest.webmanifest`, `sw.js`, `icons/`.
- Service worker na raiz, junto do `index.html`, para controlar o app inteiro e garantir o uso offline.
- Dados salvos no aparelho (localStorage/IndexedDB, conforme a build), reabrindo como ficou.
- A versão do service worker é elevada a cada publicação para forçar a atualização do shell. Quem já instalou a versão antiga precisa fechar e reabrir uma vez para trocar.

### APK (Capacitor)

- Projeto em `apk/` no repositório `Welington93/Flow`: `www/` (o app web), `android/` (projeto Android), `capacitor.config.json`, `package.json`, `AI_SETUP.md`, `GOOGLE_SETUP.md`, `scripts/generate-icons.py`.
- Build no GitHub Actions (`.github/workflows/build-apk.yml`): Node 24, Java 21, `npm install --legacy-peer-deps`, `npx cap sync android`, `gradle assembleRelease`, artefato `flow-release-apk`.
- Ver seção 15 para assinatura, releases e instalação.

### APK nativo

- Projeto em `native/` no repositório `Welington93/Flow`: app Android em Kotlin, sem mapa, com a base do Flow — Cards, Ficha, Calendário, Ouro e Muse.
- Build no GitHub Actions (`.github/workflows/build-native.yml`).
- Ver seção 15 para assinatura, releases e instalação.

---

## 4. Modelo de dados

### Evento (`CalEvent`)

- `id`, `title`, `start_at`, `end_at`, `date`
- `status`: vivo, concluído, encerrado, cancelado
- `tasks`: lista de tarefas do evento
- Eventos marcadores (`Acordar`, `Dormir`) não são missões — ver seção 5.

### Tarefa (`event_tasks`)

- `id`, `event_id`, `title`, `done`
- `timer_minutes`: duração configurada do timer (padrão: 25 min quando nulo)
- `timer_remaining_ms`: tempo restante quando pausado
- `timer_ends_at`: fim previsto quando rodando
- `timer_elapsed_ms` / `elapsed_ms`: tempo decorrido guardado
- Título com "Pausa" tem tratamento especial — ver seção 11.4.

### Área (`areas`)

- `id`, `name`, `keywords`: palavras-chave que reconhecem a área pelo nome do evento e pelo conteúdo das tarefas
- `color`
- O nome do evento sozinho deve bastar para definir o tipo de atividade e a habilidade (ex.: física, intelectual etc.).
- Áreas em desenvolvimento (ver seção 7) são marcadas no servidor e entram no reconhecimento da agenda e na escolha das missões diárias.

### Inimigo (`Enemy`)

- `area`, `name` (monstro do bestiário do reino), `max_hp`, `hp_left`, `xp_reward`, `level` (1 a 5), `damage_minutes`, `damage_amount`
- Um inimigo por área, por dia. Vencer o mesmo nível em 2 dias destrava o próximo nível.

### Sessão e XP

- Sessão por evento: `play_at`, `paused`, `elapsed`, `done`, `xp_awarded`
- XP por área, XP total, nível (1 nível = 100 XP), sequência de dias completos.

### Regra de dano (`damage_rules`)

- Por área: `damage_minutes` (quantos minutos de tarefa) valem `damage_amount` de dano. Padrão de cada área: **5 minutos = 1 de dano**. Editável em Ajustes — ver seção 8.

---

## 5. Cards e a rota do dia

### 5.1 Cards (`Cards`)

- Um card grande por evento, em ordem de horário, na sequência da agenda. Rolando para cima aparece o próximo.
- Cada card mostra: nome, horário, status, timer ao vivo, play e tarefas, com o desenho em aquarela da batalha do Trickster contra o inimigo da missão.
- O painel mostra quando um evento está em atraso (selo "Atrasado").
- É possível encerrar um evento manualmente, com botão, sem resumo de "como foi".
- Opção "Recomeçar evento" nas opções de editar do evento, para voltar ao normal e zerar o tempo feito quando clicar sem querer antes da hora.
- Eventos concluídos e cancelados ficam com cor mais apagada, para não confundir com os que ainda vai fazer. Só os concluídos e cancelados ficam apagados; os próximos e o atual continuam com a cor normal.
- No card expandido do evento, os botões de ação ficam já visíveis direto, só com o símbolo, sem o nome escrito, sem precisar do botão dos três pontinhos.
- O timer de uma tarefa não pode reiniciar quando o usuário clica em expandir o card ou volta: deve continuar de onde estava — por exemplo, com 9 minutos restantes de 20, sem voltar para 20 nem exigir dar play de novo.
- Clicar no card abre a janela em tela cheia com os detalhes do evento.

### 5.2 Acordar — ponto de partida (`WakeUp`)

- O Acordar é só o card de Partida no começo do carrossel, sem ser missão: sem play, sem timer, sem tarefas, sem conclusão.
- O horário dele é o início do primeiro evento do dia. Quando mudar esse horário na agenda, muda no card também. O horário é calculado ao vivo, a cada renderização, a partir do início do primeiro evento (`firstEventStartAt`); nada é guardado.
- Um evento da agenda com o título literal "Acordar" é renderizado como o mesmo ponto de partida, no seu lugar, em vez de duplicar o marcador sintético.

### 5.3 Dormir — ponto de chegada (`Sleep`)

- O Dormir não é um evento/missão: é só o card de Chegada no fim do carrossel, sem play, sem timer, sem conclusão.
- Na agenda ele continua 21:00–21:30.
- Se o dia não tiver evento Dormir, a rota termina numa chegada sintetizada, 21:00–21:30 (ou logo após a última missão), sem play, timer ou tarefas.
- A detecção de Dormir é tolerante a variações de título, como "Dormir 😴", "Hora de dormir", "Dormir cedo".
- O Dormir nunca pode virar missão. O Dormir é excluído da contagem de missões do dia. Ex.: com 3 missões + Dormir, o contador mostra "1/3", não "1/4".
- O capitão/avatar nunca para no Dormir como missão atual e não há alertas de play/término para ele.
- Sem tarefas pré-definidas no evento de preparação para dormir: o evento fica sem tarefas.

### 5.4 Cancelamento e evento substituto

- Quando um evento é cancelado, ele fica no lugar, apagado, no seu horário.
- Cancelar sempre pergunta o substituto: o formulário para adicionar o evento substituto aparece aberto automaticamente, sem o usuário precisar tocar na caixinha para procurá-lo.
- A rota do substituto conecta no próximo evento vivo, sem tempo vago.
- Apagar uma tarefa ou um evento inteiro que já teve tarefas feitas **não tira os minutos nem o XP já ganhos** — só no Flow. (Apagar direto no Google Agenda continua removendo minutos e XP; a decisão do usuário sobre mudar isso está pendente.)

---

## 6. Missões diárias (`DailyMissions`)

- As Missões diárias ficam atrás de **um botão** ("Missões diárias") no topo dos Cards, que abre e fecha a lista. Dentro de cada missão há o bloco de tarefas com os **mesmos timers dos cards de eventos**, para lutar sem sair da missão.
- **Não passam para o dia seguinte: elas se renovam.** A missão de hoje só vale hoje. No dia seguinte surgem missões novas. Elas **não vencem** — o termo "vencidas" não aparece em lugar nenhum. O placar mostra só as concluídas de hoje (ex.: "0/3 concluídas"). Não há texto explicativo no botão.
- São missões das **áreas das quais o usuário está se afastando**, para ele ficar equilibrado. A escolha lê os minutos de tarefas dos **14 dias anteriores** ao dia (o dia em si nunca conta, para o que ele faz hoje não trocar as missões no meio do dia) e ordena as áreas por negligência: mais tempo sem um único minuto de tarefa primeiro, depois menos minutos na janela, depois menos XP ganho na área nos **últimos 14 dias**. A escolha é estável durante o dia inteiro e se renova no dia seguinte. São no máximo **3 missões** por dia.
- Missão diária não finalizada no dia perde **−10 XP**. Evento comum não concluído não perde XP.
- Dentro da missão, o sistema é de tarefas, não de botões de dano: o dano vem dos minutos das tarefas, e a missão se conclui sozinha quando os minutos cobrem o HP do inimigo. As tarefas dos eventos da área contam também. Não há golpes manuais em lugar nenhum: o dano vem só do timer das tarefas.
- Refeições (café da manhã, lanche, almoço, janta) e sono **não são batalhas**: são momentos de recuperar energia. Concluir uma refeição devolve +20 HP e +10 mana. Preparar a refeição continua sendo batalha. A área de sono/descanso nunca vira Missão diária. O relato de como foi o sono é feito pelo usuário ao acordar, na conversa com a assistente.

---

## 7. Ficha do Personagem (`CharacterSheet`)

- O botão do avatar (Trickster) na barra de baixo abre só a Ficha do Personagem: desenho do Trickster, nível, Poder, sequência, Ouro, chefe da semana, história, HP e mana. Sem mapa na ficha.
- **Áreas que ele está desenvolvendo** (pedido de 2026-12-09), cada uma com suas atividades, seu XP e quantas vezes foi feita, e opção de **adicionar mais áreas** (nome + atividades). Exemplo genérico (não são os dados de ninguém):
  - **Área A** — Atividade 1, Atividade 2
  - **Área B** — Atividade 3
  - **Área C** — Atividade 4, Atividade 5
- As áreas adicionadas entram na mesma lista, no reconhecimento da agenda e na escolha das missões diárias. As demais áreas da vida não aparecem nesta seção.

---

## 8. Dano editável (`DamageSettings`, em Ajustes)

- Em **Ajustes** (engrenagem ao lado do avatar, na barra de baixo) há a tela **Dano**: uma linha por área, com dois números editáveis — quantos minutos de tarefa valem quanto de dano naquela área. A tela cobre **todas as áreas**, não só as em desenvolvimento.
- **Padrão de cada área: 5 minutos = 1 de dano.** Área nova nasce com esse padrão.
- O dano editado passa a valer na hora, nos cards e nas missões diárias. O XP não muda — só o dano.
- Regra fixa: **só o tempo das tarefas conta para XP e dano; o tempo do evento (play) nunca conta para nada.** Missão longa com XP dobrado é medida pela soma dos timers das tarefas chegando a 2h (não pela duração do evento). "Pausa" não conta.
- Qualquer tempo decorrido de timer de tarefa conta para o dano, mesmo sem concluir a tarefa — não precisa concluir para o dano valer.
- O dano de uma tarefa vai para o inimigo da área reconhecida pela **palavra-chave da tarefa**, não para o inimigo da área do evento.

---

## 9. Sistema de XP e RPG

- Play no horário: **+10 XP**. Concluir o evento: **+20 XP**. Completar todos os eventos do dia: **+30 XP e +1 dia de sequência**. Nível a cada **100 XP**. XP por área da vida. Um dia sem missões não quebra a sequência: ela só quebra quando há missões no dia e nem todas são concluídas.
- Aviso 5 minutos antes do início de um evento, para dar o play e ganhar os 10 XP. A tolerância do play no horário é de 5 minutos para os dois lados: até 5 minutos **antes** do início ou até 5 minutos depois, o play vale +10 e conta para o combo. Se atrasar mais de 5 minutos, ainda pode dar o play, mas só ganha o XP do término (+20), não os +10.
- Missão épica (dia de trabalho configurado, soma dos timers das tarefas chegando a 2h, ou título difícil) paga **XP dobrado só no play e no finish** (+10 e +20). O +30 do dia completo, o +5 por tarefa de outra área e o XP de inimigo não dobram.
- Combo ×2 após 3 plays no horário seguidos: o XP dobra e o dano por tempo de tarefas dobra também. Um play atrasado quebra o combo. O combo **zera na virada do dia** e não pode ser farmado: play sobre sessão finalizada ou recomeçar o evento não conta para o combo.
- Não há golpes manuais: os botões de golpe (+1/+5/+10) não existem. A única fonte de dano é o tempo das tarefas.
- Energia como HP e Mana: **só o dia novo restaura o HP** — não há bônus de sono; pausa e oração recuperam Mana; missões gastam energia. Botão **Descansar** (+25 HP, +25 mana) e aviso de energia baixa.
- Títulos conforme o nível: **Aprendiz (Nv 1), Aventureiro (2), Cavaleiro (4), Herói (7), Lenda (10)**.
- Chefe da semana: **derrota automática** — quando todas as áreas tiverem ao menos 1 atividade concluída na semana, o chefe é derrotado sozinho e os **+100 XP** entram, sem botão.
- Loot visual: barco dourado com 7 dias de sequência, roupa dourada com 14, ilhas douradas com 30.
- Inimigos do reino (bestiário: Slime, Goblin, Esqueleto, Orc, Golem, Harpia, Troll, Aranha Gigante etc.). O inimigo do card é o **monstro da área** do evento. Cada inimigo tem HP, XP de recompensa e visual próprio, crescendo com o nível (níveis 1 a 5; vencer o mesmo nível em 2 dias destrava o próximo). Os inimigos voltam todo dia; área nova ganha inimigo na hora.
- Tabela de HP e XP por nível de inimigo:

| Nível | HP | XP |
|---|---|---|
| 1 | 10 | 15 |
| 2 | 20 | 30 |
| 3 | 30 | 45 |
| 4 | 40 | 60 |
| 5 | 50 | 75 |

- Dano só pelo tempo de tarefas — ver seção 8.

---

## 10. Ouro (`Gold`)

- O **Ouro é ouro de jogo**, com fonte própria: play no horário **+5**, concluir evento **+20**, dia completo **+30**, missão diária **+15**. É exibido como **número de moedas, nunca em R$**.
- O dinheiro real **não existe no Flow**: fica só no **Painel Financeiro** separado (slug `painel-financeiro`). O XP do dinheiro e o Gastador estão desligados, e a assistente do Flow não lança gastos.
- A tela Ouro (`GoldView`) mostra só o saldo em moedas. Não há categorias, orçamentos, contas, metas, dívidas, lançamentos nem lista de compras no Flow.

---

## 11. Tarefas dentro dos eventos

### 11.1 Timer (`EventTasks`)

- Cada tarefa tem um timer editável.
- Para editar o tempo do timer de uma tarefa, é clicar e segurar no timer (ex.: 25 min), que abre a edição. O toque simples continua como está (play/pausa). O gesto de segurar é de 500 ms no Flow.
- Depois de editar o timer e confirmar em OK, o play deve funcionar no primeiro clique, sem precisar clicar duas vezes.
- Quando o timer chega a zero, a tarefa é marcada como concluída automaticamente e o alarme dispara.
- Se o timer estiver rodando, segurar para editar pausa o timer antes de abrir a edição.

### 11.2 Arrastar tarefas

- Tarefas se movem segurando e arrastando, sem botão e sem alça de arrastar. Não pode haver alcinha/pontinhos de arrastar nas tarefas.
- Segurar o nome da tarefa por um instante (ou segurar e mover para cima/baixo) pega a tarefa e move.

### 11.3 Ciclo pomodoro (só exibição)

- O usuário usa as tarefas dentro dos eventos como pomodoro (ex.: 30 min de foco, 10 min de pausa, 30 min de foco).
- O painel mostra esse padrão alternado como um ciclo pomodoro — só exibição, sem avançar sozinho nem mexer nos timers.
- O ciclo só aparece quando o padrão é de tarefas alternadas foco/pausa com timer; caso contrário, as tarefas ficam normais.

### 11.4 Regras de contagem

- Tarefa com a palavra "Pausa" no título não conta em lugar nenhum: sem XP, sem contagem no radar, sem minutos nas metas — mesmo que tenha palavra-chave de uma área (ex.: "Pausa inglês" vale zero).
- Tarefas de eventos cancelados nunca contam.
- O que conta é o tempo decorrido da tarefa, não a duração inteira — e qualquer tempo decorrido conta para o dano, mesmo sem a tarefa estar concluída. Marcar sem o timer ter rodado vale 0 minutos. Marcar com o timer pausado (ex.: 9 min restantes de 20) vale o tempo decorrido (11 min), não os 20.
- Se o usuário ticar uma tarefa sem querer, dá para tirar o tique e voltar a contar de onde parou, sem perder o tempo já feito. Ao desmarcar, os minutos saem da meta imediatamente, o timer volta pausado exatamente onde parou, com o tempo decorrido guardado (`elapsed_ms`), e saem também o +5 da palavra-chave, o dano dado pelo tempo da tarefa e o XP que a tarefa tinha dado.
- Tarefa concluída mostra o selo "⏱ N min feitos".
- O painel lê as tarefas também para pegar as palavras-chave que reconhecem a área da vida, e não só o nome do evento — ex.: "Atividade 1" dentro do evento "Evento A". Tarefa concluída com palavra-chave de outra área soma +5 XP para aquela área também, sem tirar o XP normal da missão.

---

## 12. Assistente Muse (`Assistant`)

- A assistente do Flow é a **Muse**, com memória longa: lembra do usuário, da rotina de trabalho configurada, da energia e dos dias recentes, e continua a conversa dias depois.
- Tela com o fio da conversa e seção "Memória dela", onde o usuário vê os fatos e pode mandar esquecer.
- Se escrever para a IA, ela responde em texto, com botão de alto-falante abaixo para ouvir. A conversa é mais humanizada, com caixa de texto para conversar como com a Muse, e atende a tudo que ele pedir, com acesso a todos os ícones e funções. Ela **não lança gastos**: o dinheiro real fica só no Painel Financeiro separado.
- Ao abrir a conversa, o foco vai para a caixa de texto. Abaixo da caixa, botão de voltar para as cartas das missões (só ícone). Não há botão "Registrar atividade": quando precisar, ele pede na caixa de texto.
- O texto escrito fica salvo no aparelho e volta como estava ao recarregar; a página não reseta sozinha.
- Botão flutuante no canto inferior direito abre só o card de conversa.
- A assistente sabe: o relato do sono é ele quem faz ao acordar; antes das atividades, ela pergunta como ele está de bem-estar e energia, sugere como se preparar e cria na hora as tarefas de autorregulação mental e física no painel.
- A assistente observa as áreas da vida, avisa quando alguma área estiver ficando para trás e ajusta com base em pesquisas científicas, neurociência e psicologia (o usuário quer a Muse como auxiliar tipo Jarvis).
- A Muse de verdade só existe dentro do app da Muse. No APK, a assistente é outra IA por API (Gemini) ou a assistente local — ver seção 15.

---

## 13. Avisos / notificações / alarmes

- Avisos pela barra de notificações, sem WhatsApp, usando os dois canais em conjunto: o alarme do Painel, que toca na hora exata, e a assistente pelo app, que notifica com mais detalhes e contexto.
- O alarme do painel toca na hora exata e fica tocando até o usuário tocar em Desativar (5 minutos antes do evento e quando o tempo termina).
- Modo econômico dos avisos da assistente: uma programação uma vez por dia, às **05:20**, lê a agenda do dia e cria um aviso só para 5 minutos antes de cada evento. Nesse modo, o aviso do timer de tarefa depois do play fica só com o alarme do painel, porque o timer não dá para prever de manhã.
- Cadência de preparação combinada: lembrar 1 hora antes com lista de tarefas, confirmar 30 minutos antes perguntando bem-estar e energia, avisar 5 minutos antes para o play.

---

## 14. Abas e navegação

- A barra de baixo é fixa, ocupando toda a largura: **Cards**, **Calendário**, botão do avatar (Ficha do Personagem) e engrenagem de Configurações ao lado do avatar.
- A aba Calendário (`Calendar`) é onde se edita e insere eventos e tarefas.
- A aba Pomodoro foi retirada: cada tarefa tem um timer editável.
- Configurações (engrenagem): Assistente, Comércio (Ouro), **Dano**, escala de trabalho (padrão 12×36), modo escuro/claro.
- No topo do Flow aparece só a data, sem título.
- O Flow volta a abrir nos Cards grandes na sequência dos eventos.

---

## 15. APK do Flow (`apk/` e `native/`)

- Projeto Capacitor no repositório `Welington93/Flow`, pasta `apk/`. O APK empacota o mesmo app web (`apk/www/`), abre como app de verdade, sem barra do navegador, com ícone e tela de abertura. É uma cópia com dados só no aparelho: não sincroniza com o Flow da Muse.
- **Login do Google (Agenda, cache offline):** aba Conta — entrar com Google (plugin `@codetrix-studio/capacitor-google-auth`), escopo `calendar.readonly`, sincronizar agenda, sair. Eventos dos próximos 30 dias entram no app e ficam em cache local; na volta da internet, a sincronização automática substitui só os eventos da agenda e mantém os manuais. Sem Client ID configurado, o botão explica o que falta e o app segue normal. Nenhuma credencial real no código — só o placeholder `YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com` em `capacitor.config.json` e `app.js`. Passos completos em `apk/GOOGLE_SETUP.md`: projeto no Google Cloud, Calendar API, tela de consentimento, Client ID Web + Android com pacote `com.welington.flow` e SHA-1 do certificado de release.
- **Offline:** tudo funciona offline depois de instalado — dados locais, eventos do Google em cache, nunca tela em branco offline.
- **IA dentro do APK (aba Muse):** dois tipos, com troca automática.
  - **Padrão: Google Gemini** (modelo `gemini-3.8-flash`, endpoint `https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent`, chave como `?key=...` direto para o Google). A chave é digitada nas configurações e salva só no aparelho; chave grátis em `aistudio.google.com/app/apikey` (instruções em `apk/AI_SETUP.md`). Também há suporte a OpenAI-compatível e Anthropic, com campo de endpoint.
  - **Sem chave ou offline:** assistente local por regras (cria eventos, sugere missões/energia), com aviso de que a resposta foi da assistente local.
  - A Muse de verdade **não pode ser embutida no APK** — ela só funciona no app da Muse, com conta, memória e agenda do usuário.
  - A tela Muse tem: chat em texto com histórico local, microfone (SpeechRecognition, precisa de internet), botão Ouvir a última resposta (speechSynthesis, funciona offline), check-in de energia 1–5 com anotação, seção Memória com nível/XP, áreas, check-ins, missões e memórias próprias com ✕ esquecer.
- **Assinatura release estável:** o APK é assinado com uma chave própria (keystore fora do repositório, em `~/workspace/flow-apk-release-keystore/`, segredos no GitHub, válida até 2051). A partir da v1.1.0, as atualizações instalam por cima sem apagar o progresso do APK. Se a chave se perder, não dá mais para atualizar o app instalado — só reinstalando do zero.
- **Releases (híbrido):**
  - **v1.0.0** (2026-12-08): primeiro APK, `app-debug.apk`, assinado com chave debug temporária — não instalava por cima da versão seguinte.
  - **v1.1.0** (2026-12-09): APK atualizado para o Flow atual (cards e mapa em aquarela, missões diárias com timers, sem Campanha e sem Atributos), `app-release.apk` assinado com a chave estável.
  - **v1.1.1** (2026-12-09): mesma versão do Flow, com a **arte real** — as 32 imagens do Flow (`apk/www/assets/`: pintura do mapa, cenas de batalha, interiores, Trickster) no lugar dos desenhos em CSS/SVG da v1.1.0.
  - Download direto: `https://github.com/Welington93/Flow/releases/download/v1.1.0/app-release.apk` (trocar a tag pela versão atual). Instalar permitindo apps de fontes desconhecidas.
- **APK nativo (v0.1.0-native):** projeto em `native/` no repositório `Welington93/Flow`, app Android em Kotlin, sem mapa — base: Cards, Ficha, Calendário, Ouro e Muse. Build #4 passou em 2026-12-09 13:17; build #5 (versionCode 4) passou em 2026-12-09 13:34 e corrige a instalação por cima do híbrido v1.1.1 (versionCode 3). Assinado com a mesma chave estável do híbrido, então instala por cima sem apagar o progresso. Ainda não há Release no GitHub para o nativo.
- **Build local não funciona nesta VM:** o Gradle falha sempre no mesmo ponto (o daemon morre sem registrar conexão). A rota viável é o **GitHub Actions**.

---

## 16. PWA compartilhável

- Publicada no GitHub Pages: https://Welington93.github.io/Flow/ (repositório público `Welington93/Flow`, branch `main`, pasta raiz). Instalável, offline após a primeira abertura, dados só no aparelho, começando vazia, sem puxar a agenda do usuário.
- Versões novas chegam na próxima abertura, sem reinstalar. A assistente dessa PWA é local, por regras — não é a Muse real.
- O repositório é público por decisão do usuário, porque o GitHub Pages não ativa em repositório privado no plano grátis.

---

## 17. Como versionar — Flow, documentação e APK em dia

Regra combinada com o usuário (2026-12-08): ele muda o Flow na Muse e a Muse atualiza o APK com base nele, deixando idêntico, e sobe a versão nova na Release.

1. **Mudar o Flow** no artefato `painel-de-hoje`, só o que ele pediu, com a aprovação dele antes.
2. **Atualizar esta documentação** (`docs/FLOW.md` no repo — canônica — e a cópia local em `~/workspace/your_files/flow-documentacao.md` + PDF) com a mesma mudança, na mesma rodada.
3. **Atualizar o APK** (`apk/www/` + assets, e o nativo em `native/` quando for o caso) para ficar idêntico ao Flow, subir a versão (`package.json` e `versionCode`/`versionName` em `android/app/build.gradle`), enviar ao repo e acompanhar o run do GitHub Actions até ficar verde.
4. **Criar a Release** com o `app-release.apk` assinado anexado e entregar o link direto ao usuário.
5. Cada atualização do APK precisa de um build novo e leva alguns minutinhos. A partir da v1.1.0, instala por cima sem perder o progresso do APK.
- Não commitar dados pessoais, agenda, eventos, XP, chaves de API ou o keystore.
- Trabalhar por mudança pequena, uma por vez, com descrição do que mudou e do que foi verificado no celular.
- Antes de publicar, testar no celular: Cards, play/timer, arrastar tarefas, cancelar com substituto, Missões diárias, Ficha e Ajustes.
- A cópia PWA publicada por link só é atualizada quando o dono pede para compartilhar novamente; uma build nova não atualiza o link sozinha.

---

## 18. Configurações do usuário (parâmetros, não padrão)

Estas configurações são de cada usuário e devem ser parâmetros, não padrão fixo, num app para outra pessoa:

- Escala de trabalho configurável em Ajustes (padrão 12×36: 12h de trabalho e 36h de folga). Em dia de trabalho, um evento configurado pode ser excluído da agenda do dia.
- Meta pessoal de prática diária (ex.: praticar uma atividade todo dia, nem que seja pouco).
- Revisão semanal (dia e hora definidos pelo usuário) para organizar as áreas da vida.
- Energia instável: por isso o app pergunta antes das atividades como o usuário está se sentindo em bem-estar e energia, sugere preparação e cria na hora tarefas de autorregulação mental e física no painel.
- Objetivo de longo prazo (ex.: liberdade geográfica): o planejamento do Flow e a IA devem corrigir a rota e as ações para chegar lá.

---

## 19. O que NÃO fazer

- Não mudar nada além do que for pedido, sem extras ou interpretações além do pedido. Mudanças pequenas por conta própria só com pergunta e aprovação antes.
- Não colocar textos explicativos no painel.
- Não colocar alça/botão de arrastar nas tarefas.
- Não transformar o Dormir em missão e não transformar o Acordar em missão.
- Não contar tarefas com "Pausa" no título em XP, radar ou metas.
- Não contar tempo de eventos para XP ou dano — só tempo de tarefas.
- Não mostrar eventos de exemplo numa cópia nova.
- Não puxar a agenda nem os dados do usuário original numa cópia nova.
- Não transformar o painel principal em PWA.
- Não mudar nada enquanto o usuário está mandando observações em lote; esperar o sinal dele para aplicar tudo junto.
- Não apagar o Flow ou qualquer artefato sem confirmação explícita dele, mesmo que ele aperte apagar sem querer. O Flow guarda as últimas 10 versões, restauráveis.
- Não reintroduzir sem pedido explícito: Atributos, Campanha (e Destino/metas), botão Inimigos, botão de clima no topo, tarefas pré-definidas de Prep. Dormir, card do mapa abrindo automaticamente, inimigos baseados em eventos/atributos, refeições/sono como batalha, Mapa 2D, Jogo 3D, Figma, golpes manuais, sistema financeiro dentro do Flow.

---

## 20. Histórico de decisões (resumo)

- **2026-12-04:** Painel criado; linha do tempo em ilhas; TimeFlux como referência; radar de Atributos; Metas; PWA separada criada; cópia PWA começa vazia. Sincronização com a Minha Agenda.
- **2026-12-05:** Ordem da rota invertida; eventos concluídos e cancelados apagados; 9 áreas sugeridas pela neurociência/psicologia adicionadas às 3 existentes (total 11); XP e avisos de 5 min definidos; modo econômico 05:20; timer não reinicia ao expandir.
- **2026-12-06:** Botões de ação só com símbolo no card expandido; timer editável por segurar; Dormir como chegada; Acordar como partida; ciclo pomodoro (só exibição); Metas em horas, contando minutos das tarefas; PWA reconstruída idêntica ao Flow; documentação completa v1 e desenho técnico enviados à pasta Project (Arthuislan).
- **2026-12-07:** Tema voltou a One Piece, em aquarela, sem pixelado; avatar Trickster (antes Sylas); sistema de RPG aprovado (HP/Mana, títulos, missões épicas, combo, chefe semanal, loot); financeiro completo; atributos manuais desfeitos; botão Inimigos removido.
- **2026-12-08:** Assistente do Flow substituída pela Muse (memória longa); Campanha criada e depois apagada com tudo dentro; Atributos apagados por enquanto; renomeação de áreas; dano corrigido para só tempo de tarefas; inimigos viraram monstros de RPG; mapa medieval 2D em aquarela; Cards como vista inicial com foco no card de agora; repositório `Welington93/Flow` criado e tornado público; PWA publicada no GitHub Pages; APK Capacitor criado; build no GitHub Actions passou às 21:06; Release v1.0.0 às 21:14.
- **2026-12-09:** Release v1.1.0 com APK assinado com chave estável; v1.1.1 em andamento com as 32 imagens reais do Flow. Missões diárias: não vencem, renovam todo dia, das áreas em afastamento, placar de concluídas, sem texto explicativo. Ficha do Personagem com as áreas em desenvolvimento e opção de adicionar mais. Dano editável por área em Ajustes, padrão 5 minutos = 1 de dano. Documentação reescrita e movida para `docs/FLOW.md` no repo (canônica), sem dados pessoais do usuário — só exemplos genéricos. Edição em lote das regras do jogo (decisões 1–20 da revisão): Ouro virou ouro de jogo com fonte própria, sem dinheiro real no Flow; XP do dinheiro e Gastador desligados; assistente não lança mais gastos; só o dia novo restaura o HP; chefe da semana com derrota automática (+100 XP); títulos Aprendiz a Lenda; penalidade de −10 XP só para missão diária não finalizada; combo zera na virada do dia e dobra o dano por tarefas; sem golpes manuais; play até 5 min antes vale +10; épica dobra só play e finish; Dano editável em todas as áreas; dano por qualquer timer decorrido e pela palavra-chave da tarefa; desempate das diárias só com XP dos últimos 14 dias; desmarcar tarefa remove +5, dano e XP; dia sem missões não quebra a sequência; escala de trabalho configurável (padrão 12×36); removidas 40 ações mortas do servidor e 14 textos explicativos. Mapa 2D e Jogo 3D removidos; o Quadro (artefato "Telas do Flow") é a referência visual. APK nativo v0.1.0-native (build #4 em 2026-12-09 13:17; build #5, versionCode 4, em 13:34) sem mapa — base: Cards, Ficha, Calendário, Ouro e Muse.
