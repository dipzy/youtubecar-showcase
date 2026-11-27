# APK release assinado (opcional)

Para uso pessoal, um APK **release** assinado evita avisos e permite atualizar por cima.

## 1. Criar keystore

```bash
keytool -genkey -v -keystore youtube-parado.keystore -alias parado -keyalg RSA -keysize 2048 -validity 10000
```

## 2. `keystore.properties` (não versionar)

Copia `keystore.properties.example` → `keystore.properties`:

```properties
storeFile=youtube-parado.keystore
storePassword=...
keyAlias=parado
keyPassword=...
```

## 3. Compilar

```bash
./gradlew :app:assembleRelease
```

O APK fica em `app/build/outputs/apk/release/`.

Sem `keystore.properties`, `assembleRelease` assina com a chave **debug** (instalável no telemóvel; ideal para uso pessoal). Com `keystore.properties`, usa a tua chave release.