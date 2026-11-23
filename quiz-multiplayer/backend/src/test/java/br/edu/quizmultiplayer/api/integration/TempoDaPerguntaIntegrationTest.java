package br.edu.quizmultiplayer.api.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.edu.quizmultiplayer.api.support.RelogioAjustavel;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

/** Regras que dependem do tempo, testadas com um relógio que só anda quando o teste manda. */
@SpringBootTest(properties = "app.seed.enabled=false")
@AutoConfigureMockMvc
@Import(TempoDaPerguntaIntegrationTest.RelogioDeTeste.class)
class TempoDaPerguntaIntegrationTest extends ApiIntegrationTest {

    @TestConfiguration
    static class RelogioDeTeste {
        @Bean
        @Primary
        RelogioAjustavel relogioAjustavel() {
            return new RelogioAjustavel(Instant.now());
        }
    }

    @Autowired
    private RelogioAjustavel relogio;

    private record Partida(String jwt, String codigo, long certa, long errada, String tokenBia, String tokenCaio) {
    }

    /** Quiz de uma pergunta de 10 segundos, sala aberta, dois jogadores e partida iniciada. */
    private Partida iniciarPartida(String email) throws Exception {
        return iniciarPartida(email, 10);
    }

    private Partida iniciarPartida(String email, int segundosDaPergunta) throws Exception {
        String jwt = registrar(email);
        JsonNode quiz = executar(post("/api/quizzes"), jwt, null, Map.of("titulo", "Cronometrado",
                "perguntas", List.of(pergunta("2 + 2?", segundosDaPergunta, "4", "5"))), 201);
        String codigo = executar(post("/api/salas"), jwt, null, Map.of("quizId", quiz.get("id").asLong()), 201)
                .get("codigo").asText();
        String bia = entrarNaSala(codigo, "Bia");
        String caio = entrarNaSala(codigo, "Caio");
        executar(post("/api/salas/{c}/iniciar", codigo), jwt, null, null, 200);
        return new Partida(jwt, codigo,
                quiz.at("/perguntas/0/alternativas/0/id").asLong(),
                quiz.at("/perguntas/0/alternativas/1/id").asLong(), bia, caio);
    }

