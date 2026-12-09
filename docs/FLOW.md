# Flow — Documentação completa

Documentação do app Flow (Painel de Hoje), com toda a lógica, para trabalho conjunto no GitHub e no APK.
Versão da documentação: **2026-12-09**. App principal: `painel-de-hoje` (Flow). Cópia PWA separada: publicada em https://Welington93.github.io/Flow/. APK: repositório `Welington93/Flow`, pasta `apk/`.

> Esta documentação descreve o comportamento atual do Flow. Um app novo de outra pessoa começa vazio: sem eventos, sem tarefas, sem XP, sem áreas. Nenhum dado pessoal do usuário original faz parte do app.
>
> Nomes técnicos em inglês: os itens do Flow são nomeados em inglês neste documento (entre crases), com os nomes que os programadores usam, para a IA localizar cada item na tela com precisão. O texto do app para o usuário continua em português.

---

## 1. Visão geral

O Flow transforma a agenda do dia numa rota jogável, tema One Piece, estilo Pixel Realm, em aquarela, sem pixelado. O herói é o **Trickster, O Sábio** — jovem, óculos redondo de armação um pouco mais grossa, manto verde com runas, cajado de madeira. O herói tem história própria, separada da história do usuário: os Contrários racharam o Coração do Reino e o Trickster viaja sozinho para juntar os pedaços. O usuário não é o herói: é o **comandante** — cada ação no painel (dar play, fazer uma tarefa, concluir uma missão) é um comando de jogo, como apertar botões para comandar o herói.

- A vista inicial é **Cards** (`Cards`): um card grande por evento, em ordem de horário, com nome, horário, status, timer ao vivo, play e tarefas, cada um com o desenho em aquarela da batalha do Trickster contra o inimigo da missão.
- O **Mapa** (`Map`) fica atrás do botão Mapa, ao lado de Cards no topo. A escolha entre Cards e Mapa fica salva no aparelho.
- Ao abrir, a sequência de Cards rola sozinha até o **card de agora** (missão acontecendo no momento, ou ao vivo, próxima ou última do dia, nessa ordem) — só foco visual, sem abrir detalhes nem batalha.
- Sem textos explicativos no app: só o essencial. O usuário clica e descobre o que cada coisa faz.
- O painel atualiza sozinho de manhã, sem precisar instalar nada.

### Artefatos

| Artefato | Tipo | Uso |
|---|---|---|
| Flow (`painel-de-hoje`) | App fullstack (TypeScript, React, servidor com banco), com sincronização com o Google Agenda | Painel principal do usuário |
| PWA (`painel-de-hoje-pwa` / site publicado) | App estático, offline, dados no aparelho | Cópia idêntica ao Flow, para compartilhar por link. Começa vazia, sem puxar agenda nem eventos de ninguém |
| APK (`apk/` no repo `Welington93/Flow`) | Capacitor, build no GitHub Actions | Mesmo app empacotado como aplicativo Android, com login do Google, offline e IA por API (Gemini) |

O painel principal NÃO deve ser transformado em PWA. A cópia PWA é separada e idêntica em lógica e estética.

---

## 2. Fonte dos eventos — Google Agenda

- Ler só o calendário principal do usuário, a **"Minha Agenda"** no Google Agenda. Ignorar todos os outros calendários, mesmo que apareçam desativados na visualização (inclusive o da sobrinha).
- Sincronização nos dois sentidos: o painel lê a agenda e também escreve nela (criar, editar e cancelar eventos no painel reflete no Google Agenda). A escrita foi implementada em 2026-12-04, mas **não pôde ser confirmada na checagem** — depende do teste do usuário criando ou editando um evento no painel.
- Se o usuário apagar um evento direto no Google Agenda, ele deve desaparecer por completo do painel, sem deixar rastros na rota, no Calendário, no ramal do cancelado, em sessão, tarefas ou XP.
- O clima vem sempre da localização atual do usuário (fonte atual: Open-Meteo), não de uma cidade fixa. O dado do tempo continua por dentro só para chover no mapa quando chove de verdade — não há botão de clima no topo.
- Escala de trabalho do usuário: **12x36** (12h de trabalho, 36h de folga, trabalho das 06h às 18h). Em dia de trabalho, excluir o evento `Bible` da agenda.

