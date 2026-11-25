package br.edu.quizmultiplayer.api.controller;

import br.edu.quizmultiplayer.api.dto.quiz.QuizDetalheResponse;
import br.edu.quizmultiplayer.api.dto.quiz.QuizRequest;
import br.edu.quizmultiplayer.api.dto.quiz.QuizResumoResponse;
import br.edu.quizmultiplayer.api.service.QuizService;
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
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping
    public List<QuizResumoResponse> listar(@AuthenticationPrincipal Long usuarioId) {
        return quizService.listar(usuarioId);
    }

    @GetMapping("/{id}")
    public QuizDetalheResponse buscar(@PathVariable Long id, @AuthenticationPrincipal Long usuarioId) {
        return quizService.buscar(id, usuarioId);
    }

    @PostMapping
    public ResponseEntity<QuizDetalheResponse> criar(@Valid @RequestBody QuizRequest request,
                                                     @AuthenticationPrincipal Long usuarioId) {
        return criado(quizService.criar(request, usuarioId));
    }

    @PutMapping("/{id}")
    public QuizDetalheResponse atualizar(@PathVariable Long id, @Valid @RequestBody QuizRequest request,
                                         @AuthenticationPrincipal Long usuarioId) {
        return quizService.atualizar(id, request, usuarioId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id, @AuthenticationPrincipal Long usuarioId) {
        quizService.excluir(id, usuarioId);
        return ResponseEntity.noContent().build();
    }

    private static ResponseEntity<QuizDetalheResponse> criado(QuizDetalheResponse quiz) {
        return ResponseEntity.created(URI.create("/api/quizzes/" + quiz.id())).body(quiz);
    }
}