    @Test
    void tempoRestanteAcompanhaORelogioDoServidor() throws Exception {
        Partida partida = iniciarPartida("relogio@teste.com");
        relogio.avancar(Duration.ofSeconds(3));

        JsonNode estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200);
        assertThat(estado.get("tempoRestanteMs").asLong()).isEqualTo(7_000);
    }

    @Test
    void respostaNaMetadeDoTempoValeSetecentosECinquenta() throws Exception {
        Partida partida = iniciarPartida("metade@teste.com");
        relogio.avancar(Duration.ofSeconds(5));
        executar(post("/api/salas/{c}/respostas", partida.codigo()), null, partida.tokenBia(),
                Map.of("alternativaId", partida.certa()), 200);

        relogio.avancar(Duration.ofSeconds(6));
        JsonNode estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, partida.tokenBia(), null, 200);
        assertThat(estado.at("/minhaResposta/pontos").asInt()).isEqualTo(750);
    }

    @Test
    void respostaAposOPrazoEhRecusadaEAPerguntaEncerra() throws Exception {
        Partida partida = iniciarPartida("atraso@teste.com");
        relogio.avancar(Duration.ofSeconds(11));

        JsonNode erro = executar(post("/api/salas/{c}/respostas", partida.codigo()), null, partida.tokenCaio(),
                Map.of("alternativaId", partida.errada()), 422);
        assertThat(erro.get("mensagem").asText()).contains("Tempo esgotado");

        JsonNode estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, partida.tokenCaio(), null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
        assertThat(estado.get("minhaResposta").isNull()).isTrue();
        assertThat(estado.get("tempoRestanteMs").asLong()).isZero();
    }

    @Test
    void jogadorDesconectadoNaoSeguraAPergunta() throws Exception {
        Partida partida = iniciarPartida("desconectado@teste.com", 60);

        // Bia continua consultando o estado; Caio fechou o app e parou de fazer requisições.
        relogio.avancar(Duration.ofSeconds(6));
        executar(get("/api/salas/{c}/estado", partida.codigo()), null, partida.tokenBia(), null, 200);
        relogio.avancar(Duration.ofSeconds(6));

        executar(post("/api/salas/{c}/respostas", partida.codigo()), null, partida.tokenBia(),
                Map.of("alternativaId", partida.certa()), 200);

        JsonNode estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
    }

    @Test
    void semNenhumaRespostaAPerguntaEsperaOTempoMesmoComTodosDesconectados() throws Exception {
        Partida partida = iniciarPartida("queda@teste.com", 60);
        relogio.avancar(Duration.ofSeconds(30));

        JsonNode estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("PERGUNTA_ATIVA");
        assertThat(estado.get("tempoRestanteMs").asLong()).isEqualTo(30_000);
    }

    @Test
    void consultasSimultaneasEncerramAPerguntaUmaUnicaVez() throws Exception {
        Partida partida = iniciarPartida("simultaneo@teste.com");
        long versaoAntes = executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200)
                .get("versao").asLong();
        relogio.avancar(Duration.ofSeconds(11));

        ExecutorService threads = Executors.newFixedThreadPool(6);
        try {
            List<Callable<JsonNode>> consultas = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                consultas.add(() -> executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200));
            }
            for (Future<JsonNode> resultado : threads.invokeAll(consultas)) {
                assertThat(resultado.get().get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
            }
        } finally {
            threads.shutdown();
        }

        JsonNode depois = executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200);
        assertThat(depois.get("versao").asLong()).isEqualTo(versaoAntes + 1);
    }

    /**
     * Regressão: a consulta de estado de um jogador não pode sobrescrever os pontos que a
     * resposta dele acabou de somar. O app consulta o estado enquanto a resposta é enviada,
     * então as duas operações acontecem ao mesmo tempo de verdade.
     */
    @Test
    void consultasDoJogadorNaoApagamOsPontosDaPropriaResposta() throws Exception {
        Partida partida = iniciarPartida("pontos@teste.com", 60);
        relogio.avancar(Duration.ofSeconds(5)); // passa do intervalo mínimo: as consultas gravam atividade

        ExecutorService threads = Executors.newFixedThreadPool(9);
        try {
            List<Callable<JsonNode>> tarefas = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                tarefas.add(() -> executar(get("/api/salas/{c}/estado", partida.codigo()),
                        null, partida.tokenBia(), null, 200));
            }
            tarefas.add(() -> executar(post("/api/salas/{c}/respostas", partida.codigo()), null, partida.tokenBia(),
                    Map.of("alternativaId", partida.certa()), 200));
            for (Future<JsonNode> resultado : threads.invokeAll(tarefas)) {
                resultado.get();
            }
        } finally {
            threads.shutdown();
        }

        executar(post("/api/salas/{c}/respostas", partida.codigo()), null, partida.tokenCaio(),
                Map.of("alternativaId", partida.errada()), 200);
        JsonNode estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, partida.tokenBia(), null, 200);

        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
        int pontosDaResposta = estado.at("/minhaResposta/pontos").asInt();
        assertThat(pontosDaResposta).isPositive();
        assertThat(estado.at("/jogadorAtual/pontuacao").asInt()).isEqualTo(pontosDaResposta);
    }

    @Test
    void anfitriaoPodeEncerrarAPartidaAntesDoFim() throws Exception {
        Partida partida = iniciarPartida("encerrar@teste.com");

        JsonNode estado = executar(post("/api/salas/{c}/encerrar", partida.codigo()), partida.jwt(), null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("FINALIZADA");

        executar(post("/api/salas/{c}/respostas", partida.codigo()), null, partida.tokenBia(),
                Map.of("alternativaId", partida.certa()), 422);
        executar(post("/api/salas/{c}/encerrar", partida.codigo()), partida.jwt(), null, null, 409);
    }

    @Test
    void jogadorNaoPodeEncerrarAPartida() throws Exception {
        Partida partida = iniciarPartida("intruso@teste.com");
        String outroAnfitriao = registrar("outro@teste.com");
        executar(post("/api/salas/{c}/encerrar", partida.codigo()), outroAnfitriao, null, null, 403);
    }
}
