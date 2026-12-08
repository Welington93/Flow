# Flow PWA

Versão instalável (PWA) do Flow — painel diário em RPG.

## Instalar
- Abra a página publicada deste repositório (GitHub Pages) no celular, toque em "Instalar app" / "Adicionar à tela inicial".
- Funciona offline: os dados ficam só no aparelho (localStorage). Começa com agenda vazia, sem dados pessoais de ninguém.

## Atualizações
- A cada nova versão enviada ao GitHub, o service worker (`sw.js`, cache `flow-pwa-v1`) atualiza o app na próxima abertura. Para forçar, feche e reabra o app.

## O que tem
- Mapa isométrico interativo em tela cheia, zoom e arrastar nos dois eixos, Trickster andando até o ponto clicado
- Eventos do dia como paradas nomeadas no mapa; clicar abre o card no próprio mapa
- Missões diárias que renovam todo dia, das áreas que estão ficando para trás
- Inimigos de RPG (Slime, Goblin, Esqueleto, Orc, Harpia, Troll...) e guardiões das terras
- Dano: 1 por 5 minutos de tarefas (tempo do evento não dá dano)
- Refeições e sono são recuperação (+20 HP / +10 Mana), não batalha; preparar refeição enfrenta a Escassez
- Campanhas (ex.: Inglês em 3 meses), XP, HP/Mana, Ouro/financeiro, Destino, assistente Muse local

## Ícones PNG
Os ícones PNG 192/512 gerados localmente não foram enviados pelo conector do GitHub (que só aceita arquivos de texto). O ícone atual é SVG. Para o prompt de instalação do Chrome, envie `icons/icon-192.png` e `icons/icon-512.png` pela interface web do GitHub e ajuste o `manifest.webmanifest`.