### Limites conhecidos das cópias

- A cópia PWA compartilhável não puxa o Google Agenda: usa agenda local (criar, editar e cancelar eventos dentro do painel, dados salvos no aparelho, começando vazia). A assistente dela é local, por regras — não é a Muse de verdade.
- O APK lê a agenda com login do Google (ver seção 16); sem as credenciais configuradas, ele usa a agenda local em cache.

---

## 3. Arquitetura

### Flow (fullstack)

- Cliente: React 19 + TypeScript, Tailwind CSS, TanStack Query (`client/src/App.tsx`, `client/src/RealmMap2D.tsx`, `client/src/assets/`).
- Servidor: Bun, ações tipadas com Zod (`server/src/actions.ts`), banco SQLite via Drizzle ORM (`server/src/schema.ts`, `app.db`).
- Ações de leitura e escrita: `getToday`, `controlSession`, `setTaskDone`, `setTaskTimerRun`, `loadGoals`, `loadTaskMinutesByArea`, `ensureDevelopingAreas`, entre outras.
- Sessões de evento guardam play/pausa, tempo feito e XP concedido. Cache por dia/mês para atribuir tarefas a datas e áreas.
- Arte em aquarela gerada e guardada em `client/src/assets/`: `realm-map-top.webp` (pintura do reino, fundo do mapa), `biome-*.webp` (biomas das terras), `scene-*.webp` (cenas de batalha dos cards), `interior-*.webp` (interiores dos estabelecimentos), `avatar-trickster.webp`, `trickster-iso.webp` / `trickster-iso-walk.webp` (herói no mapa).

### PWA (estático)

- Arquivos em `~/workspace/flow-pwa/`: `index.html`, `app.js`, `styles.css`, `manifest.webmanifest`, `sw.js`, `icons/`.
- Service worker na raiz, junto do `index.html`, para controlar o app inteiro e garantir o uso offline.
- Dados salvos no aparelho (localStorage/IndexedDB, conforme a build), reabrindo como ficou.
- A versão do service worker é elevada a cada publicação para forçar a atualização do shell. Quem já instalou a versão antiga precisa fechar e reabrir uma vez para trocar.

### APK (Capacitor)

- Projeto em `apk/` no repositório `Welington93/Flow`: `www/` (o app web), `android/` (projeto Android), `capacitor.config.json`, `package.json`, `AI_SETUP.md`, `GOOGLE_SETUP.md`, `scripts/generate-icons.py`.
- Build no GitHub Actions (`.github/workflows/build-apk.yml`): Node 24, Java 21, `npm install --legacy-peer-deps`, `npx cap sync android`, `gradle assembleRelease`, artefato `flow-release-apk`.
- Ver seção 16 para assinatura, releases e instalação.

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
- Título com "Pausa" tem tratamento especial — ver seção 12.4.

### Área (`areas`)

- `id`, `name`, `keywords`: palavras-chave que reconhecem a área pelo nome do evento e pelo conteúdo das tarefas
- `color`
- O nome do evento sozinho deve bastar para definir o tipo de atividade e a habilidade (Movimento, Intelectual etc.).
- Áreas em desenvolvimento (ver seção 8) são marcadas no servidor e entram no reconhecimento da agenda e na escolha das missões diárias.

### Inimigo (`Enemy`)

- `area`, `name` (monstro do bestiário do reino), `max_hp`, `hp_left`, `xp_reward`, `level` (1 a 5), `damage_minutes`, `damage_amount`
- Um inimigo por área, por dia. Vencer o mesmo nível em 2 dias destrava o próximo nível.

### Sessão e XP

- Sessão por evento: `play_at`, `paused`, `elapsed`, `done`, `xp_awarded`
- XP por área, XP total, nível (1 nível = 100 XP), sequência de dias completos.

### Regra de dano (`damage_rules`)

- Por área: `damage_minutes` (quantos minutos de tarefa) valem `damage_amount` de dano. Padrão de cada área: **5 minutos = 1 de dano**. Editável em Ajustes — ver seção 9.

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

