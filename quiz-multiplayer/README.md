# Quiz Multiplayer

Aplicativo de perguntas e respostas em tempo real, no estilo "game show": um **anfitrião** cria quizzes e abre uma sala; **jogadores** entram pelo celular com um código curto e respondem ao mesmo tempo. Quem acerta mais rápido pontua mais, e o ranking é atualizado a cada pergunta.

| Camada | Tecnologia |
|---|---|
| Front-end | Android nativo em Java (Views com layouts XML, Material Components, MVVM com ViewModel e LiveData, Retrofit) |
| Back-end | Java 17, Spring Boot 3 (Web, Data JPA, Validation, Security com JWT) |
| Comunicação | API REST com JSON |
| Banco | H2 em memória (desenvolvimento) ou PostgreSQL (Docker) |

---

## 1. Funcionalidades

**Anfitrião (requer conta)**

- Cadastro e login com JWT.
- Criar, editar e excluir quizzes (2 a 4 alternativas por pergunta, tempo de 5 a 120 s).
- Abrir uma sala, acompanhar quem entrou, iniciar a partida e, se quiser, encerrar uma pergunta antes do tempo. O restante da partida segue sozinho.
- Ver, após cada pergunta, quantos votos cada alternativa recebeu.

**Jogador (sem cadastro)**

- Entrar numa sala com o código de 6 caracteres e um apelido.
- Responder às perguntas com contagem regressiva sincronizada com o servidor.
- Quando todos os jogadores conectados respondem, o resultado aparece na hora, sem esperar o fim do tempo. Quem fechou o app (sem requisições há mais de 10 s) não segura mais a pergunta.
- Receber o resultado de cada pergunta (acerto, pontos, posição), que fica 5 segundos na tela de todos, com contagem até a próxima pergunta.
- Ver o ranking final com pódio.

**Pontuação**

- Acerto imediato vale 1000 pontos; acerto no último instante vale 500 (proporcional ao tempo).
- Erro ou falta de resposta vale 0.
- O tempo de resposta é medido **pelo servidor**, nunca informado pelo app.

## 2. Arquitetura

```
┌──────────────────────────┐        HTTP/JSON (REST)        ┌──────────────────────────────┐
│  App Android (Java)      │ ─────────────────────────────▶ │  API Spring Boot             │
│                          │   polling de 1 s no estado     │                              │
│  Activity → ViewModel →  │ ◀───────────────────────────── │  Controller → Service →      │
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
    RESULTADO_PERGUNTA --> PERGUNTA_ATIVA: fim do intervalo de 5 s
    RESULTADO_PERGUNTA --> FINALIZADA: fim do intervalo da última pergunta
    FINALIZADA --> [*]
```

As transições permitidas ficam no `enum StatusSala`, e a entidade `Sala` recusa qualquer outra com `TransicaoInvalidaException` (HTTP 409).

### Decisões técnicas relevantes

- **Tempo sem timers no servidor.** A sala guarda apenas quando a etapa atual começou: a pergunta ou o intervalo de resultado. A cada requisição, o serviço verifica se o prazo passou e faz a transição vencida (encerra a pergunta ou abre a próxima). Não há threads agendadas.
- **Intervalo entre perguntas.** Depois de cada pergunta, o resultado fica 5 segundos na tela, e a próxima pergunta abre sozinha. Como quem conduz o ritmo é o relógio do servidor, e não um toque do anfitrião, todos os aparelhos têm tempo de receber o resultado antes da pergunta seguinte, mesmo consultando o servidor só uma vez por segundo.
- **Um GET que pode alterar o estado, de propósito.** `GET /estado` é quem normalmente detecta que o tempo acabou e encerra a pergunta. Isso foge da regra de que GET não tem efeitos colaterais, mas é seguro repetir a chamada: o resultado depende só do relógio, então dez consultas seguidas produzem o mesmo estado que uma. Em troca, o servidor não precisa de agendadores, e a pergunta encerra no instante certo mesmo que o anfitrião esteja desconectado.
- **Tempo restante, não horário absoluto.** A API devolve `tempoRestanteMs`; o app desconta localmente o tempo decorrido usando o relógio monotônico do aparelho, para uma barra de tempo fluida entre as consultas.
- **Concorrência.** Respostas e ações do anfitrião carregam a sala com bloqueio pessimista (`SELECT ... FOR UPDATE`), então são processadas uma de cada vez. A consulta de estado, feita a cada segundo por todos os aparelhos, é só leitura e trava a sala apenas no instante em que precisa encerrar uma pergunta vencida. Sem isso, as consultas fariam fila umas atrás das outras e esgotariam as conexões com o banco. A restrição única `(jogador, pergunta)` impede respostas duplicadas mesmo em caso de falha.
- **Encerrar pergunta é seguro de repetir.** Se o anfitrião tocar em "Encerrar pergunta" quando ela já encerrou (o tempo acabou ou todos responderam), a API simplesmente devolve o estado atual, sem erro.
- **Sem vazamento de resposta.** Enquanto a pergunta está aberta, o estado não traz a alternativa correta nem a contagem de votos.
- **Erros padronizados.** Todo erro volta no mesmo formato (`timestamp`, `status`, `erro`, `mensagem`, `campos`), produzido por um `@RestControllerAdvice`.
- **Relógio injetável.** Os serviços usam um `Clock` do Spring, o que permite testes determinísticos.

### Organização do código

