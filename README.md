# Quiz Multiplayer

Jogo de perguntas e respostas em tempo real. O anfitrião cria quizzes e abre uma sala; os jogadores entram pelo celular com um código curto e respondem ao mesmo tempo. Quem acerta mais rápido pontua mais, e o ranking é atualizado a cada pergunta.

| Camada | Tecnologia |
|---|---|
| Front-end | Android nativo em Java (Views com layouts XML, Material Components, MVVM com ViewModel e LiveData, Retrofit) |
| Back-end | Java 17, Spring Boot 3 (Web, Data JPA, Validation, Security com JWT) |
| Comunicação | API REST com JSON |
| Banco | H2 em memória (desenvolvimento) ou PostgreSQL (Docker) |

   ```bash
   cd backend
   ./mvnw spring-boot:run        # no Windows: mvnw.cmd spring-boot:run
   ```

2. Espere aparecer `Started QuizApiApplication` no terminal.
3. No Android Studio, abra a pasta `android/`, espere o Gradle sincronizar, escolha um emulador e clique em Run.
4. No app, toque em "Sou anfitrião" e entre com `demo@quiz.com` / `123456`.

Os detalhes de cada passo, a execução com Docker e o uso de um celular físico estão na seção 7.

## 1. Funcionalidades

O anfitrião precisa de uma conta. Ele pode:

- Cadastro e login com JWT.
- Criar, editar e excluir quizzes (2 a 4 alternativas por pergunta, tempo de 5 a 120 s).
- Abrir uma sala, acompanhar quem entrou, iniciar a partida e, se quiser, encerrar uma pergunta antes do tempo. O restante da partida segue sozinho.
- Ver, após cada pergunta, quantos votos cada alternativa recebeu.

O jogador não precisa de cadastro. Ele pode:

- Entrar numa sala com o código de 6 caracteres e um apelido.
- Responder às perguntas com contagem regressiva sincronizada com o servidor.
- Quando todos os jogadores conectados respondem, o resultado aparece na hora, sem esperar o fim do tempo. Quem fechou o app (sem requisições há mais de 10 s) não segura mais a pergunta.
- Receber o resultado de cada pergunta (acerto, pontos, posição), que fica 5 segundos na tela de todos, com contagem até a próxima pergunta.
- Ver o ranking final com pódio.

Um acerto imediato vale 1000 pontos e um acerto no último instante vale 500, com os valores intermediários proporcionais ao tempo. Erro ou falta de resposta vale 0. O tempo de resposta é medido pelo servidor, nunca informado pelo app.

- Acerto imediato vale 1000 pontos; acerto no último instante vale 500 (proporcional ao tempo).
- Erro ou falta de resposta vale 0.
- O tempo de resposta é medido **pelo servidor**, nunca informado pelo app.

## 3. Arquitetura

```
┌──────────────────────────┐        HTTP/JSON (REST)        ┌──────────────────────────────┐
│  App Android (Java)      │ ─────────────────────────────▶ │  API Spring Boot             │
│                          │   polling de 1 s no estado     │                              │
│  Activity → ViewModel →  │ ◀───────────────────────────── │  Controller → Service →      │
│  Repository → Retrofit   │                                │  Repository (JPA) → Banco    │
└──────────────────────────┘                                └──────────────────────────────┘
```

O servidor é a fonte da verdade: ele decide qual pergunta está ativa, quanto tempo falta, se a resposta chegou no prazo e quanto ela vale. O app só exibe o estado e envia ações, o que evita trapaças e problemas com relógios diferentes entre celulares.

Cada sala passa pelos estados abaixo. As transições permitidas ficam no `enum StatusSala`, e a entidade `Sala` recusa qualquer outra com uma `NegocioException` de conflito (HTTP 409).

```mermaid
stateDiagram-v2
    [*] --> AGUARDANDO_JOGADORES: anfitrião abre a sala
    AGUARDANDO_JOGADORES --> PERGUNTA_ATIVA: iniciar
    PERGUNTA_ATIVA --> RESULTADO_PERGUNTA: tempo esgotado / todos responderam / anfitrião encerra
    RESULTADO_PERGUNTA --> PERGUNTA_ATIVA: fim do intervalo de 5 s
    RESULTADO_PERGUNTA --> FINALIZADA: fim do intervalo da última pergunta
    FINALIZADA --> [*]
```

