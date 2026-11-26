# Quiz Multiplayer – Documentação técnica

**Trabalho Final – Desenvolvimento Mobile**

- **Integrantes:** Felipe Kenji Nishioka Jojima e Vinicius Giroti
- **Professor(a):** Allan Rodrigo Leite

Este documento complementa o [README principal](../README.md), que apresenta o trabalho, as funcionalidades, as tecnologias e os passos básicos de execução. Aqui estão os detalhes de implementação do back-end e do aplicativo, a referência completa da API e as opções de configuração.

## 1. Organização do código

O projeto tem duas pastas independentes: `backend/` (API Spring Boot, build com Maven) e `android/` (aplicativo, build com Gradle).

**Back-end** – pacotes em `backend/src/main/java/br/edu/quizmultiplayer/api/`:

| Pacote | Conteúdo |
|---|---|
| `config` | `Clock` da aplicação e dados de demonstração |
| `controller` | Endpoints REST, que apenas recebem e devolvem DTOs |
| `domain` | Entidades JPA e regras de estado (`Sala`, `StatusSala`...) |
| `dto` | Records de entrada e saída, com Bean Validation |
| `exception` | `NegocioException` e o tratamento global de erros |
| `repository` | Interfaces Spring Data JPA |
| `security` | JWT, filtro de autenticação e configuração do Spring Security |
| `service` | Regras de negócio (pontuação, partida, quizzes...) |

**Aplicativo** – pacotes em `android/app/src/main/java/br/edu/quizmultiplayer/`:

| Pacote | Conteúdo |
|---|---|
| `data` | Retrofit, modelos da API, sessão e repositórios |
| `di` | Container de dependências (injeção manual) |
| `ui` | Uma Activity e um ViewModel por tela, agrupados em `auth`, `editor`, `entrar`, `inicio`, `partida` e `quizzes` |
| `util` | Cálculos de tempo, eventos únicos e fábrica de ViewModels |

## 2. Back-end

### 2.1 Responsabilidades das camadas

Os controllers não acessam o banco nem conhecem as entidades: recebem um DTO, chamam um serviço e devolvem outro DTO. As regras que dependem apenas do estado de uma sala (transições, tempo restante, o que fazer quando o prazo vence) ficam na própria entidade `Sala`; o que envolve várias entidades ou o banco fica nos serviços. A montagem da resposta de estado, que decide o que pode ou não ser mostrado ao app, fica no `EstadoSalaAssembler`.

### 2.2 Estados da sala

As transições permitidas ficam no `enum StatusSala`, e a entidade `Sala` recusa qualquer outra com uma `NegocioException` de conflito (HTTP 409):

| De | Para | Quando |
|---|---|---|
| `AGUARDANDO_JOGADORES` | `PERGUNTA_ATIVA` | O anfitrião inicia a partida |
| `PERGUNTA_ATIVA` | `RESULTADO_PERGUNTA` | O tempo acaba, todos respondem ou o anfitrião encerra a pergunta |
| `RESULTADO_PERGUNTA` | `PERGUNTA_ATIVA` | Fim do intervalo de 5 s, se houver próxima pergunta |
| `RESULTADO_PERGUNTA` | `FINALIZADA` | Fim do intervalo da última pergunta |

### 2.3 Modelo de dados

| Entidade | Tabela | Relações e restrições |
|---|---|---|
| `Usuario` | `usuarios` | O anfitrião. E-mail único; a senha é guardada como hash BCrypt |
| `Quiz` | `quizzes` | Pertence a um usuário. Tem perguntas ordenadas pelo campo `ordem` |
| `Pergunta` | `perguntas` | Pertence a um quiz. Tem alternativas ordenadas e o tempo limite em segundos |
| `Alternativa` | `alternativas` | Pertence a uma pergunta e indica se é a correta |
| `Sala` | `salas` | Usa um quiz e tem um anfitrião. Código único de 6 caracteres; guarda o status, a pergunta atual e quando a etapa atual começou |
| `Jogador` | `jogadores` | Pertence a uma sala. Token único; apelido único dentro da sala |
| `Resposta` | `respostas` | Liga jogador, pergunta e alternativa, com o tempo gasto e os pontos. Única por par (jogador, pergunta) |
| `SegredoArmazenado` | `segredos` | Segredos da aplicação, sempre criptografados. Hoje guarda apenas o segredo do JWT |

Perguntas e alternativas são salvas e removidas junto com o quiz (`cascade = ALL` e `orphanRemoval`). Um quiz que já foi usado em alguma sala não pode ser editado nem excluído (409), porque as respostas guardadas apontam para as perguntas dele.

### 2.4 Persistência

