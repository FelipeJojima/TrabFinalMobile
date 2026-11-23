package br.edu.quizmultiplayer.api.controller;

import br.edu.quizmultiplayer.api.dto.quiz.ImportarQuizRequest;
import br.edu.quizmultiplayer.api.dto.quiz.QuizDetalheResponse;
import br.edu.quizmultiplayer.api.dto.quiz.QuizRequest;
import br.edu.quizmultiplayer.api.dto.quiz.QuizResumoResponse;
import br.edu.quizmultiplayer.api.service.QuizImportacaoService;
import br.edu.quizmultiplayer.api.service.QuizService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quizzes")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Quizzes", description = "Gerenciamento dos quizzes do anfitrião")
public class QuizController {

    private final QuizService quizService;
    private final QuizImportacaoService importacaoService;

    public QuizController(QuizService quizService, QuizImportacaoService importacaoService) {
        this.quizService = quizService;
        this.importacaoService = importacaoService;
    }

    @GetMapping
    @Operation(summary = "Lista os quizzes do usuário autenticado")
    public List<QuizResumoResponse> listar(@AuthenticationPrincipal Long usuarioId) {
        return quizService.listar(usuarioId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha um quiz, incluindo as alternativas corretas")
    public QuizDetalheResponse buscar(@PathVariable Long id, @AuthenticationPrincipal Long usuarioId) {
        return quizService.buscar(id, usuarioId);
    }

    @PostMapping
    @Operation(summary = "Cria um quiz")
    public ResponseEntity<QuizDetalheResponse> criar(@Valid @RequestBody QuizRequest request,
                                                     @AuthenticationPrincipal Long usuarioId) {
        return criado(quizService.criar(request, usuarioId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Substitui título, descrição e perguntas de um quiz ainda não usado")
    public QuizDetalheResponse atualizar(@PathVariable Long id, @Valid @RequestBody QuizRequest request,
                                         @AuthenticationPrincipal Long usuarioId) {
        return quizService.atualizar(id, request, usuarioId);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui um quiz ainda não usado em partidas")
    public ResponseEntity<Void> excluir(@PathVariable Long id, @AuthenticationPrincipal Long usuarioId) {
        quizService.excluir(id, usuarioId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/duplicar")
    @Operation(summary = "Cria uma cópia editável de um quiz")
    public ResponseEntity<QuizDetalheResponse> duplicar(@PathVariable Long id, @AuthenticationPrincipal Long usuarioId) {
        return criado(quizService.duplicar(id, usuarioId));
    }

    @PostMapping("/importar")
    @Operation(summary = "Gera um quiz com perguntas do Open Trivia DB (em inglês)")
    public ResponseEntity<QuizDetalheResponse> importar(@Valid @RequestBody ImportarQuizRequest request,
                                                        @AuthenticationPrincipal Long usuarioId) {
        return criado(importacaoService.importar(request, usuarioId));
    }

    private static ResponseEntity<QuizDetalheResponse> criado(QuizDetalheResponse quiz) {
        return ResponseEntity.created(URI.create("/api/quizzes/" + quiz.id())).body(quiz);
    }
}