## 6. Mapa em aquarela (`Map`, `RealmMap2D`)

- Mapa medieval 2D em aquarela, no traço do Trickster: pintura do reino com Vila, Floresta, Deserto, Cidade murada, Montanhas e o Coração no pico, estrada ligando as cinco terras. Fundo: `realm-map-top.webp`.
- Cada ponto de evento é um lugar com o tema do desafio, definido só pelo nome do evento (ex.: estudar na Biblioteca, oração na Capela, treino na Arena, trabalho na Oficina). Cada evento tem seu próprio estabelecimento; evento sem lugar fica no Acampamento da Estrada.
- A câmera segue o Trickster durante as caminhadas, mantendo ele no centro no zoom atual; arrastar ou pinçar devolve a câmera para o usuário até a próxima caminhada.
- O zoom reduz até o mapa inteiro caber na tela (botão −, pinça ou roda do mouse; % volta a 100% no herói), e o movimento é livre na vertical e na horizontal em qualquer zoom.
- O card do ponto só aparece quando o usuário **clica** no ponto, nunca sozinho. A chegada da caminhada não abre card. Os botões Anterior/Próximo embaixo do mapa só caminham pelos eventos na sequência da agenda, sem selecionar nem abrir card. Trocar de dia fecha qualquer card aberto.
- Botão **Entrar** no card da missão abre o interior do lugar em tela cheia (Biblioteca, Capela, Arena, Oficina, Taverna, Mercado, Casa, Tesouro, Jardim), com o Trickster dentro e botões para abrir o card da missão ou sair.
- No modo escuro, as palavras sobre o mapa têm tinta escura fixa sobre fundo pergaminho fixo, legíveis nos dois modos.
- A altura do mapa desconta a barra de abas fixa, para não cortar embaixo.
- O mapa não flutua acima das nuvens: é o reino mesmo, com luz pelo relógio real, noite escurecendo e janelas acendendo, fumaça, pássaros, sombras de nuvens e chuva real virando chuva no reino.
- A Ficha do Personagem não tem mapa. O mapa 3D/isométrico foi removido.

---

## 7. Missões diárias (`DailyMissions`)

- As Missões diárias ficam atrás de **um botão** ("Missões diárias") no topo dos Cards, que abre e fecha a lista. Dentro de cada missão há o bloco de tarefas com os **mesmos timers dos cards de eventos**, para lutar sem sair da missão.
- **Não passam para o dia seguinte: elas se renovam.** A missão de hoje só vale hoje. No dia seguinte surgem missões novas. Elas **não vencem** — o termo "vencidas" não aparece em lugar nenhum. O placar mostra só as concluídas de hoje (ex.: "0/3 concluídas"). Não há texto explicativo no botão.
- São missões das **áreas das quais o usuário está se afastando**, para ele ficar equilibrado. A escolha lê os minutos de tarefas dos **14 dias anteriores** ao dia (o dia em si nunca conta, para o que ele faz hoje não trocar as missões no meio do dia) e ordena as áreas por negligência: mais tempo sem um único minuto de tarefa primeiro, depois menos minutos na janela, depois menos XP ganho na área. A escolha é estável durante o dia inteiro e se renova no dia seguinte. São no máximo **3 missões** por dia.
- O inimigo de uma missão diária não finalizada **não ataca e não tira XP** (correção de 2026-12-09: a regra antiga de −10 XP foi removida). A missão não feita só termina com o dia.
- Dentro da missão, o sistema é de tarefas, não de botões de dano: o dano vem dos minutos das tarefas, e a missão se conclui sozinha quando os minutos cobrem o HP do inimigo. As tarefas dos eventos da área contam também. Batalhas de cards de eventos mantêm os botões de dano.
- Refeições (café da manhã, lanche, almoço, janta) e sono **não são batalhas**: são momentos de recuperar energia. Concluir devolve +20 HP e +10 mana. Preparar a refeição continua sendo batalha. A área Sono nunca vira Missão diária. O relato de como foi o sono é feito pelo usuário ao acordar, na conversa com a assistente.

---

## 8. Ficha do Personagem (`CharacterSheet`)

