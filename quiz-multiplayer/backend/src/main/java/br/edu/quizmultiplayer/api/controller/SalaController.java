package br.edu.quizmultiplayer.api.controller;

import br.edu.quizmultiplayer.api.dto.sala.CriarSalaRequest;
import br.edu.quizmultiplayer.api.dto.sala.EntrarSalaRequest;
import br.edu.quizmultiplayer.api.dto.sala.EntrarSalaResponse;
import br.edu.quizmultiplayer.api.dto.sala.EstadoSalaResponse;
import br.edu.quizmultiplayer.api.dto.sala.JogadorResumoResponse;
import br.edu.quizmultiplayer.api.dto.sala.ResponderRequest;
import br.edu.quizmultiplayer.api.dto.sala.RespostaRegistradaResponse;
import br.edu.quizmultiplayer.api.dto.sala.SalaCriadaResponse;
import br.edu.quizmultiplayer.api.service.PartidaService;
import br.edu.quizmultiplayer.api.service.SalaService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salas")
public class SalaController {

    static final String CABECALHO_JOGADOR = "X-Jogador-Token";

    private final SalaService salaService;
    private final PartidaService partidaService;

    public SalaController(SalaService salaService, PartidaService partidaService) {
        this.salaService = salaService;
        this.partidaService = partidaService;
    }

    @PostMapping
    public ResponseEntity<SalaCriadaResponse> criar(@Valid @RequestBody CriarSalaRequest request,
                                                    @AuthenticationPrincipal Long usuarioId) {
        SalaCriadaResponse sala = salaService.criar(request, usuarioId);
        return ResponseEntity.created(URI.create("/api/salas/" + sala.codigo() + "/estado")).body(sala);
    }

    @PostMapping("/{codigo}/jogadores")
    @ResponseStatus(HttpStatus.CREATED)
    public EntrarSalaResponse entrar(@PathVariable String codigo, @Valid @RequestBody EntrarSalaRequest request) {
        return salaService.entrar(codigo, request);
    }

    @PostMapping("/{codigo}/iniciar")
    public EstadoSalaResponse iniciar(@PathVariable String codigo, @AuthenticationPrincipal Long usuarioId) {
        return partidaService.iniciar(codigo, usuarioId);
    }

    /** O anfitrião encerra a pergunta antes do tempo; o restante da partida segue pelo relógio. */
    @PostMapping("/{codigo}/encerrar-pergunta")
    public EstadoSalaResponse encerrarPergunta(@PathVariable String codigo, @AuthenticationPrincipal Long usuarioId) {
        return partidaService.encerrarPergunta(codigo, usuarioId);
    }

    /**
     * Estado atual da sala, consultado a cada segundo pelo app. Com o cabeçalho X-Jogador-Token,
     * inclui a resposta e a posição do jogador. Também aplica as transições vencidas pelo relógio.
     */
    @GetMapping("/{codigo}/estado")
    public EstadoSalaResponse estado(@PathVariable String codigo,
                                     @RequestHeader(value = CABECALHO_JOGADOR, required = false) String tokenJogador) {
        return partidaService.obterEstado(codigo, tokenJogador);
    }

    @PostMapping("/{codigo}/respostas")
    public RespostaRegistradaResponse responder(@PathVariable String codigo,
                                                @RequestHeader(CABECALHO_JOGADOR) String tokenJogador,
                                                @Valid @RequestBody ResponderRequest request) {
        return partidaService.responder(codigo, tokenJogador, request.alternativaId());
    }

    @GetMapping("/{codigo}/ranking")
    public List<JogadorResumoResponse> ranking(@PathVariable String codigo) {
        return salaService.ranking(codigo);
    }
}
