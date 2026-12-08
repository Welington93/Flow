# Flow APK — IA dentro do app (Muse)

A aba **💬 Muse** do APK tem a assistente com:

- **Conversa em texto**, com histórico salvo só no aparelho
  (localStorage, junto com o resto dos dados do Flow).
- **Botão 🎙️ (microfone)**: fala e a Muse entende — usa o
  reconhecimento de voz do aparelho/Android (precisa de internet;
  sem ele, o botão avisa e pede para digitar).
- **Botão 🔊 Ouvir última resposta**: lê a última resposta em voz
  alta com as vozes do sistema — funciona **offline**.
- **Check-in de energia** (1–5, com anotação opcional): salvo no
  aparelho e usado como contexto da IA.
- **🧠 Memória dela**: destino, nível/XP, sequência, áreas, últimos
  check-ins, missões de hoje e memórias que o usuário pediu para
  lembrar — cada memória tem **✕ esquecer**.

## Padrão: Google Gemini (grátis)

- **Provedor padrão:** Google Gemini — já vem selecionado em
  ⚙️ IA online.
- **Modelo padrão:** `gemini-3.8-flash` — o Flash estável atual
  (verificado em 08/12/2026: o antigo `gemini-2.0-flash` foi
  superado; `gemini-2.5-flash` foi descontinuado em 01/12/2026).
  O campo **Modelo** é editável, caso o Google lance outro Flash.
- **Endpoint exato:**
  `https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent`
  (o app monta essa URL a partir do modelo salvo; a chave vai como
  `?key=...` na URL, direto para o Google, sem passar por servidor
  nosso).
- **Chave grátis:** criar em https://aistudio.google.com/app/apikey
  (Google AI Studio → Get API key → Create API key). Depois colar no
  campo **Chave da API** na aba 💬 Muse, cartão ⚙️ IA online, e tocar
  **Salvar chave**.

| Situação | O que acontece |
|---|---|
| Sem chave de API | Assistente **local** (regras): responde, cria eventos e lança gastos por comandos simples (`lançar gasto 37 mercado`, `criar evento Inglês 14:00 15:00`), sugere missões e energia. A pílula no topo mostra **"Muse local (offline — sem chave de IA)"** e cada resposta vem com um aviso explicando. |
| Com chave, **offline** | Assistente **local** também — a pílula mostra "sem internet agora" e a resposta avisa. Nada é perdido: conversa, missões e finanças continuam salvos no aparelho. |
| Com chave, **online** | A Muse chama a **IA de verdade** e a pílula mostra `IA online · <modelo>`. Se a chamada falhar, ela avisa e cai para a assistente local. |

O contexto enviado à IA online (só quando há chave e internet) é:
destino, nível/XP, sequência, HP/Mana, áreas, eventos de hoje,
missões diárias, últimos 7 check-ins de energia, últimas 10 finanças
e saldo, campanhas e memórias. **Nada disso sai do aparelho sem chave.**

## Como colocar a chave (só no aparelho, nunca no repositório)

Na aba **💬 Muse**, cartão **⚙️ IA online (opcional)**:

1. Escolha o **provedor**: OpenAI (ou compatível), Anthropic (Claude)
   ou Google Gemini.
2. **Modelo**: ex. `gpt-4o-mini`, `claude-sonnet-4-20250514` ou
   `gemini-2.0-flash` (o padrão de cada provedor já vem preenchido).
3. **Endpoint**: só para OpenAI-compatível (ex.: um servidor próprio
   ou outro provedor com API compatível). Vazio = `api.openai.com`.
4. **Chave da API**: cole a chave e toque **Salvar chave**.
   Ela fica em `localStorage`, só neste aparelho. **Apagar chave**
   remove na hora.

Onde conseguir a chave (a outra pessoa cria a dela):

- **Gemini (padrão, grátis):** https://aistudio.google.com/app/apikey
- OpenAI: https://platform.openai.com/api-keys
- Anthropic: https://console.anthropic.com/settings/keys

**Nunca** cole a chave em mensagens, no GitHub ou no código — o
código só tem o campo vazio e o placeholder
`YOUR_GOOGLE_OAUTH_CLIENT_ID` (Google Agenda) / nenhum segredo.

## Arquivos

- `www/app.js`: `buildAIContext()`, `callOnlineAI()`,
  `sendChatMessage()`, `renderMemory()`, check-ins de energia,
  microfone (`SpeechRecognition`) e leitura (`speechSynthesis`).
- `www/index.html`: aba Muse (chat, microfone, ouvir, energia,
  memória, configurações da IA).
- `www/styles.css`: estilos `.msg.sys`, `.memItem`.