- O esquema é gerado pelo Hibernate (`ddl-auto: update`).
- O `open-in-view` está desligado: as associações *lazy* só são lidas dentro dos serviços, em transações explícitas.
- `default_batch_fetch_size: 50` carrega coleções em lotes, evitando uma consulta por pergunta ao montar um quiz.
- As chaves estrangeiras mais consultadas têm índices próprios (`idx_quizzes_autor`, `idx_perguntas_quiz`, `idx_alternativas_pergunta`, `idx_salas_quiz`, `idx_respostas_pergunta`), pois o PostgreSQL não os cria automaticamente.
- A lista de quizzes usa uma única consulta com `select new ... count(p)`, e a contagem de votos usa uma consulta agrupada com a projeção `ContagemPorAlternativa`.

### 2.5 Segurança

**Anfitrião.** JWT assinado com HMAC-SHA256 (JJWT), com o id do usuário no `subject`, o nome numa claim e validade de 12 horas. O `JwtAuthFilter` lê o cabeçalho `Authorization: Bearer ...` e registra o id como principal, recebido nos controllers com `@AuthenticationPrincipal Long usuarioId`. A API é *stateless* e não usa cookies, por isso o CSRF está desligado. Sem token válido, a resposta é 401 (pelo `JsonAuthenticationEntryPoint`); com token válido, cada serviço ainda confere se o recurso pertence ao usuário e responde 403 se não pertencer.

**Jogador.** Ao entrar numa sala, recebe um token aleatório (UUID), enviado no cabeçalho `X-Jogador-Token`. As rotas de jogador são públicas no Spring Security, e o serviço confere se o token pertence à sala.

**Segredo do JWT.** Na primeira inicialização, o `GerenciadorSegredoJwt` gera 32 bytes com `SecureRandom`, criptografa com AES-256-GCM (`CriptografiaAes`) e grava na tabela `segredos`. Nas inicializações seguintes, o valor é lido e descriptografado. O segredo nunca aparece no repositório, não fica legível no banco e se mantém entre reinícios. Cada criptografia usa um IV aleatório, guardado junto com o valor, e o GCM detecta qualquer alteração: se o valor ou a chave mestra forem outros, a API se recusa a iniciar.

**Chave mestra.** Vem da variável `CHAVE_MESTRA` (32 bytes em Base64) e nunca é gravada no banco. Só o perfil `dev` tem uma chave padrão; nos demais, a API não inicia sem ela. Para gerar uma chave: `openssl rand -base64 32`. Se a chave for perdida, basta executar `DELETE FROM segredos WHERE nome = 'jwt';`: um novo segredo é gerado na próxima inicialização e os anfitriões precisam fazer login novamente.

### 2.6 Validação e erros

Os DTOs são `records` com Bean Validation (`@NotBlank`, `@Size`, `@Min`, `@Max`, `@Email`), aplicada também aos itens das listas. O apelido é aparado antes da validação. Regras que envolvem mais de um campo, como "cada pergunta tem exatamente uma alternativa correta", ficam nos serviços e respondem 422.

Os erros de negócio usam a `NegocioException`, com métodos de fábrica `naoEncontrado` (404), `naoAutorizado` (401), `acessoNegado` (403), `conflito` (409) e `regraViolada` (422). O `GlobalExceptionHandler` converte todas as exceções para o mesmo formato:

```json
{
  "timestamp": "2026-11-25T12:00:00Z",
  "status": 400,
  "erro": "Bad Request",
  "mensagem": "Há campos inválidos na requisição.",
  "campos": { "email": "E-mail inválido." }
}
```

Corpo malformado ou parâmetro ausente geram 400; violação de restrição do banco, 409; rota inexistente, 404; método errado, 405; qualquer outra exceção, 500, com o detalhe registrado apenas no log do servidor.

### 2.7 Tempo e andamento da partida

O servidor não usa timers nem threads agendadas. A sala guarda apenas quando a etapa atual começou (a pergunta ou o intervalo de resultado). A cada consulta de estado, `Sala.atualizarPeloRelogio` verifica se o prazo venceu e faz a transição correspondente; o intervalo entre perguntas é `Sala.INTERVALO_ENTRE_PERGUNTAS` (5 s).

Por isso o `GET /estado` pode alterar a sala, o que foge da convenção de que GET não tem efeitos colaterais. A chamada continua idempotente, pois o resultado depende apenas do relógio: dez consultas seguidas produzem o mesmo estado que uma.

A API informa o tempo como `tempoRestanteMs`, e não como um horário absoluto. Entre consultas, o app desconta o tempo decorrido com o relógio monotônico do aparelho, sem depender de o relógio do celular estar certo.

### 2.8 Concorrência

Respostas e ações do anfitrião carregam a sala com bloqueio pessimista (`@Lock(PESSIMISTIC_WRITE)`, que gera `SELECT ... FOR UPDATE`), sendo processadas uma de cada vez. A consulta de estado é apenas leitura; ela só trava a sala quando precisa fazer uma transição vencida e, nesse caso, relê a sala após obter a trava, pois outra consulta pode ter feito a transição antes. Sem isso, as consultas de todos os aparelhos fariam fila e esgotariam as conexões com o banco.

A restrição única `(jogador, pergunta)` impede respostas duplicadas mesmo com requisições simultâneas. Encerrar uma pergunta que já encerrou apenas devolve o estado atual. Enquanto a pergunta está aberta, o estado não traz a alternativa correta nem a contagem de votos.

