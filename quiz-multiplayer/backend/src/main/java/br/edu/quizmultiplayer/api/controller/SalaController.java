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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salas")
@Tag(name = "Salas e partidas", description = "Lobby, perguntas, respostas e ranking")
public class SalaController {

    static final String CABECALHO_JOGADOR = "X-Jogador-Token";

    private final SalaService salaService;
    private final PartidaService partidaService;

    public SalaController(SalaService salaService, PartidaService partidaService) {
        this.salaService = salaService;
        this.partidaService = partidaService;
    }

    @PostMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Anfitrião abre uma sala a partir de um quiz e recebe o código")
    public ResponseEntity<SalaCriadaResponse> criar(@Valid @RequestBody CriarSalaRequest request,
                                                    @AuthenticationPrincipal Long usuarioId) {
        SalaCriadaResponse sala = salaService.criar(request, usuarioId);
        return ResponseEntity.created(URI.create("/api/salas/" + sala.codigo() + "/estado")).body(sala);
    }

    @PostMapping("/{codigo}/jogadores")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Jogador entra na sala com um apelido e recebe seu token")
    public EntrarSalaResponse entrar(@PathVariable String codigo, @Valid @RequestBody EntrarSalaRequest request) {
        return salaService.entrar(codigo, request);
    }

    @PostMapping("/{codigo}/iniciar")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Anfitrião inicia a partida, abrindo a primeira pergunta")
    public EstadoSalaResponse iniciar(@PathVariable String codigo, @AuthenticationPrincipal Long usuarioId) {
        return partidaService.iniciar(codigo, usuarioId);
    }

    @PostMapping("/{codigo}/proxima")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Anfitrião encerra a pergunta atual ou avança para a próxima/final",
            description = "Envie a versão do estado que está na tela; se a sala tiver mudado, a API responde 409.")
    public EstadoSalaResponse avancar(@PathVariable String codigo,
                                      @RequestParam(required = false) Long versao,
                                      @AuthenticationPrincipal Long usuarioId) {
        return partidaService.avancar(codigo, versao, usuarioId);
    }

    @PostMapping("/{codigo}/encerrar")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Anfitrião encerra a partida antes do fim; o placar atual vira o resultado final")
    public EstadoSalaResponse encerrar(@PathVariable String codigo, @AuthenticationPrincipal Long usuarioId) {
        return partidaService.encerrarPartida(codigo, usuarioId);
    }

    @GetMapping("/{codigo}/estado")
    @Operation(summary = "Estado atual da sala (consultado periodicamente pelo app)",
            description = "Com o cabeçalho X-Jogador-Token, inclui a resposta e a posição do jogador. "
                    + "Se o tempo da pergunta já acabou, esta consulta também a encerra (operação idempotente).")
    public EstadoSalaResponse estado(@PathVariable String codigo,
                                     @RequestHeader(value = CABECALHO_JOGADOR, required = false) String tokenJogador) {
        return partidaService.obterEstado(codigo, tokenJogador);
    }

    @PostMapping("/{codigo}/respostas")
    @Operation(summary = "Jogador envia a alternativa escolhida para a pergunta ativa")
    public RespostaRegistradaResponse responder(@PathVariable String codigo,
                                                @RequestHeader(CABECALHO_JOGADOR) String tokenJogador,
                                                @Valid @RequestBody ResponderRequest request) {
        return partidaService.responder(codigo, tokenJogador, request.alternativaId());
    }

    @GetMapping("/{codigo}/ranking")
    @Operation(summary = "Classificação dos jogadores da sala")
    public List<JogadorResumoResponse> ranking(@PathVariable String codigo) {
        return salaService.ranking(codigo);
    }
}
