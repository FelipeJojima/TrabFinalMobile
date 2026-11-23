package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.dto.quiz.AlternativaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.PerguntaRequest;
import br.edu.quizmultiplayer.api.exception.ServicoExternoException;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Cliente da API pública Open Trivia DB (https://opentdb.com), usada para importar perguntas prontas. */
@Component
public class OpenTriviaClient {

    private static final int TEMPO_PADRAO_SEGUNDOS = 20;
    private static final int LIMITE_ENUNCIADO = 500;
    private static final int LIMITE_ALTERNATIVA = 200;

    private final RestClient restClient;

    public OpenTriviaClient(RestClient.Builder builder, @Value("${app.opentdb.url}") String url) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(5_000);
        fabrica.setReadTimeout(10_000);
        this.restClient = builder.baseUrl(url).requestFactory(fabrica).build();
    }

    public List<PerguntaRequest> buscarPerguntas(int quantidade, Integer categoria, String dificuldade) {
        RespostaOpenTrivia resposta;
        try {
            resposta = restClient.get()
                    .uri(uri -> {
                        uri.queryParam("amount", quantidade)
                                .queryParam("type", "multiple")
                                .queryParam("encode", "url3986");
                        if (categoria != null) {
                            uri.queryParam("category", categoria);
                        }
                        if (dificuldade != null && !dificuldade.isBlank()) {
                            uri.queryParam("difficulty", dificuldade);
                        }
                        return uri.build();
                    })
                    .retrieve()
                    .body(RespostaOpenTrivia.class);
        } catch (RestClientException e) {
            throw new ServicoExternoException("Não foi possível consultar o Open Trivia DB. Tente novamente.", e);
        }

        if (resposta == null || resposta.codigo() != 0 || resposta.resultados() == null || resposta.resultados().isEmpty()) {
            throw new ServicoExternoException("O Open Trivia DB não retornou perguntas para os filtros informados.");
        }
        return resposta.resultados().stream().map(OpenTriviaClient::converter).toList();
    }

    private static PerguntaRequest converter(PerguntaOpenTrivia origem) {
        List<AlternativaRequest> alternativas = new ArrayList<>();
        alternativas.add(new AlternativaRequest(decodificar(origem.respostaCorreta(), LIMITE_ALTERNATIVA), true));
        origem.respostasIncorretas()
                .forEach(texto -> alternativas.add(new AlternativaRequest(decodificar(texto, LIMITE_ALTERNATIVA), false)));
        Collections.shuffle(alternativas);
        return new PerguntaRequest(decodificar(origem.pergunta(), LIMITE_ENUNCIADO), TEMPO_PADRAO_SEGUNDOS, alternativas);
    }

    private static String decodificar(String texto, int limite) {
        String decodificado = URLDecoder.decode(texto, StandardCharsets.UTF_8);
        return decodificado.length() <= limite ? decodificado : decodificado.substring(0, limite);
    }

    public record RespostaOpenTrivia(
            @JsonProperty("response_code") int codigo,
            @JsonProperty("results") List<PerguntaOpenTrivia> resultados) {
    }

    public record PerguntaOpenTrivia(
            @JsonProperty("question") String pergunta,
            @JsonProperty("correct_answer") String respostaCorreta,
            @JsonProperty("incorrect_answers") List<String> respostasIncorretas) {
    }
}