- O botão do avatar (Trickster) na barra de baixo abre só a Ficha do Personagem: desenho do Trickster, nível, Poder, sequência, Ouro, chefe da semana, história, HP e mana. Sem mapa na ficha.
- **Áreas que ele está desenvolvendo** (pedido de 2026-12-09), cada uma com suas atividades, seu XP e quantas vezes foi feita, e opção de **adicionar mais áreas** (nome + atividades):
  - **Físico** — Capoeira, Calistenia
  - **Estudo** — Inglês
  - **Espiritual** — Bíblia, Oração
- As áreas adicionadas entram na mesma lista, no reconhecimento da agenda e na escolha das missões diárias. As outras áreas da vida (Movimento, Trabalho, Social etc.) não aparecem nesta seção.
- A aba Atributos foi apagada por enquanto (2026-12-08): sumiram a aba e a lista; os dados de XP por área continuam gravados, só perderam a tela. Os atributos manuais (Inteligência, Sabedoria, Força, Carisma, Liderança, Ordem) foram desfeitos em 2026-12-07 por ordem do usuário — só vale o que a IA está criando.
- O botão **Campanha** foi apagado com tudo dentro dele (campanhas, Destino e metas) em 2026-12-08. Os dados continuam gravados no servidor, só perderam as telas. A meta pessoal "Inglês todo dia" continua como objetivo pessoal separado.

---

## 9. Dano editável (`DamageSettings`, em Ajustes)

- Em **Ajustes** (engrenagem ao lado do avatar, na barra de baixo) há a tela **Dano**: uma linha por área, com dois números editáveis — quantos minutos de tarefa valem quanto de dano naquela área.
- **Padrão de cada área: 5 minutos = 1 de dano.** Área nova nasce com esse padrão.
- O dano editado passa a valer na hora, nos cards e nas missões diárias. O XP não muda — só o dano.
- Regra fixa: **só o tempo das tarefas conta para XP e dano; o tempo do evento (play) nunca conta para nada.** Missão longa com XP dobrado é medida pela soma dos timers das tarefas chegando a 2h (não pela duração do evento). "Pausa" não conta.

---

## 10. Sistema de XP e RPG

- Play no horário: **+10 XP**. Concluir o evento: **+20 XP**. Completar todos os eventos do dia: **+30 XP e +1 dia de sequência**. Nível a cada **100 XP**. XP por área da vida.
- Aviso 5 minutos antes do início de um evento, para dar o play e ganhar os 10 XP. Tolerância de atraso para o play no horário é de 5 minutos. Se atrasar mais de 5 minutos, ainda pode dar o play, mas só ganha o XP do término (+20), não os +10.
- Missão épica (dia de trabalho na escala 12x36, soma dos timers das tarefas chegando a 2h, ou título difícil) paga **XP dobrado**.
- Combo ×2 após 3 plays no horário seguidos: os golpes viram GOLPE ESPECIAL, com dano dobrado. Um play atrasado quebra o combo.
- Energia como HP e Mana: sono recupera HP; pausa e oração recuperam Mana; missões gastam energia. Botão **Descansar** (+25 HP, +25 mana) e aviso de energia baixa.
- Títulos do Capitão, de Grumete a Yonkou, conforme o nível. Cada terra da jornada tem um guardião maior barrando o caminho.
- Revisão semanal de **sábado às 19h** como chefe da semana, valendo **+100 XP**.
- Loot visual: barco dourado com 7 dias de sequência, roupa dourada com 14, ilhas douradas com 30.
- Inimigos de RPG de verdade (bestiário do reino: Slime, Goblin, Esqueleto, Orc, Golem, Harpia, Troll, Aranha Gigante etc.), nunca baseados no nome do evento ou no atributo. Cada inimigo tem HP, XP de recompensa e visual próprio, crescendo com o nível (níveis 1 a 5; vencer o mesmo nível em 2 dias destrava o próximo). Os inimigos voltam todo dia; área nova ganha inimigo na hora.
- Dano só pelo tempo de tarefas — ver seção 9.

---

## 11. Financeiro e Ouro (`Gold`)