## 4. O back-end por dentro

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
├── exception/    NegocioException e o handler global de erros
├── repository/   Interfaces Spring Data JPA
├── security/     JWT, filtro de autenticação e configuração do Spring Security
└── service/      Regras de negócio (pontuação, partida, quizzes...)
```

Os controllers não acessam o banco nem conhecem as entidades: recebem um DTO, chamam um serviço e devolvem outro DTO. As regras que dependem só do estado de uma sala (transições, tempo restante, o que fazer quando o relógio vence) ficam na própria entidade `Sala`; o que envolve várias entidades ou o banco fica nos serviços. A montagem da resposta de estado, que decide o que pode ou não ser mostrado ao app, fica separada no `EstadoSalaAssembler`.

### Modelo de dados

| Entidade | Tabela | Relações e restrições |
|---|---|---|
| `Usuario` | `usuarios` | O anfitrião. E-mail único; a senha é guardada como hash BCrypt |
| `Quiz` | `quizzes` | Pertence a um usuário. Tem perguntas ordenadas pelo campo `ordem` |
| `Pergunta` | `perguntas` | Pertence a um quiz. Tem alternativas ordenadas e o tempo limite em segundos |
| `Alternativa` | `alternativas` | Pertence a uma pergunta e indica se é a correta |
| `Sala` | `salas` | Usa um quiz e tem um anfitrião. Código único de 6 caracteres; guarda o status, a pergunta atual, quando ela começou e quando o resultado começou |
| `Jogador` | `jogadores` | Pertence a uma sala. Token único; o apelido é único dentro da sala |
| `Resposta` | `respostas` | Liga jogador, pergunta e alternativa, com o tempo gasto e os pontos. Única por par (jogador, pergunta) |

Perguntas e alternativas são salvas e removidas junto com o quiz (`cascade = ALL` e `orphanRemoval`). As chaves estrangeiras mais consultadas têm índices próprios (`idx_quizzes_autor`, `idx_perguntas_quiz`, `idx_alternativas_pergunta`, `idx_salas_quiz` e `idx_respostas_pergunta`), porque o PostgreSQL não os cria sozinho.

Um quiz que já foi usado em alguma sala não pode ser editado nem excluído (a API responde 409), porque as respostas guardadas apontam para as perguntas dele.

### Persistência

O esquema é gerado pelo Hibernate (`ddl-auto: update`). O `open-in-view` está desligado, então as associações carregadas sob demanda só são lidas dentro dos serviços, em transações explícitas, e nunca durante a escrita da resposta HTTP. O `default_batch_fetch_size: 50` faz o Hibernate carregar coleções em lotes, o que evita uma consulta por pergunta ao montar um quiz.

A lista de quizzes do anfitrião vem de uma única consulta com `select new ... count(p)`, que já traz o total de perguntas sem carregá-las. Os votos de cada alternativa vêm de uma consulta agrupada que preenche a projeção `ContagemPorAlternativa`.

### Segurança

A autenticação do anfitrião usa JWT assinado com HMAC-SHA256 pela biblioteca JJWT. O token leva o id do usuário como `subject` e o nome numa claim, e vale 12 horas. O `JwtAuthFilter` lê o cabeçalho `Authorization: Bearer ...` e, se o token for válido, registra o id do usuário como principal, que os controllers recebem com `@AuthenticationPrincipal Long usuarioId`.

A API não guarda sessão (`SessionCreationPolicy.STATELESS`) e não usa cookies, por isso a proteção CSRF fica desligada. Sem token válido, as rotas do anfitrião devolvem 401 no mesmo formato JSON dos outros erros, pelo `JsonAuthenticationEntryPoint`. Mesmo com token válido, cada serviço confere se o quiz ou a sala pertence ao usuário e responde 403 se não pertencer.

Os jogadores não têm conta. Ao entrar numa sala, cada um recebe um token aleatório (UUID), que o app envia no cabeçalho `X-Jogador-Token`. As rotas de jogador são públicas no Spring Security, e o próprio serviço confere se o token pertence à sala.

O segredo do JWT vem da variável `JWT_SECRET`. Só o perfil `dev` tem um valor padrão; em qualquer outro perfil, a API se recusa a iniciar se o segredo estiver ausente ou tiver menos de 32 bytes.

### Validação e erros

Os DTOs são `records` com Bean Validation (`@NotBlank`, `@Size`, `@Min`, `@Max`, `@Email`), inclusive nos itens das listas, para que uma alternativa nula volte como 400 e não como erro interno. O apelido é aparado antes de ser validado, então "  a  " não passa como se tivesse 5 caracteres. Regras que dependem de mais de um campo, como "cada pergunta tem exatamente uma alternativa correta", ficam no serviço e respondem 422.

Os erros de negócio usam uma única `NegocioException`, que já carrega o status HTTP e tem métodos de fábrica com nomes claros: `naoEncontrado` (404), `naoAutorizado` (401), `acessoNegado` (403), `conflito` (409) e `regraViolada` (422). O `GlobalExceptionHandler` (`@RestControllerAdvice`) transforma essas e as demais exceções no mesmo formato de resposta:

```json
{
  "timestamp": "2026-11-25T12:00:00Z",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Há campos inválidos na requisição.",
  "campos": { "email": "E-mail inválido." }
}
```

Corpo malformado, cabeçalho ou parâmetro ausente viram 400; violação de restrição do banco vira 409; rota inexistente vira 404; método HTTP errado vira 405; qualquer outra exceção vira 500, com o detalhe registrado só no log do servidor.

As criações de quiz e de sala respondem 201 com o cabeçalho `Location`, e a exclusão de quiz responde 204.

### Tempo e andamento da partida

O servidor não usa timers nem threads agendadas. A sala guarda apenas quando a etapa atual começou: a pergunta ou o intervalo de resultado. A cada consulta de estado, `Sala.atualizarPeloRelogio` verifica se o prazo passou e faz a transição vencida: encerra a pergunta cujo tempo acabou ou, terminado o intervalo de 5 segundos (`Sala.INTERVALO_ENTRE_PERGUNTAS`), abre a próxima pergunta ou finaliza a partida.

Por isso o `GET /estado` pode alterar o estado da sala, o que foge da regra de que GET não tem efeitos colaterais. É seguro repetir a chamada: o resultado depende só do relógio, então dez consultas seguidas produzem o mesmo estado que uma. Em troca, a partida avança no momento certo mesmo que o anfitrião esteja desconectado.

O intervalo entre perguntas existe para que todos os aparelhos recebam o resultado antes da pergunta seguinte, mesmo consultando o servidor só uma vez por segundo. Quem conduz o ritmo é o relógio do servidor, e não um toque do anfitrião.

A API devolve o tempo como `tempoRestanteMs` (da pergunta ou do intervalo), e não como um horário absoluto. Entre uma consulta e outra, o app desconta o tempo que passou usando o relógio monotônico do aparelho, o que mantém a contagem fluida sem depender do relógio do celular estar certo.

Todos os serviços recebem um `java.time.Clock` por injeção. Nos testes, ele é trocado por um relógio que só anda quando o teste manda, o que torna as regras de tempo verificáveis com valores exatos.

### Concorrência

Respostas e ações do anfitrião carregam a sala com bloqueio pessimista (`SELECT ... FOR UPDATE`, pelo `@Lock(PESSIMISTIC_WRITE)` do Spring Data), então são processadas uma de cada vez. A consulta de estado, feita a cada segundo por todos os aparelhos, é só leitura; ela trava a sala apenas quando precisa fazer uma transição vencida, e nesse caso relê a sala depois de obter a trava, porque outra consulta pode ter feito a transição enquanto esperava. Sem isso, as consultas fariam fila umas atrás das outras e esgotariam as conexões com o banco.

A restrição única `(jogador, pergunta)` na tabela de respostas impede respostas duplicadas mesmo que duas requisições cheguem juntas. Se o anfitrião tocar em "Encerrar pergunta" quando ela já encerrou, a API devolve o estado atual, sem erro.

Enquanto a pergunta está aberta, o estado não traz a alternativa correta nem a contagem de votos; os dois só aparecem no resultado.

### Pontuação e código da sala

A pontuação é calculada no `PontuacaoService` como `1000 × (1 − t / limite / 2)`, arredondada, em que `t` é o tempo gasto limitado ao intervalo entre 0 e o tempo limite.

O código da sala tem 6 caracteres sorteados com `SecureRandom` de um alfabeto sem caracteres que se confundem (sem 0, O, 1 e I). Se o código sorteado já existir, o serviço tenta de novo, até 10 vezes.

### Perfis e dados de demonstração

Sem configuração, a API usa o perfil `dev` (`application-dev.yml`), que traz o segredo de desenvolvimento e cria na primeira execução o usuário `demo@quiz.com`, senha `123456`, com o quiz "Conhecimentos Gerais" de 5 perguntas. Fora do perfil `dev`, essa conta não é criada, porque a senha é pública.

O banco é escolhido por variáveis de ambiente (`DB_URL`, `DB_USER`, `DB_PASSWORD`). Sem elas, a API usa H2 em memória; o Docker Compose as define para usar o PostgreSQL.

## 5. O app Android

```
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

