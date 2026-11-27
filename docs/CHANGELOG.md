# Changelog

## 1.1.0 — "Parado"

**Novo nome visível:** a app chama-se agora *Parado* (o `applicationId` mantém-se, por isso atualiza por cima da 1.0.x).

### Mais fontes além do YouTube
- **Twitch** (canais em direto e vídeos) com o player oficial.
- **Streams diretos**: `.m3u8` (HLS, via hls.js), `.mp4`, `.webm`…
- **Listas IPTV (M3U)**: importa todos os canais de uma vez (nome, logótipo, grupo).
- **Vídeos do telemóvel**: escolhidos no seletor do sistema, funcionam sem rede (com avançar/recuar).
- Novo separador **Fontes** no telemóvel; partilhar/colar aceita também links Twitch e de vídeo.

### Android Auto mais bonito
- Ecrã inicial com mosaicos coloridos por fonte e a capa do que está a tocar.
- Listas com **miniaturas**, canal e fonte; fila começa no vídeo atual.
- Leitor com **botões de ícone** (⏮ ⏯ ⏭ fila) e volume na barra lateral.
- Em andamento: **cartão "A tocar"** (capa, título, canal) em vez de texto — sem vídeo.
- Toques no ecrã do carro passam para o leitor (controlos do YouTube, barra de progresso).

### Correções
- Leitor no carro tinha 6 botões (máx. 4 no template de navegação / 2 no de mensagem) → crash.
- Mosaicos do início sem imagem (obrigatória no `GridItem`) → crash.
- A WebView não era anexada a nenhuma janela no ecrã virtual → vídeo preto; agora usa `Presentation`.
- Faltavam as permissões `NAVIGATION_TEMPLATES`, `ACCESS_SURFACE` e `CAR_SPEED`.
- Removido `navigationStarted()` sem `NavigationManagerCallback` (lançava exceção).
- Remover/reordenar a fila deixava itens antigos na base de dados.
- Som em duplicado (telemóvel + carro) quando o vídeo está visível no carro.
- ID do YouTube colado sozinho (11 caracteres) não era aceite; links `youtube.com/live/` também.
- Migração da base de dados v2→v3 mantém a fila e os recentes.

## 1.0.0

- UI polish: tema, formas, mini-leitor, onboarding com cartões
- YouTube no carro (Android Auto), só em paragem
- Partilhar, fila, widget, controlos play/volume
- Ajuda integrada, Crashlytics opcional

## 0.9.x

- Widget, AA simplificado, oEmbed, fila editável

## 0.8.x

- Onboarding, interface Material 3