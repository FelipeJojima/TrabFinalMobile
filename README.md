# Quiz Multiplayer

**Trabalho Final – Desenvolvimento Mobile**

- **Integrantes:** Felipe Kenji Nishioka Jojima e Vinicius Giroti
- **Professor(a):** Allan Rodrigo Leite

## 1. Introdução

Este trabalho apresenta o desenvolvimento de um jogo de perguntas e respostas multiplayer em tempo real. Um anfitrião cria quizzes e abre uma sala. Os jogadores entram pelo celular usando um código curto e respondem às perguntas ao mesmo tempo. Quem acerta mais rápido ganha mais pontos, e o ranking é atualizado a cada pergunta.

O sistema é composto por duas partes que se comunicam por HTTP com JSON:

- um **aplicativo Android** nativo, escrito em Java;
- uma **API REST** em Java com Spring Boot e banco de dados PostgreSQL.

## 2. Objetivos

- Desenvolver um aplicativo Android completo, com várias telas, consumo de API e atualização periódica de dados.
- Construir um back-end próprio, com autenticação, persistência e regras de negócio.
- Tratar problemas típicos de aplicações multiusuário, como sincronização de tempo entre aparelhos e requisições simultâneas.

## 3. Funcionalidades

**Anfitrião** (precisa de conta):

- cadastro e login;
- criação, edição e exclusão de quizzes (2 a 4 alternativas por pergunta, tempo de 5 a 120 segundos);
- abertura de sala, acompanhamento dos jogadores que entraram e início da partida;
- encerramento de uma pergunta antes do tempo;
- visualização dos votos em cada alternativa após cada pergunta.

**Jogador** (não precisa de cadastro):

- entrada na sala com o código de 6 caracteres e um apelido;
- resposta às perguntas com contagem regressiva sincronizada com o servidor;
- visualização do resultado de cada pergunta (acerto, pontos e posição);
- ranking final com pódio.

**Pontuação:** um acerto imediato vale 1000 pontos e um acerto no último instante vale 500, com valores intermediários proporcionais ao tempo gasto. Erro ou ausência de resposta vale 0.

## 4. Tecnologias utilizadas

- **Back-end:** Java 17, Spring Boot 3 (Web, Data JPA, Validation, Security), JWT (JJWT) e BCrypt.
- **Banco de dados:** PostgreSQL.
- **Aplicativo:** Java, layouts XML com ViewBinding, Material Components, ViewModel e LiveData.
- **Comunicação:** Retrofit e OkHttp.
- **Build e testes:** Maven e Gradle (ambos via wrapper), JUnit.

## 5. Arquitetura

O **servidor** decide qual pergunta está ativa, quanto tempo falta, se a resposta chegou no prazo e quanto ela vale. O aplicativo apenas exibe o estado recebido e envia as ações do usuário. Essa escolha evita trapaças e problemas causados por relógios diferentes entre os celulares.

**Back-end.** Segue a divisão em camadas `controller → service → repository`. Os controllers apenas recebem e devolvem DTOs. As regras de negócio ficam nos serviços e na entidade `Sala`, que controla os estados da partida (aguardando jogadores, pergunta ativa, resultado da pergunta e finalizada).

**Aplicativo.** Segue o padrão MVVM: cada tela tem uma Activity, responsável apenas pela interface, e um ViewModel, que guarda o estado e sobrevive à rotação da tela. Os repositórios fazem as chamadas à API pelo Retrofit.

**Comunicação durante a partida.** Toda a comunicação é feita por requisições HTTP com JSON. O servidor não envia mensagens por conta própria, então os aparelhos consultam o estado da sala a cada segundo (*polling*):

1. O jogador entra na sala com o código e um apelido e recebe um token, que identifica as próximas requisições dele.
2. O anfitrião inicia a partida e, a partir daí, o app de cada participante consulta `GET /estado` a cada segundo. A resposta traz a etapa atual, a pergunta e o tempo restante.
3. Quando o jogador escolhe uma alternativa, o app envia a resposta. O servidor confere se ela chegou no prazo e calcula os pontos.
4. Quando o tempo acaba, ou quando todos já responderam, a próxima consulta de estado traz o resultado da pergunta. Após 5 segundos, as consultas passam a trazer a pergunta seguinte.
5. Ao final, o app busca o ranking para mostrar o pódio.