Cada tela tem uma Activity, que só desenha, e um ViewModel, que guarda o estado e sobrevive à rotação. Os repositórios chamam a API pelo Retrofit e entregam à tela um `Resultado` com os dados ou com uma mensagem de erro já pronta para exibir. Na tela da partida, o ViewModel consulta o estado a cada segundo enquanto a tela está visível, e a tela fica sempre ligada durante o jogo.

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

## 7. Como executar

Para o back-end, é preciso ter o Docker (opção A) ou apenas o JDK 17 ou mais recente (opção B); o Maven Wrapper dispensa a instalação do Maven. Para o app, é preciso o Android Studio (Koala 2024.1 ou mais recente) com o SDK 34 e um emulador.

A API precisa estar rodando antes de abrir o app, porque todas as telas dependem dela. A ordem é: subir o back-end (7.1 ou 7.2), conferir que ele respondeu (7.3) e só então rodar o app (7.5).

### 7.1 Back-end com Docker

Na raiz do projeto:

```bash
docker compose up --build
```

Se vocês já tinham rodado uma versão anterior com Docker, apaguem o banco antigo uma vez com `docker compose down -v`, porque algumas colunas mudaram.

Isso compila a API dentro do container, sobe o PostgreSQL e expõe a API em `http://localhost:8080`.

