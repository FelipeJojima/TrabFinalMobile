package br.edu.quizmultiplayer.api.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import br.edu.quizmultiplayer.api.support.RelogioDeTesteConfig;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** Executa uma partida completa pela API REST e verifica as regras de validação e segurança. */
@SpringBootTest(properties = "app.seed.enabled=false")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(RelogioDeTesteConfig.class)
class FluxoPartidaIntegrationTest extends ApiIntegrationTest {

    @Test
    void partidaCompletaComDoisJogadores() throws Exception {
        String jwt = registrar("fluxo@teste.com");

        JsonNode quiz = executar(post("/api/quizzes"), jwt, null, Map.of(
                "titulo", "Quiz de teste",
                "perguntas", List.of(
                        pergunta("Quanto é 2 + 2?", 20, "4", "5"),
                        pergunta("Qual é a capital do Brasil?", 20, "Brasília", "Rio de Janeiro"))), 201);
        long p1Certa = quiz.at("/perguntas/0/alternativas/0/id").asLong();
        long p1Errada = quiz.at("/perguntas/0/alternativas/1/id").asLong();
        long p2Certa = quiz.at("/perguntas/1/alternativas/0/id").asLong();

        String codigo = executar(post("/api/salas"), jwt, null, Map.of("quizId", quiz.get("id").asLong()), 201)
                .get("codigo").asText();

        String tokenBia = entrarNaSala(codigo, "Bia");
        String tokenCaio = entrarNaSala(codigo, "Caio");
        executar(post("/api/salas/{c}/jogadores", codigo), null, null, Map.of("apelido", "caio"), 409);

        // Pergunta 1: a correta não pode vazar enquanto está aberta
        JsonNode estado = executar(post("/api/salas/{c}/iniciar", codigo), jwt, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("PERGUNTA_ATIVA");
        assertThat(estado.at("/pergunta/alternativaCorretaId").isNull()).isTrue();
        assertThat(estado.get("tempoRestanteMs").asLong()).isPositive();

        executar(post("/api/salas/{c}/respostas", codigo), null, tokenBia, Map.of("alternativaId", p1Certa), 200);
        executar(post("/api/salas/{c}/respostas", codigo), null, tokenBia, Map.of("alternativaId", p1Certa), 409);
        executar(post("/api/salas/{c}/respostas", codigo), null, tokenCaio, Map.of("alternativaId", p1Errada), 200);

        // Todos responderam: a pergunta encerra sozinha e o resultado é revelado
        estado = executar(get("/api/salas/{c}/estado", codigo), null, tokenBia, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
        assertThat(estado.at("/pergunta/alternativaCorretaId").asLong()).isEqualTo(p1Certa);
        assertThat(estado.at("/minhaResposta/correta").asBoolean()).isTrue();
        assertThat(estado.at("/minhaResposta/pontos").asInt()).isGreaterThan(500);
        assertThat(estado.at("/jogadorAtual/posicao").asInt()).isEqualTo(1);

        // Ninguém precisa avançar: terminado o intervalo, a pergunta 2 abre sozinha
        esperarIntervaloEntrePerguntas();
        estado = executar(get("/api/salas/{c}/estado", codigo), null, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("PERGUNTA_ATIVA");
        assertThat(estado.get("numeroPerguntaAtual").asInt()).isEqualTo(2);

        // Pergunta 2
        executar(post("/api/salas/{c}/respostas", codigo), null, tokenBia, Map.of("alternativaId", p2Certa), 200);
        executar(post("/api/salas/{c}/respostas", codigo), null, tokenCaio, Map.of("alternativaId", p2Certa), 200);

        estado = executar(get("/api/salas/{c}/estado", codigo), null, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("RESULTADO_PERGUNTA");
        assertThat(estado.get("possuiProximaPergunta").asBoolean()).isFalse();

        esperarIntervaloEntrePerguntas();
        estado = executar(get("/api/salas/{c}/estado", codigo), null, null, null, 200);
        assertThat(estado.get("status").asText()).isEqualTo("FINALIZADA");

        JsonNode ranking = executar(get("/api/salas/{c}/ranking", codigo), null, null, null, 200);
        assertThat(ranking.get(0).get("apelido").asText()).isEqualTo("Bia");
        assertThat(ranking.get(1).get("apelido").asText()).isEqualTo("Caio");
    }

    @Test
    void atualizarQuizDevolveOsIdsDasNovasPerguntas() throws Exception {
        String jwt = registrar("edicao@teste.com");
        Map<String, Object> corpo = Map.of("titulo", "Editável", "perguntas", List.of(
                pergunta("P1?", 20, "Sim", "Não"),
                pergunta("P2?", 20, "Sim", "Não")));
        long quizId = executar(post("/api/quizzes"), jwt, null, corpo, 201).get("id").asLong();

        JsonNode atualizado = executar(put("/api/quizzes/{id}", quizId), jwt, null, corpo, 200);
        for (JsonNode pergunta : atualizado.get("perguntas")) {
            assertThat(pergunta.get("id").isNull()).isFalse();
            pergunta.get("alternativas").forEach(a -> assertThat(a.get("id").isNull()).isFalse());
        }

        JsonNode lista = executar(get("/api/quizzes"), jwt, null, null, 200);
        assertThat(lista.get(0).get("totalPerguntas").asLong()).isEqualTo(2);
    }

    @Test
    void alternativaNulaDevolve400EmVezDe500() throws Exception {
        String jwt = registrar("nulos@teste.com");
        Map<String, Object> perguntaComNulo = Map.of("enunciado", "P?", "tempoLimiteSegundos", 20,
                "alternativas", Arrays.asList(null, Map.of("texto", "Sim", "correta", true)));
        executar(post("/api/quizzes"), jwt, null, Map.of("titulo", "Q", "perguntas", List.of(perguntaComNulo)), 400);
    }

    @Test
    void apelidoSoComEspacosEhRecusado() throws Exception {
        executar(post("/api/salas/{c}/jogadores", "XXXXXX"), null, null, Map.of("apelido", "  a  "), 400);
    }

    @Test
    void rotasDoAnfitriaoExigemToken() throws Exception {
        JsonNode erro = executar(get("/api/quizzes"), null, null, null, 401);
        assertThat(erro.get("mensagem").asText()).isNotBlank();
    }

    @Test
    void validacaoDevolveOsCamposComErro() throws Exception {
        JsonNode erro = executar(post("/api/auth/registro"), null, null,
                Map.of("nome", "", "email", "invalido", "senha", "1"), 400);
        assertThat(erro.get("campos").has("email")).isTrue();
        assertThat(erro.get("campos").has("senha")).isTrue();
    }

    @Test
    void jogadorNaoPodeResponderSemToken() throws Exception {
        executar(post("/api/salas/{c}/respostas", "XXXXXX"), null, null, Map.of("alternativaId", 1), 400);
    }
}
