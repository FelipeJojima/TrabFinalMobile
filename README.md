# Quiz Multiplayer

Aplicativo de perguntas e respostas em tempo real, no estilo "game show": um **anfitrião** cria quizzes e abre uma sala; **jogadores** entram pelo celular com um código curto e respondem ao mesmo tempo. Quem acerta mais rápido pontua mais, e o ranking é atualizado a cada pergunta.

| Camada | Tecnologia |
|---|---|
| Front-end | Android nativo (Kotlin, Jetpack Compose, MVVM, Retrofit, Coroutines) |
| Back-end | Java 17, Spring Boot 3 (Web, Data JPA, Validation, Security com JWT) |
| Comunicação | API REST com JSON, documentada em OpenAPI/Swagger |
| Banco | H2 em memória (desenvolvimento) ou PostgreSQL (Docker) |

---

## 1. Funcionalidades

**Anfitrião (requer conta)**

- Cadastro e login com JWT.
- Criar, editar, duplicar e excluir quizzes (2 a 4 alternativas por pergunta, tempo de 5 a 120 s).
- Importar perguntas prontas do [Open Trivia DB](https://opentdb.com) (integração com API externa).
- Abrir uma sala, acompanhar quem entrou, iniciar a partida, encerrar perguntas e avançar.
- Encerrar a partida antes do fim (o placar atual vira o resultado final). Sair da tela com o jogo em andamento pede essa confirmação, para a sala não ficar parada.
- Ver, após cada pergunta, quantos votos cada alternativa recebeu.

**Jogador (sem cadastro)**

- Entrar numa sala com o código de 6 caracteres e um apelido.
- Responder às perguntas com contagem regressiva sincronizada com o servidor.
- Quando todos os jogadores conectados respondem, o resultado aparece na hora, sem esperar o fim do tempo. Quem fechou o app (sem requisições há mais de 10 s) não segura mais a pergunta.
- Receber o resultado de cada pergunta (acerto, pontos, posição) com som de acerto/erro.
- Ser avisado, ao voltar para o app, se a partida avançou ou terminou enquanto ele esteve fora.
- Ver o ranking final com pódio.

**Pontuação**

- Acerto imediato vale 1000 pontos; acerto no último instante vale 500 (proporcional ao tempo).
- Bônus de sequência: +100 por acerto consecutivo anterior, até +500.
- Erro ou falta de resposta vale 0 e zera a sequência.
- O tempo de resposta é medido **pelo servidor**, nunca informado pelo app.

## 2. Arquitetura

```
┌──────────────────────────┐        HTTP/JSON (REST)        ┌──────────────────────────────┐
│  App Android (Compose)   │ ─────────────────────────────▶ │  API Spring Boot             │
│                          │   polling de 1 s no estado     │                              │
│  Screen → ViewModel →    │ ◀───────────────────────────── │  Controller → Service →      │
│  Repository → Retrofit   │                                │  Repository (JPA) → Banco    │
└──────────────────────────┘                                └──────────────────────────────┘
```

### Princípio central: o servidor é a fonte da verdade

O servidor decide qual pergunta está ativa, quanto tempo falta, se a resposta chegou no prazo e quanto ela vale. O app apenas exibe o estado e envia ações. Isso evita trapaças e problemas com relógios diferentes entre celulares.

### Máquina de estados da sala

```mermaid
stateDiagram-v2
    [*] --> AGUARDANDO_JOGADORES: anfitrião abre a sala
    AGUARDANDO_JOGADORES --> PERGUNTA_ATIVA: iniciar
    PERGUNTA_ATIVA --> RESULTADO_PERGUNTA: tempo esgotado / todos responderam / anfitrião encerra
    PERGUNTA_ATIVA --> FINALIZADA: anfitrião encerra a partida
    RESULTADO_PERGUNTA --> PERGUNTA_ATIVA: próxima pergunta
    RESULTADO_PERGUNTA --> FINALIZADA: era a última
    AGUARDANDO_JOGADORES --> FINALIZADA: anfitrião encerra a partida
    FINALIZADA --> [*]
```

As transições permitidas ficam no `enum StatusSala`, e a entidade `Sala` recusa qualquer outra com `TransicaoInvalidaException` (HTTP 409).

### Decisões técnicas relevantes

- **Tempo sem timers no servidor.** A sala guarda apenas o instante em que a pergunta começou. A cada requisição, o serviço verifica se o prazo passou e, se sim, encerra a pergunta. Não há threads agendadas.
- **Um GET que pode alterar o estado, de propósito.** `GET /estado` é quem normalmente detecta que o tempo acabou e encerra a pergunta. Isso foge da regra de que GET não tem efeitos colaterais, mas é seguro repetir a chamada: o resultado depende só do relógio, então dez consultas seguidas produzem o mesmo estado que uma. Em troca, o servidor não precisa de agendadores, e a pergunta encerra no instante certo mesmo que o anfitrião esteja desconectado.
- **Tempo restante, não horário absoluto.** A API devolve `tempoRestanteMs`; o app desconta localmente o tempo decorrido usando o relógio monotônico do aparelho, para uma barra de tempo fluida entre as consultas.
- **Jogadores desconectados.** Cada consulta de estado ou resposta marca a última atividade do jogador (gravada no máximo a cada 3 s, para não escrever no banco a cada segundo). Na consulta de estado, essa marca é gravada com um `UPDATE` que altera só essa coluna, para nunca sobrescrever pontos somados por uma resposta simultânea. A pergunta encerra antes do tempo quando todos os jogadores ativos nos últimos 10 s já responderam e há pelo menos uma resposta. Essa última condição evita fechar a pergunta vazia se todos caírem ao mesmo tempo.
- **Concorrência.** Respostas e ações do anfitrião carregam a sala com bloqueio pessimista (`SELECT ... FOR UPDATE`), então são processadas uma de cada vez. As consultas de estado, que são a grande maioria das requisições, são leituras sem bloqueio; só travam a linha no momento em que precisam encerrar uma pergunta vencida. A restrição única `(jogador, pergunta)` no banco impede respostas duplicadas mesmo em caso de falha. Toda operação que grava segue a mesma ordem de travas (primeiro a sala, depois os jogadores), o que evita deadlocks. Se ainda assim o banco recusar uma trava por tempo esgotado, a API responde 503 com `Retry-After: 1` em vez de um erro 500, e o app tenta de novo na consulta seguinte.
- **Cache curto da verificação de encerramento.** Saber se todos os jogadores ativos já responderam custa duas consultas. O resultado fica guardado por 0,8 s por sala, então uma sala com 30 jogadores faz essa verificação pouco mais de uma vez por segundo, e não 30. O cache só pode atrasar um encerramento antecipado nesse intervalo: a decisão de encerrar é sempre conferida de novo no banco, com a sala travada, e cada resposta invalida a entrada da sala na hora.
- **Controle otimista nas ações do anfitrião.** O estado tem um campo `versao` (`@Version`). Ao avançar, o app envia a versão que estava vendo; se a sala mudou nesse meio-tempo (ex.: o tempo acabou), a API responde 409 em vez de pular uma etapa.
- **Sem vazamento de resposta.** Enquanto a pergunta está aberta, o estado não traz a alternativa correta nem a contagem de votos.
- **Erros padronizados.** Todo erro volta no mesmo formato (`timestamp`, `status`, `erro`, `mensagem`, `campos`), produzido por um `@RestControllerAdvice`.
- **Relógio injetável.** Os serviços usam um `Clock` do Spring, o que permite testes determinísticos.

### Organização do código

```
backend/src/main/java/br/edu/quizmultiplayer/api/
├── config/       Clock, OpenAPI e dados de demonstração
├── controller/   Endpoints REST (apenas recebem e devolvem DTOs)
├── domain/       Entidades JPA e regras de estado (Sala, StatusSala...)
├── dto/          Records de entrada e saída, com Bean Validation
├── exception/    Exceções de negócio e handler global
├── repository/   Interfaces Spring Data JPA
├── security/     JWT, filtro de autenticação e configuração
└── service/      Regras de negócio (pontuação, partida, quizzes...)

android/app/src/main/java/br/edu/quizmultiplayer/
├── data/         Retrofit, modelos, sessão e repositórios
├── di/           Container de dependências (injeção manual)
├── ui/           Telas Compose + ViewModels, por funcionalidade
│   ├── auth/  editor/  entrar/  inicio/  partida/  quizzes/
│   ├── components/  navigation/  theme/
└── util/         Cálculos de tempo
```

## 3. Endpoints da API

Documentação interativa: **http://localhost:8080/swagger-ui.html**

| Método | Rota | Autenticação | Descrição |
|---|---|---|---|
| POST | `/api/auth/registro` | — | Cria conta de anfitrião e devolve JWT |
| POST | `/api/auth/login` | — | Autentica e devolve JWT |
| GET | `/api/quizzes` | JWT | Lista os quizzes do usuário |
| GET | `/api/quizzes/{id}` | JWT | Detalha um quiz (com respostas corretas) |
| POST | `/api/quizzes` | JWT | Cria quiz |
| PUT | `/api/quizzes/{id}` | JWT | Atualiza quiz ainda não usado em partidas |
| DELETE | `/api/quizzes/{id}` | JWT | Exclui quiz ainda não usado |
| POST | `/api/quizzes/{id}/duplicar` | JWT | Cria cópia editável |
| POST | `/api/quizzes/importar` | JWT | Gera quiz com perguntas do Open Trivia DB |
| POST | `/api/salas` | JWT | Abre sala e devolve o código |
| POST | `/api/salas/{codigo}/jogadores` | — | Jogador entra e recebe seu token |
| POST | `/api/salas/{codigo}/iniciar` | JWT | Inicia a partida |
| POST | `/api/salas/{codigo}/proxima?versao=N` | JWT | Encerra a pergunta ou avança |
| POST | `/api/salas/{codigo}/encerrar` | JWT | Encerra a partida antes do fim |
| GET | `/api/salas/{codigo}/estado` | opcional `X-Jogador-Token` | Estado atual (consultado a cada 1 s) |
| POST | `/api/salas/{codigo}/respostas` | `X-Jogador-Token` | Envia a alternativa escolhida |
| GET | `/api/salas/{codigo}/ranking` | — | Classificação da sala |

Códigos de status usados: 200, 201, 204, 400 (validação), 401 (sem login), 403 (sem permissão), 404, 409 (conflito/estado), 422 (regra de negócio), 502 (falha no Open Trivia DB).

## 4. Como executar

### Pré-requisitos

- **Back-end:** Docker (opção A) **ou** apenas o JDK 17+ (opção B). O projeto inclui o Maven Wrapper (`mvnw`), então não é preciso instalar o Maven.
- **App:** Android Studio (Koala 2024.1 ou mais recente) com SDK 34 e um emulador.

### 4.1 Back-end — opção A: Docker (recomendada)

Na raiz do projeto:

```bash
docker compose up --build
```

Isso compila a API dentro do container, sobe o PostgreSQL e expõe a API em `http://localhost:8080`.

### 4.2 Back-end — opção B: JDK, com H2 em memória

```bash
cd backend
./mvnw spring-boot:run        # no Windows: mvnw.cmd spring-boot:run
```

Na primeira execução, o wrapper baixa o Maven automaticamente.

Os dados ficam em memória e são perdidos ao encerrar. Também é possível abrir a pasta `backend` no IntelliJ IDEA e executar a classe `QuizApiApplication`.

### 4.3 Perfis e segredo do JWT

Sem configuração, a API usa o perfil `dev`, que traz um segredo de desenvolvimento e liga os dados de demonstração (`application-dev.yml`). Fora dele, o segredo é obrigatório (a API se recusa a iniciar sem ele) e a conta de demonstração, que tem senha pública, não é criada:

```bash
SPRING_PROFILES_ACTIVE=prod JWT_SECRET="um-segredo-aleatorio-com-32-caracteres-ou-mais" ./mvnw spring-boot:run
```

### 4.4 Dados de demonstração

No perfil `dev` (o padrão), a primeira execução cria automaticamente:

- Usuário **demo@quiz.com**, senha **123456**.
- Quiz "Conhecimentos Gerais" com 5 perguntas.

### 4.5 Testes do back-end

```bash
cd backend
./mvnw test
```

São executados:

- testes unitários da pontuação, da máquina de estados, das regras de tempo da sala e do JWT (expiração, adulteração e segredo fraco);
- um teste de integração que joga uma partida completa pela API com dois jogadores, verificando respostas duplicadas, vazamento da resposta correta e o controle de versão;
- testes de integração com um relógio controlado pelo teste, que cobrem pontuação proporcional ao tempo, resposta fora do prazo, encerramento antecipado pelo anfitrião, jogador desconectado e consultas simultâneas encerrando a pergunta uma única vez;
- um teste de regressão em que o jogador consulta o estado em paralelo com a própria resposta, verificando que a pontuação final é exatamente a soma dos pontos das respostas;
- testes da importação (dados externos inválidos não chegam ao banco), do cache de encerramento, do tratamento de falhas de trava e de que a conta de demonstração não existe fora do perfil `dev`.

### 4.6 App Android

1. No Android Studio, use **File › Open** e selecione a pasta `android/`. Aguarde o Gradle sincronizar.
2. Com a API rodando, inicie um emulador e clique em **Run**.

O app usa `http://10.0.2.2:8080/`, que é o endereço do computador visto de dentro do emulador. Para usar um **celular físico** na mesma rede Wi-Fi, edite `android/gradle.properties`:

```properties
apiBaseUrl=http://192.168.0.10:8080/
```

(troque pelo IP do seu computador) e rode o app novamente.

O HTTP sem criptografia só é permitido no build de **debug** (veja `app/src/debug/res/xml/network_security_config.xml`). O build de release aceita apenas HTTPS.

Para gerar o APK pela linha de comando: `cd android && ./gradlew assembleDebug` (no Windows, `gradlew.bat assembleDebug`). O Gradle Wrapper está incluído e baixa a versão certa do Gradle na primeira execução; é preciso ter o Android SDK instalado (o Android Studio já instala) e a variável `ANDROID_HOME` ou o arquivo `local.properties` apontando para ele.

Testes unitários do app: `./gradlew test`. Eles cobrem a validação do formulário de quiz, os cálculos de tempo e o `PartidaViewModel` (resposta única, nova tentativa após falha de rede, fim do polling, envio da versão ao avançar, avisos de ausência), usando um repositório falso no lugar da API.

## 5. Roteiro de demonstração

Com dois emuladores (ou um emulador e um celular):

1. **Aparelho 1:** "Sou anfitrião" → login com `demo@quiz.com` / `123456` → "Abrir sala" no quiz de exemplo. Anote o código.
2. **Aparelho 2:** "Entrar numa sala" → digite o código e um apelido. O nome aparece no lobby do anfitrião.
3. **Aparelho 1:** "Iniciar partida". Os dois veem a mesma pergunta e a mesma contagem.
4. **Aparelho 2:** escolha uma alternativa. Quando todos respondem (ou o tempo acaba), ambos veem o resultado.
5. **Aparelho 1:** "Próxima pergunta" até o fim e veja o ranking final.

Com um único emulador, é possível simular jogadores pelo Swagger ou pelo terminal. Um jogador simulado que fique mais de 10 s sem fazer requisições é considerado desconectado; isso só faz diferença depois que alguém responde, porque aí a pergunta deixa de esperar por ele.

```bash
# entrar na sala
curl -X POST http://localhost:8080/api/salas/ABC123/jogadores \
     -H "Content-Type: application/json" -d '{"apelido":"Robo"}'

# consultar o estado (use o token devolvido acima)
curl http://localhost:8080/api/salas/ABC123/estado -H "X-Jogador-Token: <token>"

# responder (pegue o id da alternativa no estado)
curl -X POST http://localhost:8080/api/salas/ABC123/respostas \
     -H "Content-Type: application/json" -H "X-Jogador-Token: <token>" \
     -d '{"alternativaId": 12}'
```

## 6. Limitações e próximos passos

- A sincronização usa *polling* de 1 segundo, simples e totalmente REST. Uma evolução natural seria WebSocket ou Server-Sent Events para enviar mudanças instantaneamente e reduzir requisições.
- O esquema do banco é gerado pelo Hibernate (`ddl-auto: update`). Em produção, o ideal seria versionar com Flyway.
- O token do anfitrião fica em `SharedPreferences` sem criptografia. Para produção, o ideal é guardá-lo protegido por uma chave do Android Keystore.
- O app usa Gson, que não respeita a nulidade dos tipos Kotlin. Migrar para kotlinx.serialization ou Moshi faria o app detectar respostas malformadas logo na leitura.
- Quizzes já usados em partidas não podem ser editados (para preservar o histórico de respostas); a tela oferece "Duplicar" para criar uma cópia editável.
- As perguntas do Open Trivia DB vêm em inglês.
