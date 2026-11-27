# Parado — vídeo no Android Auto, só com o carro parado

> Versão pública do projeto (novembro de 2026). O desenvolvimento continua num repositório privado.

App Android (Kotlin + Jetpack Compose) que mostra vídeo no ecrã do **Android Auto apenas com o carro
parado**. Em andamento, o vídeo pára e passa a áudio, com controlos simples e seguros.

Fontes: **YouTube** (YouTube Data API v3 + player oficial), **Twitch**, streams diretos (HLS/MP4) e
**vídeos guardados no telemóvel**. No telemóvel escolhe-se o que tocar; no carro, a fila e o leitor.

> **Segurança:** ver vídeo a conduzir é perigoso e ilegal. A app bloqueia o vídeo sempre que não há um
> sinal fiável de que o carro está parado, mas não substitui o bom senso nem a lei.

## Arquitetura

```
phone/ui (Compose M3) ──► ViewModels ──► YouTubeRepository (Data API v3)
                              │
                              ▼
                    PlaybackCoordinator ◄──► Room (fila) + DataStore
                              │
         ┌────────────────────┴────────────────────┐
         ▼                                         ▼
 PhonePlaybackEngine (IFrame no telemóvel)   Android Auto Screens
 - áudio em movimento                         - Grid / List / Search templates
 - player oficial                            - CarPlayerScreen + Surface (só parado)
```

| Peça | Função |
|------|--------|
| **Telemóvel** | **Jetpack Compose** + Material 3 (cores dinâmicas): Início, Pesquisa (API), Playlists (OAuth), enviar fila para o carro. |
| **Dados** | **Hilt**, **Room** (fila), **Retrofit** (YouTube Data API v3), **OAuth** Google (`youtube.readonly`). Chaves em `local.properties` → `BuildConfig`. |
| **Android Auto** | `GridTemplate` (início), `SearchTemplate`, `ListTemplate` (fila), `NavigationTemplate` + Surface (leitor vídeo). |
| **Superfície de vídeo** | `AppManager.setSurfaceCallback` + WebView + **iframe oficial** (só com `DrivingMode.Parked`). |
| **Em movimento** | Superfície destruída no carro; **áudio** pode continuar no telemóvel (`PhonePlaybackEngine`); controlos Seguinte/Anterior/Play/Pausa no `MessageTemplate`. |
| **Segurança** | `ParkedStateGuard` + `DrivingMode`; sem vídeo se não houver sinal de paragem fiável. |


## Segurança: como se sabe que o carro está parado

| Sinal | Limitação |
|-------|-----------|
| Velocidade via **Car App Library** | Nem todos os carros a enviam ao Android Auto. |
| **GPS do telemóvel** | Atrasos em túneis e parques. |
| Sem dados | A app assume **em movimento** e não mostra vídeo (conservador). |
| `ParkedOnlyOnClickListener` | O próprio Android Auto bloqueia toques em condução. |

## O que mostra

- **Telemóvel:** Início, pesquisa no YouTube, playlists (OAuth `youtube.readonly`), fontes guardadas e fila para o carro.
- **Carro:** mosaicos *A tocar*, *Fila*, *YouTube*, *Canais e streams* e *No telemóvel*; leitor com ⏮ ⏯ ⏭ e volume.
- **Leitor único:** todas as fontes são páginas HTML na mesma WebView, com a mesma API JS (`playVideo`, `pauseVideo`, `setVolume`), desenhada na superfície do Android Auto com `VirtualDisplay` + `Presentation`.

## Estrutura

```
app/src/main/java/pt/personal/youtubeparado/
  phone/ui/       # Compose Material 3
  phone/playback/ # IFrame + MediaSession
  car/            # Templates Car App Library + Surface
  domain/         # PlaybackCoordinator, DrivingMode
  data/           # Room, Retrofit, OAuth
  safety/         # ParkedStateGuard, PhoneDrivingMonitor
```

## Compilar

```bash
cp local.properties.example local.properties   # chave da YouTube Data API e cliente OAuth
./gradlew assembleDebug
```

Para testar sem carro: Android Auto **Desktop Head Unit (DHU)**.

## Limitações

- Na Play Store, vídeo no Android Auto está reservado a parceiros aprovados pela Google; este projeto é para uso pessoal e estudo da Car App Library.
- A deteção de "parado" depende dos dados que o carro envia.

## Como foi construído

Desenvolvido com agentes de programação com IA (Claude, Cursor e Grok). Defini o produto, a arquitetura
e as regras de segurança, orientei e revejo cada alteração e testo-a no carro.

## Licença

© 2026 Diogo Pereira. Todos os direitos reservados. O código está público para consulta, como portefólio; não pode ser copiado, alterado nem redistribuído sem autorização.

*Sem afiliação com a Google, o YouTube ou a Twitch.*