Se vocês já tinham rodado uma versão anterior com Docker, apaguem o banco antigo uma vez com `docker compose down -v`, porque algumas colunas mudaram.

### 7.2 Back-end só com o JDK, usando H2 em memória

```bash
cd backend
./mvnw spring-boot:run        # no Windows: mvnw.cmd spring-boot:run
```

Na primeira execução, o wrapper baixa o Maven e as dependências, o que pode levar alguns minutos. A API está pronta quando o terminal mostra `Started QuizApiApplication`. Para parar, use Ctrl+C; os dados ficam em memória e se perdem ao encerrar.

Também dá para abrir a pasta `backend` no IntelliJ IDEA e executar a classe `QuizApiApplication`.

Para rodar fora do perfil `dev`:

```bash
SPRING_PROFILES_ACTIVE=prod JWT_SECRET="um-segredo-aleatorio-com-32-caracteres-ou-mais" ./mvnw spring-boot:run
```

### 7.3 Conferir se a API está no ar

Com a API rodando no perfil `dev` (o padrão), um login com a conta de demonstração deve devolver um JSON com o campo `token`:

```bash
curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"demo@quiz.com","senha":"123456"}'
```

Se o `curl` não conseguir conectar, a API não está rodando ou está em outra porta. A porta padrão é a 8080.

### 7.4 Testes do back-end

```bash
cd backend
./mvnw test
```

Os testes cobrem:

- a pontuação, a máquina de estados e as regras de tempo da sala, incluindo a sala sendo conduzida pelo relógio do início ao fim (testes unitários);
- o JWT (token válido, expirado, adulterado e segredo fraco) e a ausência da conta de demonstração fora do perfil `dev`;
- uma partida completa pela API com dois jogadores, verificando respostas duplicadas, vazamento da resposta correta e o avanço automático entre as perguntas;
- com o relógio controlado pelo teste, o tempo restante, a pontuação proporcional ao tempo, a resposta fora do prazo, o anfitrião encerrando uma pergunta (inclusive uma que já tinha encerrado) e o intervalo levando à próxima etapa.