## 6. Principais decisões de implementação

- **Controle do tempo:** o servidor não usa timers. A sala guarda o momento em que a etapa atual começou e, a cada consulta de estado, verifica se o prazo já passou para avançar a partida. Assim o jogo continua mesmo que o anfitrião se desconecte.
- **Sincronização no app:** a API informa o tempo restante em milissegundos, e o aplicativo faz a contagem regressiva localmente entre uma consulta e outra.
- **Autenticação:** o anfitrião usa um token JWT válido por 12 horas. Os jogadores recebem um token aleatório ao entrar na sala.
- **Segurança do segredo JWT:** o segredo é gerado automaticamente na primeira execução e guardado no banco criptografado com AES-256-GCM.
- **Concorrência:** as ações que alteram a sala usam bloqueio no banco (`SELECT ... FOR UPDATE`), e uma restrição única impede que o mesmo jogador responda duas vezes à mesma pergunta.
- **Tratamento de erros:** todos os erros da API seguem o mesmo formato JSON, com o código HTTP adequado (400, 401, 403, 404, 409 ou 422).

## 7. Endpoints da API

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/auth/registro` | Cadastra um anfitrião |
| POST | `/api/auth/login` | Faz login e devolve o token |
| GET | `/api/quizzes` | Lista os quizzes do anfitrião |
| GET | `/api/quizzes/{id}` | Detalha um quiz |
| POST | `/api/quizzes` | Cria um quiz |
| PUT | `/api/quizzes/{id}` | Atualiza um quiz |
| DELETE | `/api/quizzes/{id}` | Exclui um quiz |
| POST | `/api/salas` | Abre uma sala |
| POST | `/api/salas/{codigo}/jogadores` | Jogador entra na sala |
| POST | `/api/salas/{codigo}/iniciar` | Inicia a partida |
| POST | `/api/salas/{codigo}/encerrar-pergunta` | Encerra a pergunta atual |
| GET | `/api/salas/{codigo}/estado` | Consulta o estado da sala |
| POST | `/api/salas/{codigo}/respostas` | Envia uma resposta |
| GET | `/api/salas/{codigo}/ranking` | Consulta o ranking |

## 8. Como executar

O código-fonte está na pasta `quiz-multiplayer/`, e os comandos abaixo partem dela.

**Pré-requisitos:** JDK 17 ou mais recente, PostgreSQL e Android Studio com o SDK 34.

**1. Preparar o banco** (apenas na primeira vez). No `psql`, como administrador:

```sql
CREATE USER quiz WITH PASSWORD 'quiz';
CREATE DATABASE quiz OWNER quiz;
CREATE DATABASE quiz_test OWNER quiz;
```

As tabelas são criadas automaticamente pela API.

**2. Iniciar a API:**

```bash
cd backend
./mvnw spring-boot:run        # no Windows: mvnw.cmd spring-boot:run
```

A API está pronta quando aparece `Started QuizApiApplication` no terminal. Na primeira execução é criada uma conta de demonstração (`demo@quiz.com` / `123456`) com um quiz de exemplo.

**3. Executar o aplicativo:** no Android Studio, abra a pasta `android/`, aguarde a sincronização do Gradle, escolha um emulador e clique em *Run*.

Para usar um celular físico, conecte-o à mesma rede Wi-Fi do computador e altere o endereço da API em `android/gradle.properties`:

```properties
apiBaseUrl=http://<IP-do-computador>:8080/
```

Ou utilize um cabo para conectar o celular físico ao computador, podendo manter o endereço da API em `android/gradle.properties`:
```properties
apiBaseUrl=http://<IP-localhost>:8080/
```

## 9. Considerações finais

O trabalho resultou em um jogo multiplayer funcional, com aplicativo Android e API próprios. Os principais desafios foram manter todos os aparelhos sincronizados durante a partida e garantir que a pontuação fosse justa, o que levou à decisão de concentrar no servidor o controle do tempo e todas as regras do jogo. Além disso, o desafio em estabelecer a conexão com o Android Studio também deve ser destacada.
