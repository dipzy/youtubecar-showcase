# Configuração gratuita (Google Cloud + YouTube)

Tudo isto cabe no **nível gratuito** da Google Cloud para uso pessoal (quotas diárias da YouTube Data API).

## 1. Projeto Google Cloud

1. [console.cloud.google.com](https://console.cloud.google.com) → novo projeto (ex. `YoutubeCar`).
2. **APIs e serviços → Biblioteca** → ativar **YouTube Data API v3**.

## 2. Chave API (pesquisa pública)

1. **Credenciais → Criar credenciais → Chave API**.
2. Restrinja a chave (recomendado): só **YouTube Data API v3** + apps Android com o teu `applicationId` e SHA-1 debug/release.

Coloque em `local.properties`:

```properties
YOUTUBE_API_KEY=AIza...
```

## 3. OAuth (playlists, subscrições, ver mais tarde)

1. **Credenciais → Criar → ID cliente OAuth → Android**.
2. Nome do pacote: `pt.personal.youtubeparado`.
3. SHA-1: obter com  
   `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android`
4. Crie também cliente **Web** se o fluxo Google pedir; use o Web client ID em `GOOGLE_OAUTH_CLIENT_ID` se a documentação do Sign-In o exigir (alguns fluxos usam só Android client — teste no dispositivo).

```properties
GOOGLE_OAUTH_CLIENT_ID=....apps.googleusercontent.com
```

## 4. Quotas

- Pesquisa e metadados consomem **unidades de quota** diárias (grátis até o limite do projeto).
- Para um único utilizador no carro, o uso típico fica bem abaixo do limite.
- Não é necessário billing ativo para começar; se a Google pedir conta de faturação para OAuth, é só ativação do projeto — **não pagas** enquanto não excederes limites gratuitos.

## 5. Custos que **não** usamos

- Sem servidores próprios, sem Firebase pago, sem Play Store, sem YouTube Premium exigido pela app.
- Reprodução via **iframe oficial** (não há custo extra).