- testes unitários da pontuação, da máquina de estados, das regras de tempo da sala e do JWT (expiração, adulteração e segredo fraco);
- um teste de integração que joga uma partida completa pela API com dois jogadores, verificando respostas duplicadas, vazamento da resposta correta e o avanço automático entre as perguntas;
- testes de integração com um relógio controlado pelo teste, que cobrem o tempo restante, a pontuação proporcional ao tempo, a resposta fora do prazo o anfitrião encerrando uma pergunta (inclusive uma que já tinha encerrado) e o intervalo levando à próxima etapa;
- testes do JWT e de que a conta de demonstração não existe fora do perfil `dev`.

1. No Android Studio, use File › Open e selecione a pasta `android/`. Aguarde o Gradle sincronizar; na primeira vez, ele baixa o Gradle e as dependências.
2. Se ainda não houver um emulador, crie um em Device Manager, com uma imagem do Android 7.0 (API 24) ou mais recente.
3. Com a API rodando, escolha o emulador na barra superior e clique em Run.

O app usa `http://10.0.2.2:8080/`, que é o endereço do computador visto de dentro do emulador.

Para usar um celular físico, ele precisa estar na mesma rede Wi-Fi que o computador. Descubra o IP do computador nessa rede (no Windows, com `ipconfig`; no Linux e no macOS, com `ip addr` ou `ifconfig`), troque o endereço em `android/gradle.properties` e rode o app de novo:

```properties
apiBaseUrl=http://192.168.0.10:8080/
```

Se o celular não conseguir conectar, verifique se o firewall do computador libera a porta 8080 para a rede local.

HTTP sem criptografia só é permitido no build de debug (veja `app/src/debug/res/xml/network_security_config.xml`). O build de release aceita apenas HTTPS.

Para gerar o APK pela linha de comando, rode `cd android && ./gradlew assembleDebug` (no Windows, `gradlew.bat assembleDebug`). O Gradle Wrapper baixa a versão certa do Gradle na primeira execução; é preciso ter o Android SDK instalado (o Android Studio já instala) e a variável `ANDROID_HOME` ou o arquivo `local.properties` apontando para ele.

Os testes do app (`./gradlew test`) cobrem a validação dos formulários e os cálculos de tempo.

Testes unitários do app: `./gradlew test`. Eles cobrem as regras isoladas da interface: validação dos formulários e cálculos de tempo.

Com dois emuladores, ou um emulador e um celular:

1. No aparelho 1, toque em "Sou anfitrião", entre com `demo@quiz.com` / `123456` e toque em "Abrir sala" no quiz de exemplo. Anote o código.
2. No aparelho 2, toque em "Entrar numa sala" e digite o código e um apelido. O nome aparece no lobby do anfitrião.
3. No aparelho 1, toque em "Iniciar partida". Os dois aparelhos veem a mesma pergunta e a mesma contagem.
4. No aparelho 2, escolha uma alternativa. Quando todos respondem, ou o tempo acaba, os dois veem o resultado.
5. As perguntas seguintes abrem sozinhas, 5 segundos depois de cada resultado, até o ranking final.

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

## 9. Limitações e próximos passos

- A sincronização usa *polling* de 1 segundo, simples e totalmente REST. Uma evolução natural seria WebSocket ou Server-Sent Events para enviar mudanças instantaneamente e reduzir requisições.
- O esquema do banco é gerado pelo Hibernate (`ddl-auto: update`). Em produção, o ideal seria versionar com Flyway.
- O token do anfitrião fica em `SharedPreferences` sem criptografia. Para produção, o ideal é guardá-lo protegido por uma chave do Android Keystore.
- O app usa Gson, que preenche os campos por reflexão e não valida campos obrigatórios. Uma resposta malformada da API só seria percebida ao usar o campo; uma camada de validação na leitura tornaria isso explícito.
- Quizzes já usados em partidas não podem ser editados (para preservar o histórico de respostas). Para mudar um quiz já jogado, crie um novo.
- Se um jogador fechar o app no meio da partida, as perguntas seguintes esperam o tempo inteiro, porque o encerramento antecipado só acontece quando todos os jogadores da sala respondem.
- O anfitrião não pode encerrar a partida antes da última pergunta; se ele sair, a sala fica parada.
