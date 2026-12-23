# Guia de Publicação Oficial — PERSONAL PRO (v2.9.0)

Este guia resume os passos finais para colocar no ar o **App Android na Google Play Store**, os **2 sites no seu domínio próprio** (`personalpro.app` e `convite.personalpro.app`) e a **versão iPhone (iOS Safari PWA)** conectada ao mesmo banco Firebase.

---

## 1. Publicar os Sites + Versão iPhone (Firebase Hosting)

Todo o pacote web pronto está na pasta `/hosting/public/` e já configurado em `/firebase.json`:
- `/` → Site do Personal Trainer (`index.html`)
- `/p/**` e `/invite/**` → Site de Convite do Aluno (`convite/index.html`)
- `/app/**` → **App completo para iPhone (iOS Safari PWA)** e Web (`app/index.html`)
- `/privacidade/` → Política de Privacidade LGPD (`privacidade/index.html`)
- `/.well-known/assetlinks.json` e `/.well-known/apple-app-site-association` → Verificação de App Links (Android) e Universal Links (iPhone)

### Passos:
1. No seu computador (com o projeto exportado pelo AI Studio e Firebase CLI instalado), faça login e publique:
   ```bash
   firebase login
   firebase deploy --only hosting --project gen-lang-client-0440452948
   ```
2. No **Firebase Console → Hosting → Adicionar domínio personalizado**, conecte:
   - `personalpro.app` (e/ou `www.personalpro.app`)
   - `convite.personalpro.app`
3. **Importante para Login Google no iPhone:** no **Firebase Console → Authentication → Settings → Authorized domains**, adicione o seu domínio (`personalpro.app`, `convite.personalpro.app` e o domínio `*.web.app` se for testar antes).

---

## 2. Publicar o App Android na Google Play Store

O projeto Android (`com.aistudio.personalpro.xkvqzr`) já está preparado com:
- `android:autoVerify="true"` no `AndroidManifest.xml` para abrir links `https://convite.personalpro.app/p/...` direto no app
- Regras de release em `app/proguard-rules.pro`
- Política de Privacidade LGPD em `/privacidade/`

### Passos:
1. No menu de configurações do AI Studio, gere e baixe o arquivo **AAB (Android App Bundle)** de produção.
2. Na **Google Play Console**, crie o app **PERSONAL PRO**, envie o `.aab` em Teste Interno ou Produção e informe a URL de Política de Privacidade:
   `https://personalpro.app/privacidade/`
3. Após ativar o **Play App Signing** na Google Play Console (Configuração → Integridade do App → Assinatura de apps), copie a impressão digital **SHA-256** e cole no arquivo:
   `hosting/public/.well-known/assetlinks.json`
4. Rode `firebase deploy --only hosting --project gen-lang-client-0440452948` novamente para ativar a abertura automática dos links no Android.

---

## 3. Como usar no iPhone (iOS)

1. No iPhone, abra o link de convite do Personal (`https://convite.personalpro.app/p/CODIGO/TOKEN`) ou `https://personalpro.app/app/` no **Safari**.
2. Toque no botão **Abrir no iPhone (App iOS Safari)** e faça login com Google.
3. No menu inferior do Safari, toque em **Compartilhar (ícone de quadrado com seta)** → **Adicionar à Tela de Início**.
4. O PERSONAL PRO abre em tela cheia no iPhone e sincroniza treinos A/B/C, vídeos do Personal na nuvem, biblioteca de 24 exercícios e hábitos em tempo real com o app Android.

---

## Pendências deixadas para o final (conforme combinado)
- **Item #1:** Ativação real da cobrança de assinatura / trava automática após os 7 dias de teste grátis (Google Play Billing / Stripe).
- **Item #5:** Integração de gateway Pix automático (webhook de confirmação automática sem precisar marcar manualmente como pago).