```
backend/src/main/java/br/edu/quizmultiplayer/api/
├── config/       Clock e dados de demonstração
├── controller/   Endpoints REST (apenas recebem e devolvem DTOs)
├── domain/       Entidades JPA e regras de estado (Sala, StatusSala...)
├── dto/          Records de entrada e saída, com Bean Validation
├── exception/    Exceções de negócio e handler global
├── repository/   Interfaces Spring Data JPA
├── security/     JWT, filtro de autenticação e configuração
└── service/      Regras de negócio (pontuação, partida, quizzes...)

android/app/src/main/java/br/edu/quizmultiplayer/
├── data/         Retrofit, modelos da API, sessão e repositórios
├── di/           Container de dependências (injeção manual)
├── ui/           Uma Activity + ViewModel por tela, agrupadas por funcionalidade
│   └── auth/  editor/  entrar/  inicio/  partida/  quizzes/
└── util/         Cálculos de tempo, eventos únicos, fábrica de ViewModels

android/app/src/main/res/
├── layout/       Telas e itens de lista em XML (ViewBinding)
├── menu/  drawable/  values/  values-night/  xml/
```

## 3. Endpoints da API

| Método | Rota | Autenticação | Descrição |
|---|---|---|---|
| POST | `/api/auth/registro` | — | Cria conta de anfitrião e devolve JWT |
| POST | `/api/auth/login` | — | Autentica e devolve JWT |
| GET | `/api/quizzes` | JWT | Lista os quizzes do usuário |
| GET | `/api/quizzes/{id}` | JWT | Detalha um quiz (com respostas corretas) |
| POST | `/api/quizzes` | JWT | Cria quiz |
| PUT | `/api/quizzes/{id}` | JWT | Atualiza quiz ainda não usado em partidas |
| DELETE | `/api/quizzes/{id}` | JWT | Exclui quiz ainda não usado |
| POST | `/api/salas` | JWT | Abre sala e devolve o código |
| POST | `/api/salas/{codigo}/jogadores` | — | Jogador entra e recebe seu token |
| POST | `/api/salas/{codigo}/iniciar` | JWT | Inicia a partida |
| POST | `/api/salas/{codigo}/encerrar-pergunta` | JWT | Encerra a pergunta antes do tempo |
| GET | `/api/salas/{codigo}/estado` | opcional `X-Jogador-Token` | Estado atual (consultado a cada 1 s) |
| POST | `/api/salas/{codigo}/respostas` | `X-Jogador-Token` | Envia a alternativa escolhida |
| GET | `/api/salas/{codigo}/ranking` | — | Classificação da sala |

Códigos de status usados: 200, 201, 204, 400 (validação), 401 (sem login), 403 (sem permissão), 404, 409 (conflito/estado) e 422 (regra de negócio).

## 4. Como executar

### Pré-requisitos

- **Back-end:** Docker (opção A) **ou** apenas o JDK 17+ (opção B). O projeto inclui o Maven Wrapper (`mvnw`), então não é preciso instalar o Maven.
- **App:** Android Studio (Koala 2024.1 ou mais recente) com SDK 34 e um emulador.

### 4.1 Back-end — opção A: Docker (recomendada)

Na raiz do projeto:

```bash
docker compose up --build
```

Se vocês já tinham rodado uma versão anterior com Docker, apaguem o banco antigo uma vez com `docker compose down -v`, porque algumas colunas mudaram.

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
- um teste de integração que joga uma partida completa pela API com dois jogadores, verificando respostas duplicadas, vazamento da resposta correta e o avanço automático entre as perguntas;
- testes de integração com um relógio controlado pelo teste, que cobrem o tempo restante, a pontuação proporcional ao tempo, a resposta fora do prazo o anfitrião encerrando uma pergunta (inclusive uma que já tinha encerrado) e o intervalo levando à próxima etapa;
- testes do JWT e de que a conta de demonstração não existe fora do perfil `dev`.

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

Testes unitários do app: `./gradlew test`. Eles cobrem as regras isoladas da interface: validação dos formulários e cálculos de tempo.

## 5. Roteiro de demonstração

Com dois emuladores (ou um emulador e um celular):

1. **Aparelho 1:** "Sou anfitrião" → login com `demo@quiz.com` / `123456` → "Abrir sala" no quiz de exemplo. Anote o código.
2. **Aparelho 2:** "Entrar numa sala" → digite o código e um apelido. O nome aparece no lobby do anfitrião.
3. **Aparelho 1:** "Iniciar partida". Os dois veem a mesma pergunta e a mesma contagem.
4. **Aparelho 2:** escolha uma alternativa. Quando todos respondem (ou o tempo acaba), ambos veem o resultado.
5. As perguntas seguintes abrem sozinhas, 5 segundos depois de cada resultado, até o ranking final.

Durante a partida, a tela do app fica sempre ligada. Ainda assim, ao testar com dois emuladores, mantenham os dois visíveis lado a lado: se um emulador for minimizado ou o aparelho for bloqueado, o app para de consultar o servidor e só se atualiza quando volta a ficar visível.

Com um único emulador, é possível simular jogadores pelo terminal com `curl` (ou com Postman/Insomnia).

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
- O app usa Gson, que preenche os campos por reflexão e não valida campos obrigatórios. Uma resposta malformada da API só seria percebida ao usar o campo; uma camada de validação na leitura tornaria isso explícito.
- Quizzes já usados em partidas não podem ser editados (para preservar o histórico de respostas). Para mudar um quiz já jogado, crie um novo.
- Se um jogador fechar o app no meio da partida, as perguntas seguintes esperam o tempo inteiro, porque o encerramento antecipado só acontece quando todos os jogadores da sala respondem.
- O anfitrião não pode encerrar a partida antes da última pergunta; se ele sair, a sala fica parada.