- Sistema financeiro completo: categorias por lançamento, contas fixas/recorrentes, orçamento mensal por categoria, relatório mensal com gráfico, metas de economia, dívidas e parcelas.
- Lançamentos reais de entrada e saída formam o saldo, que vira o **Ouro** do RPG. Dentro da categoria Mercado, os itens da lista de compras ficam separados, para o fechamento do mês usar os itens.
- Regras de XP do dinheiro:
  - Entrada: **+10 XP**
  - Saída dentro do orçamento: **+10 XP**
  - Saída fora do orçamento: **+5 XP** e acorda o Gastador, que tira **−5 HP** do Capitão por ataque no dia
  - Compra: **+15 XP**
  - Fechar o mês dentro do orçamento e economizando derrota o chefe financeiro: **+100 XP**
- A casa (Minha Casa) foi removida do Flow em 2026-12-07; a tela Ouro e o financeiro continuam.
- A conversa com a assistente pode lançar um gasto ou despesa.

---

## 12. Tarefas dentro dos eventos

### 12.1 Timer (`EventTasks`)

- Cada tarefa tem um timer editável.
- Para editar o tempo do timer de uma tarefa, é clicar e segurar no timer (ex.: 25 min), que abre a edição. O toque simples continua como está (play/pausa). O gesto de segurar é de 500 ms no Flow.
- Depois de editar o timer e confirmar em OK, o play deve funcionar no primeiro clique, sem precisar clicar duas vezes.
- Quando o timer chega a zero, a tarefa é marcada como concluída automaticamente e o alarme dispara.
- Se o timer estiver rodando, segurar para editar pausa o timer antes de abrir a edição.

### 12.2 Arrastar tarefas

- Tarefas se movem segurando e arrastando, sem botão e sem alça de arrastar. Não pode haver alcinha/pontinhos de arrastar nas tarefas.
- Segurar o nome da tarefa por um instante (ou segurar e mover para cima/baixo) pega a tarefa e move.

### 12.3 Ciclo pomodoro (só exibição)

- O usuário usa as tarefas dentro dos eventos como pomodoro (ex.: 30 min de foco, 10 min de pausa, 30 min de foco).
- O painel mostra esse padrão alternado como um ciclo pomodoro — só exibição, sem avançar sozinho nem mexer nos timers.
- O ciclo só aparece quando o padrão é de tarefas alternadas foco/pausa com timer; caso contrário, as tarefas ficam normais.

### 12.4 Regras de contagem

- Tarefa com a palavra "Pausa" no título não conta em lugar nenhum: sem XP, sem contagem no radar, sem minutos nas metas — mesmo que tenha palavra-chave de uma área (ex.: "Pausa inglês" vale zero).
- Tarefas de eventos cancelados nunca contam.
- O que conta é a tarefa marcada como concluída — mas só o tempo decorrido, não a duração inteira. Marcar sem o timer ter rodado vale 0 minutos. Marcar com o timer pausado (ex.: 9 min restantes de 20) vale o tempo decorrido (11 min), não os 20.
- Se o usuário ticar uma tarefa sem querer, dá para tirar o tique e voltar a contar de onde parou, sem perder o tempo já feito. Ao desmarcar, os minutos saem da meta imediatamente, o timer volta pausado exatamente onde parou, com o tempo decorrido guardado (`elapsed_ms`), e o XP da área da tarefa é removido.
- Tarefa concluída mostra o selo "⏱ N min feitos".
- O painel lê as tarefas também para pegar as palavras-chave que reconhecem a área da vida, e não só o nome do evento — ex.: "Oração" dentro do evento "Bíblia". Tarefa concluída com palavra-chave de outra área soma +5 XP para aquela área também, sem tirar o XP normal da missão.

---

## 13. Assistente Muse (`Assistant`)

