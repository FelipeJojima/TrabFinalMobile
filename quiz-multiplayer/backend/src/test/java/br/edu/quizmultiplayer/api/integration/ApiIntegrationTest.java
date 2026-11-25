package br.edu.quizmultiplayer.api.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.edu.quizmultiplayer.api.domain.Sala;
import br.edu.quizmultiplayer.api.support.RelogioAjustavel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Utilitários comuns aos testes de integração. O banco H2 em memória e o relógio ajustável são
 * compartilhados entre as classes de teste, por isso cada teste usa e-mails próprios e só
 * depende de tempos relativos.
 */
abstract class ApiIntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected RelogioAjustavel relogio;

    /** Avança o relógio até o fim do intervalo de resultado, quando a próxima etapa abre sozinha. */
    protected void esperarIntervaloEntrePerguntas() {
        relogio.avancar(Sala.INTERVALO_ENTRE_PERGUNTAS.plusMillis(1));
    }

    protected String registrar(String email) throws Exception {
        return executar(post("/api/auth/registro"), null, null,
                Map.of("nome", "Anfitrião", "email", email, "senha", "123456"), 201).get("token").asText();
    }

    protected String entrarNaSala(String codigo, String apelido) throws Exception {
        return executar(post("/api/salas/{c}/jogadores", codigo), null, null, Map.of("apelido", apelido), 201)
                .get("token").asText();
    }

    /** Pergunta com duas alternativas: a primeira é sempre a correta. */
    protected static Map<String, Object> pergunta(String enunciado, int segundos, String certa, String errada) {
        return Map.of("enunciado", enunciado, "tempoLimiteSegundos", segundos,
                "alternativas", List.of(Map.of("texto", certa, "correta", true), Map.of("texto", errada, "correta", false)));
    }

    protected JsonNode executar(MockHttpServletRequestBuilder requisicao, String jwt, String tokenJogador,
                                Object corpo, int statusEsperado) throws Exception {
        if (jwt != null) {
            requisicao.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt);
        }
        if (tokenJogador != null) {
            requisicao.header("X-Jogador-Token", tokenJogador);
        }
        if (corpo != null) {
            requisicao.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(corpo));
        }
        String resposta = mvc.perform(requisicao)
                .andExpect(status().is(statusEsperado))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return resposta.isBlank() ? objectMapper.nullNode() : objectMapper.readTree(resposta);
    }
}
