package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.domain.Jogador;
import br.edu.quizmultiplayer.api.domain.Pergunta;
import br.edu.quizmultiplayer.api.domain.Sala;
import br.edu.quizmultiplayer.api.domain.StatusSala;
import br.edu.quizmultiplayer.api.dto.sala.AlternativaPartidaResponse;
import br.edu.quizmultiplayer.api.dto.sala.EstadoSalaResponse;
import br.edu.quizmultiplayer.api.dto.sala.JogadorResumoResponse;
import br.edu.quizmultiplayer.api.dto.sala.MinhaRespostaResponse;
import br.edu.quizmultiplayer.api.dto.sala.PerguntaPartidaResponse;
import br.edu.quizmultiplayer.api.repository.ContagemPorAlternativa;
import br.edu.quizmultiplayer.api.repository.JogadorRepository;
import br.edu.quizmultiplayer.api.repository.RespostaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Component;

/**
 * Monta a visão da sala enviada ao app. Aqui fica a regra de "não vazar a resposta":
 * a alternativa correta e a distribuição de votos só aparecem depois que a pergunta encerra.
 */
@Component
public class EstadoSalaAssembler {

    private final JogadorRepository jogadorRepository;
    private final RespostaRepository respostaRepository;

    public EstadoSalaAssembler(JogadorRepository jogadorRepository, RespostaRepository respostaRepository) {
        this.jogadorRepository = jogadorRepository;
        this.respostaRepository = respostaRepository;
    }

    public EstadoSalaResponse montar(Sala sala, Jogador jogador, Instant agora) {
        List<Jogador> jogadores = jogadorRepository.findBySalaIdOrderByPontuacaoDescEntrouEmAsc(sala.getId());
        List<JogadorResumoResponse> ranking = paraRanking(jogadores);

        StatusSala status = sala.getStatus();
        boolean exibePergunta = status == StatusSala.PERGUNTA_ATIVA || status == StatusSala.RESULTADO_PERGUNTA;
        boolean revelarResposta = status == StatusSala.RESULTADO_PERGUNTA;
        Optional<Pergunta> pergunta = exibePergunta ? sala.perguntaAtual() : Optional.empty();

        long respostasRecebidas = pergunta
                .map(p -> respostaRepository.contarRespostasDaPergunta(p.getId(), sala.getId()))
                .orElse(0L);
        PerguntaPartidaResponse perguntaDto = pergunta
                .map(p -> paraPergunta(p, sala, revelarResposta))
                .orElse(null);
        MinhaRespostaResponse minhaResposta = jogador == null ? null : pergunta
                .flatMap(p -> respostaRepository.findByJogadorIdAndPerguntaId(jogador.getId(), p.getId()))
                .map(r -> new MinhaRespostaResponse(
                        r.getAlternativa().getId(),
                        revelarResposta ? r.isCorreta() : null,
                        revelarResposta ? r.getPontos() : null))
                .orElse(null);
        JogadorResumoResponse jogadorAtual = jogador == null ? null : IntStream.range(0, jogadores.size())
                .filter(i -> jogadores.get(i).getId().equals(jogador.getId()))
                .mapToObj(ranking::get)
                .findFirst()
                .orElse(null);

        return new EstadoSalaResponse(
                sala.getCodigo(),
                sala.getQuiz().getTitulo(),
                status,
                sala.getVersao(),
                sala.numeroPerguntaAtual(),
                sala.getQuiz().getPerguntas().size(),
                sala.tempoRestanteMs(agora),
                jogadores.size(),
                respostasRecebidas,
                sala.possuiProximaPergunta(),
                perguntaDto,
                minhaResposta,
                jogadorAtual,
                ranking);
    }

    public List<JogadorResumoResponse> ranking(Sala sala) {
        return paraRanking(jogadorRepository.findBySalaIdOrderByPontuacaoDescEntrouEmAsc(sala.getId()));
    }

    private PerguntaPartidaResponse paraPergunta(Pergunta pergunta, Sala sala, boolean revelarResposta) {
        Map<Long, Long> votos = revelarResposta
                ? respostaRepository.contarPorAlternativa(pergunta.getId(), sala.getId()).stream()
                        .collect(Collectors.toMap(ContagemPorAlternativa::getAlternativaId, ContagemPorAlternativa::getTotal))
                : Map.of();
        List<AlternativaPartidaResponse> alternativas = pergunta.getAlternativas().stream()
                .map(a -> new AlternativaPartidaResponse(
                        a.getId(), a.getTexto(), revelarResposta ? votos.getOrDefault(a.getId(), 0L) : null))
                .toList();
        Long corretaId = revelarResposta ? pergunta.alternativaCorreta().getId() : null;
        return new PerguntaPartidaResponse(pergunta.getId(), pergunta.getEnunciado(),
                pergunta.getTempoLimiteSegundos(), alternativas, corretaId);
    }

    private static List<JogadorResumoResponse> paraRanking(List<Jogador> jogadoresOrdenados) {
        return IntStream.range(0, jogadoresOrdenados.size())
                .mapToObj(i -> new JogadorResumoResponse(
                        i + 1, jogadoresOrdenados.get(i).getApelido(), jogadoresOrdenados.get(i).getPontuacao()))
                .toList();
    }
}
