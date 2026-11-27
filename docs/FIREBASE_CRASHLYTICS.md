# Firebase Crashlytics (opcional, grátis)

Sem `google-services.json` a app **compila normal**; relatos de crash ficam só no log do sistema.

## Configurar

1. [console.firebase.google.com](https://console.firebase.google.com) → novo projeto.
2. Adiciona app **Android** → package `pt.personal.youtubeparado`.
3. Descarrega **`google-services.json`** → coloca em `app/google-services.json`.
4. Recompila: `./gradlew :app:assembleDebug`
5. `BuildConfig.CRASHLYTICS_ENABLED` passa a `true`.

## Ver crashes

Firebase → Crashlytics (pode demorar alguns minutos após o primeiro crash).

## Privacidade

Uso pessoal: não envies dados desnecessários. O handler grava exceções não capturadas.