- A assistente do Flow é a **Muse**, com memória longa: lembra do usuário, do destino, da escala 12x36, da energia e dos dias recentes, e continua a conversa dias depois.
- Tela com o fio da conversa e seção "Memória dela", onde o usuário vê os fatos e pode mandar esquecer.
- Se escrever para a IA, ela responde em texto, com botão de alto-falante abaixo para ouvir. A conversa é mais humanizada, com caixa de texto para conversar como com a Muse, e atende a tudo que ele pedir, com acesso a todos os ícones e funções — se pedir para lançar um gasto ou despesa, ela faz.
- Ao abrir a conversa, o foco vai para a caixa de texto. Abaixo da caixa, botão de voltar ao mapa (só ícone). Não há botão "Registrar atividade": quando precisar, ele pede na caixa de texto.
- O texto escrito fica salvo no aparelho e volta como estava ao recarregar; a página não reseta sozinha.
- Botão flutuante no canto inferior direito abre só o card de conversa.
- A assistente sabe: o relato do sono é ele quem faz ao acordar; antes das atividades, ela pergunta como ele está de bem-estar e energia, sugere como se preparar e cria na hora as tarefas de autorregulação mental e física no painel.
- A assistente observa as áreas da vida, avisa quando alguma área estiver ficando para trás e ajusta com base em pesquisas científicas, neurociência e psicologia (o usuário quer a Muse como auxiliar tipo Jarvis).
- A Muse de verdade só existe dentro do app da Muse. No APK, a assistente é outra IA por API (Gemini) ou a assistente local — ver seção 16.

---

## 14. Avisos / notificações / alarmes

- Avisos pela barra de notificações, sem WhatsApp, usando os dois canais em conjunto: o alarme do Painel, que toca na hora exata, e a assistente pelo app, que notifica com mais detalhes e contexto.
- O alarme do painel toca na hora exata e fica tocando até o usuário tocar em Desativar (5 minutos antes do evento e quando o tempo termina).
- Modo econômico dos avisos da assistente: uma programação uma vez por dia, às **05:20**, lê a agenda do dia e cria um aviso só para 5 minutos antes de cada evento. Nesse modo, o aviso do timer de tarefa depois do play fica só com o alarme do painel, porque o timer não dá para prever de manhã.
- Cadência de preparação combinada: lembrar 1 hora antes com lista de tarefas, confirmar 30 minutos antes perguntando bem-estar e energia, avisar 5 minutos antes para o play.

---

## 15. Abas e navegação

- A barra de baixo é fixa, ocupando toda a largura: **Cards**, **Calendário**, botão do avatar (Ficha do Personagem) e engrenagem de Configurações ao lado do avatar.
- A aba Calendário (`Calendar`) é onde se edita e insere eventos e tarefas.
- A aba Pomodoro foi retirada: cada tarefa tem um timer editável.
- Configurações (engrenagem): Assistente, Comércio (Ouro), **Dano**, modo escuro/claro.
- No topo do Flow aparece só a data, sem título.
- O Flow volta a abrir nos Cards grandes na sequência dos eventos; a escolha entre Cards e Mapa fica salva no aparelho.

---

## 16. APK do Flow (`apk/`)

- Projeto Capacitor no repositório `Welington93/Flow`, pasta `apk/`. O APK empacota o mesmo app web (`apk/www/`), abre como app de verdade, sem barra do navegador, com ícone e tela de abertura. É uma cópia com dados só no aparelho: não sincroniza com o Flow da Muse.
- **Login do Google (Agenda, cache offline):** aba Conta — entrar com Google (plugin `@codetrix-studio/capacitor-google-auth`), escopo `calendar.readonly`, sincronizar agenda, sair. Eventos dos próximos 30 dias entram no mapa e ficam em cache local; na volta da internet, a sincronização automática substitui só os eventos da agenda e mantém os manuais. Sem Client ID configurado, o botão explica o que falta e o app segue normal. Nenhuma credencial real no código — só o placeholder `YOUR_GOOGLE_OAUTH_CLIENT_ID.apps.googleusercontent.com` em `capacitor.config.json` e `app.js`. Passos completos em `apk/GOOGLE_SETUP.md`: projeto no Google Cloud, Calendar API, tela de consentimento, Client ID Web + Android com pacote `com.welington.flow` e SHA-1 do certificado de release.
- **Offline:** tudo funciona offline depois de instalado — dados locais, eventos do Google em cache, nunca tela em branco offline.
- **IA dentro do APK (aba Muse):** dois tipos, com troca automática.
  - **Padrão: Google Gemini** (modelo `gemini-3.8-flash`, endpoint `https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent`, chave como `?key=...` direto para o Google). A chave é digitada nas configurações e salva só no aparelho; chave grátis em `aistudio.google.com/app/apikey` (instruções em `apk/AI_SETUP.md`). Também há suporte a OpenAI-compatível e Anthropic, com campo de endpoint.
  - **Sem chave ou offline:** assistente local por regras (cria eventos, lança gastos por comando, sugere missões/energia), com aviso de que a resposta foi da assistente local.
  - A Muse de verdade **não pode ser embutida no APK** — ela só funciona no app da Muse, com conta, memória e agenda do usuário.
  - A tela Muse tem: chat em texto com histórico local, microfone (SpeechRecognition, precisa de internet), botão Ouvir a última resposta (speechSynthesis, funciona offline), check-in de energia 1–5 com anotação, seção Memória com destino, nível/XP, áreas, check-ins, missões e memórias próprias com ✕ esquecer.
