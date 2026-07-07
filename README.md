# ChatFlow 💬
![CI](https://github.com/JaymeCaironi/chatflow/actions/workflows/ci.yml/badge.svg)

Chat bancário conversacional **nativo Android**, construído como estudo de caso das práticas que uma squad de *chat nativo* em SuperApp exige: **Kotlin, Jetpack Compose, UDF, tempo real, envio otimista, testes rápidos na JVM e acessibilidade**.

> Projeto de estudo: o "backend" é um bot local com NLU por palavra-chave (jornadas de `saldo`, `fatura`, `pix` e handoff para `atendente`), mas o transporte é uma **porta** — há um adapter real de WebSocket (OkHttp, com reconexão e backoff) pronto para plugar num gateway de verdade sem tocar no restante do app.

<p align="center">
    <img src="docs/screenshots/home.png" width="260" alt="Tela inicial limpa, ao abrir o chat" />
    <img src="docs/screenshots/chat.png" width="260" alt="Tela de chat com envio otimista e status de entrega" />
    <img src="docs/screenshots/typing.png" width="260" alt="Indicador de digitação do bot" />
</p>

## Arquitetura

```mermaid
flowchart LR
    UI["Compose UI\nChatScreen (UDF)"] --> VM["ChatViewModel\nStateFlow&lt;ChatUiState&gt;"]
    VM --> REPO["ChatRepository\n(fonte única de verdade,\nreducer de eventos)"]
    REPO --> PORT{{"ChatSocket\n(porta)"}}
    PORT --> FAKE["FakeBotSocket\ndemo · NLU-lite · ack · typing"]
    PORT --> REAL["OkHttpChatSocket\nWebSocket real · backoff + jitter"]
```

- **UDF (Unidirectional Data Flow)**: um único `StateFlow<ChatUiState>` imutável desce para a UI; eventos (`send`) sobem para o ViewModel.
- **Ports & adapters**: `ChatRepository` e `ChatSocket` são interfaces. UI e domínio não sabem se as mensagens vêm de um bot local ou de um WebSocket — trocar o adapter não toca nas camadas de cima.
- **Envio otimista**: a mensagem entra na lista como `Sending` (id idempotente gerado no cliente) e o ack do servidor a promove a `Sent` — estados modelados com `sealed interface` (o `when` exaustivo garante tratamento de todo status em tempo de compilação).
- **Resiliência de tempo real**: deduplicação por id (transporte at-least-once) e, no adapter real, reconexão com backoff exponencial + jitter.

## Destaques de UI/UX

- `LazyColumn` com `reverseLayout` e `key = message.id` (identidade estável → sem recomposição desnecessária da lista)
- Auto-scroll para novas mensagens via `LaunchedEffect`
- Typing indicator e banner de estado de conexão
- Rascunho do input em `rememberSaveable` (sobrevive à rotação e ao process death)
- **Acessibilidade**: bolhas lidas como item único pelo TalkBack (`mergeDescendants`), status de envio com `contentDescription` (nunca só ícone/cor)

## Testes

Testes de unidade na JVM (sem emulador), com **relógio virtual** (`runTest`) e **Turbine** para asserções sobre Flows:

- envio otimista (`Sending` antes do ack)
- ack promove `Sending → Sent`
- deduplicação de mensagens duplicadas
- typing indicator
- mensagens em branco não são enviadas

```bash
./gradlew test
```

## Como rodar

1. Abra o projeto no Android Studio (Ladybug+) e aguarde o sync.
2. Rode o app num emulador ou dispositivo (API 26+).
3. Converse com o bot: experimente `saldo`, `fatura`, `pix` ou peça um `atendente`.

Para plugar num backend real, troque em `AppContainer`:

```kotlin
private val socket: ChatSocket = OkHttpChatSocket("wss://seu-gateway/chat")
```

## Stack

Kotlin 2.0 · Jetpack Compose (Material 3) · Coroutines/Flow · OkHttp WebSocket · JUnit + Turbine + coroutines-test · GitHub Actions (CI)

## Roadmap

- [ ] Persistência local (Room) com padrão outbox
- [ ] Catch-up via REST pós-reconexão (`lastMessageId`)
- [ ] Mensagens estruturadas (cards transacionais, quick replies) por `sealed` de conteúdo
- [ ] Modularização (`:core:designsystem`, `:feature:chat`) e migração da DI manual para Hilt
- [ ] Screenshot tests (Paparazzi) e baseline profiles
