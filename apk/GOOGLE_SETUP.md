# Flow APK — Como ativar o login com Google e a agenda

O APK já vem com a tela **Conta** (aba 📅 Conta): entrar com Google,
sincronizar a agenda e sair. Mas o login só funciona depois que alguém
criar as credenciais no Google Cloud — **nenhuma credencial real está
no código** (só o placeholder `YOUR_GOOGLE_OAUTH_CLIENT_ID`).

## O que a outra pessoa precisa fazer (uma vez)

1. **Criar um projeto no Google Cloud** (https://console.cloud.google.com/)
   — projeto novo, ex.: `Flow`.
2. **Ativar a API**: APIs e serviços → Biblioteca → procurar
   **Google Calendar API** → Ativar.
3. **Tela de consentimento OAuth**: APIs e serviços → Tela de
   consentimento OAuth → tipo **Externo** → preencher nome do app
   (`Flow`), e-mail de suporte e e-mail do desenvolvedor → salvar.
   Enquanto o app estiver em "Teste", adicione o e-mail de quem vai
   usar em **Usuários de teste**.
4. **Criar o Client ID Web** (é ele que vai no código):
   APIs e serviços → Credenciais → Criar credencial → ID do cliente
   OAuth → tipo **Aplicativo da Web** → nome `Flow Web`.
   Anote o **ID do cliente**: termina em `.apps.googleusercontent.com`.
5. **Criar o Client ID Android** (é ele que autoriza o APK):
   Credenciais → Criar credencial → ID do cliente OAuth → tipo
   **Android** → nome `Flow Android` → nome do pacote:
   `com.welington.flow` → impressão digital **SHA-1** do certificado
   com que o APK foi assinado (abaixo).
6. **Colocar o Client ID Web no código** (2 lugares, mesmo valor):
   - `capacitor.config.json` → `plugins.GoogleAuth.serverClientId`
   - `www/app.js` → constante `GOOGLE_CLIENT_ID`
7. **Rebuildar o APK** (`npx cap sync android` + `./gradlew assembleDebug`
   ou `assembleRelease`) e instalar o novo APK por cima do antigo.

## SHA-1 do certificado (para o passo 5)

> **Atenção — build no GitHub Actions:** o APK de debug gerado pelo
> CI usa uma chave debug nova a cada execução, então o SHA-1 muda a
> cada build e **não serve** para o Client ID Android. Para o login
> com Google funcionar de forma estável, gere o APK **release** com
> um keystore próprio (o mesmo em todas as builds) e use o SHA-1
> dele. O debug local (`~/.android/debug.keystore`) só vale para
> builds feitos nesta máquina.

Debug local (o APK `app-debug.apk` é assinado com a chave debug, criada na
primeira build em `~/.android/debug.keystore`):

```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA1
```

Release (quando houver keystore próprio de produção):

```bash
keytool -list -v -keystore <seu-keystore.jks> -alias <seu-alias> | grep SHA1
```

O SHA-1 **não é segredo** (é a impressão digital pública do app), mas
a senha do keystore nunca deve ir para o repositório.

## Como funciona no app

- Aba **Conta** → **Entrar com Google**: abre o login do Google e pede
  só o escopo `calendar.readonly` (ler agenda) + `profile`/`email`.
- **Sincronizar agenda agora**: busca os eventos dos próximos 30 dias
  da agenda principal (`primary`) e coloca no mapa como paradas.
- Os eventos da agenda ficam **salvos no aparelho** (localStorage):
  aparecem offline; ao voltar a internet, a sincronização automática
  (na abertura e ao voltar online) substitui os eventos da agenda pelos
  atuais e **mantém os eventos criados manualmente** no app.
- Sem login, tudo continua funcionando offline: mapa, missões diárias,
  tarefas, timers, XP/HP/Mana, campanhas e Ouro.

## Sem configurar

Se o Client ID ainda for o placeholder, o botão **Entrar com Google**
mostra um aviso explicando o que falta — o app não quebra e nada é
enviado ao Google.