- **Assinatura release estável:** o APK é assinado com uma chave própria (keystore fora do repositório, em `~/workspace/flow-apk-release-keystore/`, segredos no GitHub, válida até 2051). A partir da v1.1.0, as atualizações instalam por cima sem apagar o progresso do APK. Se a chave se perder, não dá mais para atualizar o app instalado — só reinstalando do zero.
- **Releases:**
  - **v1.0.0** (2026-12-08): primeiro APK, `app-debug.apk`, assinado com chave debug temporária — não instalava por cima da versão seguinte.
  - **v1.1.0** (2026-12-09): APK atualizado para o Flow atual (cards e mapa em aquarela, missões diárias com timers, sem Campanha e sem Atributos), `app-release.apk` assinado com a chave estável.
  - **v1.1.1** (em andamento, 2026-12-09): mesma versão do Flow, com a **arte real** — as 32 imagens do Flow (`apk/www/assets/`: pintura do mapa, cenas de batalha, interiores, Trickster) no lugar dos desenhos em CSS/SVG da v1.1.0.
  - Download direto: `https://github.com/Welington93/Flow/releases/download/v1.1.0/app-release.apk` (trocar a tag pela versão atual). Instalar permitindo apps de fontes desconhecidas.
- **Build local não funciona nesta VM:** o Gradle falha sempre no mesmo ponto (o daemon morre sem registrar conexão). A rota viável é o **GitHub Actions**.

---

## 17. PWA compartilhável

- Publicada no GitHub Pages: https://Welington93.github.io/Flow/ (repositório público `Welington93/Flow`, branch `main`, pasta raiz). Instalável, offline após a primeira abertura, dados só no aparelho, começando vazia, sem puxar a agenda do usuário.
- Versões novas chegam na próxima abertura, sem reinstalar. A assistente dessa PWA é local, por regras — não é a Muse real.
- O repositório é público por decisão do usuário, porque o GitHub Pages não ativa em repositório privado no plano grátis.

---

## 18. Como versionar — Flow, documentação e APK em dia

Regra combinada com o usuário (2026-12-08): ele muda o Flow na Muse e a Muse atualiza o APK com base nele, deixando idêntico, e sobe a versão nova na Release.

1. **Mudar o Flow** no artefato `painel-de-hoje`, só o que ele pediu, com a aprovação dele antes.
2. **Atualizar esta documentação** (`docs/FLOW.md` no repo — canônica — e a cópia local em `~/workspace/your_files/flow-documentacao.md` + PDF) com a mesma mudança, na mesma rodada.
3. **Atualizar o APK** (`apk/www/` + assets) para ficar idêntico ao Flow, subir a versão (`package.json` e `versionCode`/`versionName` em `android/app/build.gradle`), enviar ao repo e acompanhar o run do GitHub Actions até ficar verde.
4. **Criar a Release** com o `app-release.apk` assinado anexado e entregar o link direto ao usuário.
5. Cada atualização do APK precisa de um build novo e leva alguns minutinhos. A partir da v1.1.0, instala por cima sem perder o progresso do APK.
- Não commitar dados pessoais, agenda, eventos, XP, chaves de API ou o keystore.
- Trabalhar por mudança pequena, uma por vez, com descrição do que mudou e do que foi verificado no celular.
- Antes de publicar, testar no celular: Cards, play/timer, arrastar tarefas, cancelar com substituto, Missões diárias, Ficha e Ajustes.
- A cópia PWA publicada por link só é atualizada quando o dono pede para compartilhar novamente; uma build nova não atualiza o link sozinha.