### 2.9 Pontuação e código da sala

A pontuação é calculada no `PontuacaoService` como `1000 × (1 − t / limite / 2)`, arredondada, em que `t` é o tempo gasto limitado entre 0 e o tempo limite. O tempo é sempre medido pelo servidor.

O código da sala tem 6 caracteres sorteados com `SecureRandom` de um alfabeto sem caracteres ambíguos (sem 0, O, 1 e I). Em caso de colisão, o sorteio é repetido até 10 vezes.

### 2.10 Perfis e configuração

| Variável | Uso | Obrigatória fora do `dev` |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Perfil ativo (padrão: `dev`) | — |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexão com o PostgreSQL | Sim |
| `CHAVE_MESTRA` | Chave AES do segredo do JWT | Sim |

O perfil `dev` usa o PostgreSQL local (`localhost:5432`, banco `quiz`, usuário e senha `quiz`) e cria a conta `demo@quiz.com` / `123456` com o quiz "Conhecimentos Gerais". Fora do `dev`, essa conta não é criada, porque a senha é pública. Exemplo de execução em outro perfil:

```bash
SPRING_PROFILES_ACTIVE=prod \
DB_URL=jdbc:postgresql://localhost:5432/quiz DB_USER=quiz DB_PASSWORD=quiz \
CHAVE_MESTRA="$(openssl rand -base64 32)" \
./mvnw spring-boot:run
```

## 3. Aplicativo Android

Cada tela tem uma Activity, que apenas desenha, e um ViewModel, que guarda o estado e sobrevive à rotação. As dependências são montadas manualmente no pacote `di`. Os repositórios chamam a API pelo Retrofit e entregam à tela um `Resultado` com os dados ou com uma mensagem de erro pronta para exibir.

Na tela da partida, o `PartidaViewModel` consulta o estado a cada segundo enquanto a tela está visível e faz uma consulta imediata após cada ação (iniciar, responder, encerrar pergunta), para que a interface reaja sem esperar o próximo ciclo. A tela permanece ligada durante o jogo.

Falhas de rede são registradas no Logcat com a tag `QuizApi`, com a rota e o motivo técnico. O aviso de conexão instável só aparece após 3 falhas seguidas.

**Endereço da API.** Definido por `apiBaseUrl` em `android/gradle.properties` (padrão `http://127.0.0.1:8080/`) e exposto ao código como `BuildConfig.API_BASE_URL`. Antes de cada build, a tarefa Gradle `setupAdbReverse` executa `adb reverse tcp:8080 tcp:8080` em todos os dispositivos conectados, fazendo o `127.0.0.1:8080` do aparelho apontar para a API no computador. Isso funciona tanto em emuladores quanto em celulares ligados por USB. Para usar um celular pela rede Wi-Fi, troque `apiBaseUrl` pelo IP do computador e libere a porta 8080 no firewall.

O tráfego HTTP sem criptografia é permitido por `res/xml/network_security_config.xml`.

Para gerar o APK pela linha de comando, use `./gradlew assembleDebug` dentro de `android/`; é preciso ter o Android SDK instalado e `ANDROID_HOME` ou `local.properties` apontando para ele.

## 4. Referência da API

| Método | Rota | Autenticação | Descrição |
|---|---|---|---|
| POST | `/api/auth/registro` | — | Cria conta de anfitrião e devolve JWT |
| POST | `/api/auth/login` | — | Autentica e devolve JWT |
| GET | `/api/quizzes` | JWT | Lista os quizzes do usuário |
| GET | `/api/quizzes/{id}` | JWT | Detalha um quiz (com respostas corretas) |
| POST | `/api/quizzes` | JWT | Cria quiz (201 + `Location`) |
| PUT | `/api/quizzes/{id}` | JWT | Atualiza quiz ainda não usado em partidas |
| DELETE | `/api/quizzes/{id}` | JWT | Exclui quiz ainda não usado (204) |
| POST | `/api/salas` | JWT | Abre sala e devolve o código (201 + `Location`) |
| POST | `/api/salas/{codigo}/jogadores` | — | Jogador entra e recebe seu token |
| POST | `/api/salas/{codigo}/iniciar` | JWT | Inicia a partida |
| POST | `/api/salas/{codigo}/encerrar-pergunta` | JWT | Encerra a pergunta antes do tempo |
| GET | `/api/salas/{codigo}/estado` | `X-Jogador-Token` opcional | Estado atual (consultado a cada 1 s) |
| POST | `/api/salas/{codigo}/respostas` | `X-Jogador-Token` | Envia a alternativa escolhida |
| GET | `/api/salas/{codigo}/ranking` | — | Classificação da sala |

Para conferir se a API está no ar, faça login com a conta de demonstração; a resposta deve conter o campo `token`:

```bash
curl -X POST http://localhost:8080/api/auth/login \
     -H "Content-Type: application/json" \
     -d '{"email":"demo@quiz.com","senha":"123456"}'
```
