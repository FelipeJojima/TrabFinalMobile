package br.edu.quizmultiplayer.api.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.edu.quizmultiplayer.api.support.RelogioDeTesteConfig;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Regras que dependem do tempo, testadas com um relógio que só anda quando o teste manda. */
@SpringBootTest(properties = "app.seed.enabled=false")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(RelogioDeTesteConfig.class)
class TempoDaPerguntaIntegrationTest extends ApiIntegrationTest {

    private record Partida(String jwt, String codigo, long certa, long errada, String tokenBia, String tokenCaio) {
    }

    /** Quiz de uma pergunta de 10 segundos, sala aberta, dois jogadores e partida iniciada. */
    private Partida iniciarPartida(String email) throws Exception {
        String jwt = registrar(email);
        JsonNode quiz = executar(post("/api/quizzes"), jwt, null, Map.of("titulo", "Cronometrado",
                "perguntas", List.of(pergunta("2 + 2?", 10, "4", "5"))), 201);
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
    }

    @Test
    void anfitriaoPodeEncerrarAPerguntaAntesDoTempo() throws Exception {
        Partida partida = iniciarPartida("encerrar@teste.com");

        JsonNode estado = executar(post("/api/salas/{c}/encerrar-pergunta", partida.codigo()), partida.jwt(), null, null, 200);

        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
        assertThat(estado.get("tempoRestanteMs").asLong()).isEqualTo(5_000);
    }

    @Test
    void encerrarUmaPerguntaQueJaEncerrouNaoGeraErro() throws Exception {
        Partida partida = iniciarPartida("encerrar-de-novo@teste.com");
        relogio.avancar(Duration.ofSeconds(11));
        executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200);

        JsonNode estado = executar(post("/api/salas/{c}/encerrar-pergunta", partida.codigo()), partida.jwt(), null, null, 200);

        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
    }

    @Test
    void resultadoFicaNaTelaDuranteOIntervaloEDepoisAPartidaAvancaSozinha() throws Exception {
        Partida partida = iniciarPartida("intervalo@teste.com");
        executar(post("/api/salas/{c}/encerrar-pergunta", partida.codigo()), partida.jwt(), null, null, 200);

        relogio.avancar(Duration.ofSeconds(3));
        JsonNode estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
        assertThat(estado.get("tempoRestanteMs").asLong()).isEqualTo(2_000);

        // A única pergunta já foi: ao fim do intervalo, a partida vai para o ranking final
        relogio.avancar(Duration.ofSeconds(2));
        estado = executar(get("/api/salas/{c}/estado", partida.codigo()), null, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("FINALIZADA");
    }
}