---

## 19. Regras do usuário (não copiar como padrão)

Estas regras são específicas do usuário original e devem ser parâmetros, não padrão fixo, num app para outra pessoa:

- Escala de trabalho 12x36 (12h de trabalho, 36h de folga, trabalho das 06h às 18h). Em dia de trabalho, excluir o evento Bible da agenda.
- Meta pessoal "Inglês todo dia": praticar inglês todo dia, nem que seja pouco.
- Revisão semanal aos sábados às 19h (America/Campo_Grande) para organizar as áreas da vida.
- Insuficiência adrenal: energia muito instável. Por isso o app pergunta antes das atividades como o usuário está se sentindo em bem-estar e energia, sugere preparação e cria na hora tarefas de autorregulação mental e física no painel.
- Objetivo de longo prazo: ter liberdade geográfica quando ficar velho; para isso, ganhar dinheiro pela internet e ganhar em dólar. O planejamento do Flow e a IA devem corrigir a rota e as ações para chegar lá.
- Mora em Três Lagoas, Mato Grosso do Sul. O clima do painel pega da localização atual dele.

---

## 20. O que NÃO fazer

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
- Não reintroduzir sem pedido explícito: Atributos, Campanha (e Destino/metas), botão Inimigos, botão de clima no topo, tarefas pré-definidas de Prep. Dormir, card do mapa abrindo automaticamente, inimigos baseados em eventos/atributos, refeições/sono como batalha.

---

## 21. Histórico de decisões (resumo)

- **2026-12-04:** Painel criado; linha do tempo em ilhas; TimeFlux como referência; radar de Atributos; Metas; PWA separada criada; cópia PWA começa vazia. Sincronização com a Minha Agenda.
- **2026-12-05:** Ordem da rota invertida; eventos concluídos e cancelados apagados; 9 áreas sugeridas pela neurociência/psicologia adicionadas às 3 existentes (total 11); XP e avisos de 5 min definidos; modo econômico 05:20; timer não reinicia ao expandir.
- **2026-12-06:** Botões de ação só com símbolo no card expandido; timer editável por segurar; Dormir como chegada; Acordar como partida; ciclo pomodoro (só exibição); Metas em horas, contando minutos das tarefas; PWA reconstruída idêntica ao Flow; documentação completa v1 e desenho técnico enviados à pasta Project (Arthuislan).
- **2026-12-07:** Tema voltou a One Piece, Pixel Realm, sem pixelado; avatar Trickster (antes Sylas); RPG de verdade aprovado (HP/Mana, títulos, missões épicas, combo, chefe semanal, loot); financeiro completo; atributos manuais desfeitos; botão Inimigos removido.
- **2026-12-08:** Assistente do Flow substituída pela Muse (memória longa); Campanha criada e depois apagada com tudo dentro; Atributos apagados por enquanto; Trabalho e propósito virou Trabalho; Limpeza e organização virou Preparação; dano corrigido para só tempo de tarefas; inimigos viraram monstros de RPG; mapa medieval 2D em aquarela; Cards como vista inicial com foco no card de agora; repositório `Welington93/Flow` criado e tornado público; PWA publicada no GitHub Pages; APK Capacitor criado; build no GitHub Actions passou às 21:06; Release v1.0.0 às 21:14.
- **2026-12-09:** Release v1.1.0 com APK assinado com chave estável; v1.1.0 saiu sem a arte real (mapa com ovais chapados) — correção v1.1.1 em andamento com as 32 imagens reais do Flow. Missões diárias: não vencem, renovam todo dia, das áreas em afastamento, placar de concluídas, sem texto explicativo, sem ataque por missão não feita. Ficha do Personagem com as áreas em desenvolvimento (Físico, Estudo, Espiritual) e opção de adicionar mais. Dano editável por área em Ajustes, padrão 5 minutos = 1 de dano. Documentação reescrita e movida para `docs/FLOW.md` no repo (canônica).
