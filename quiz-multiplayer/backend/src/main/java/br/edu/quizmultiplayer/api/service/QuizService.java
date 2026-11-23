package br.edu.quizmultiplayer.api.service;

import br.edu.quizmultiplayer.api.domain.Quiz;
import br.edu.quizmultiplayer.api.domain.Usuario;
import br.edu.quizmultiplayer.api.dto.quiz.AlternativaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.PerguntaRequest;
import br.edu.quizmultiplayer.api.dto.quiz.QuizDetalheResponse;
import br.edu.quizmultiplayer.api.dto.quiz.QuizRequest;
import br.edu.quizmultiplayer.api.dto.quiz.QuizResumoResponse;
import br.edu.quizmultiplayer.api.exception.AcessoNegadoException;
import br.edu.quizmultiplayer.api.exception.ConflitoException;
import br.edu.quizmultiplayer.api.exception.RecursoNaoEncontradoException;
import br.edu.quizmultiplayer.api.exception.RegraNegocioException;
import br.edu.quizmultiplayer.api.repository.QuizRepository;
import br.edu.quizmultiplayer.api.repository.SalaRepository;
import br.edu.quizmultiplayer.api.repository.UsuarioRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuizService {

    private static final int TAMANHO_MAXIMO_TITULO = 120;
    private static final String SUFIXO_COPIA = " (cópia)";

    private final QuizRepository quizRepository;
    private final UsuarioRepository usuarioRepository;
    private final SalaRepository salaRepository;

    public QuizService(QuizRepository quizRepository, UsuarioRepository usuarioRepository, SalaRepository salaRepository) {
        this.quizRepository = quizRepository;
        this.usuarioRepository = usuarioRepository;
        this.salaRepository = salaRepository;
    }

    @Transactional(readOnly = true)
    public List<QuizResumoResponse> listar(Long usuarioId) {
        return quizRepository.listarResumos(usuarioId);
    }

    @Transactional(readOnly = true)
    public QuizDetalheResponse buscar(Long quizId, Long usuarioId) {
        return QuizMapper.paraDetalhe(buscarDoAutor(quizId, usuarioId));
    }

    @Transactional
    public QuizDetalheResponse criar(QuizRequest request, Long usuarioId) {
        validarAlternativasCorretas(request.perguntas());
        Usuario autor = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
        Quiz quiz = new Quiz(request.titulo().trim(), textoOuNulo(request.descricao()), autor);
        request.perguntas().stream().map(QuizMapper::paraEntidade).forEach(quiz::adicionarPergunta);
        return QuizMapper.paraDetalhe(quizRepository.save(quiz));
    }

    @Transactional
    public QuizDetalheResponse atualizar(Long quizId, QuizRequest request, Long usuarioId) {
        validarAlternativasCorretas(request.perguntas());
        Quiz quiz = buscarDoAutor(quizId, usuarioId);
        garantirQueNaoFoiUsado(quiz);
        quiz.atualizarDados(request.titulo().trim(), textoOuNulo(request.descricao()));
        quiz.substituirPerguntas(request.perguntas().stream().map(QuizMapper::paraEntidade).toList());
        // Sincroniza antes de mapear: só assim as novas perguntas e alternativas recebem seus IDs.
        quizRepository.flush();
        return QuizMapper.paraDetalhe(quiz);
    }

    @Transactional
    public void excluir(Long quizId, Long usuarioId) {
        Quiz quiz = buscarDoAutor(quizId, usuarioId);
        garantirQueNaoFoiUsado(quiz);
        quizRepository.delete(quiz);
    }

    @Transactional
    public QuizDetalheResponse duplicar(Long quizId, Long usuarioId) {
        Quiz original = buscarDoAutor(quizId, usuarioId);
        String titulo = limitar(original.getTitulo(), TAMANHO_MAXIMO_TITULO - SUFIXO_COPIA.length()) + SUFIXO_COPIA;
        Quiz copia = new Quiz(titulo, original.getDescricao(), original.getAutor());
        original.getPerguntas().stream().map(QuizMapper::copiar).forEach(copia::adicionarPergunta);
        return QuizMapper.paraDetalhe(quizRepository.save(copia));
    }

    private Quiz buscarDoAutor(Long quizId, Long usuarioId) {
        Quiz quiz = quizRepository.findById(quizId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Quiz não encontrado."));
        if (!quiz.pertenceA(usuarioId)) {
            throw new AcessoNegadoException("Este quiz pertence a outro usuário.");
        }
        return quiz;
    }

    /** Partidas guardam respostas ligadas às perguntas; alterar o quiz apagaria esse histórico. */
    private void garantirQueNaoFoiUsado(Quiz quiz) {
        if (salaRepository.existsByQuizId(quiz.getId())) {
            throw new ConflitoException("Este quiz já foi usado em partidas e não pode ser alterado. Duplique-o para editar.");
        }
    }

    private static void validarAlternativasCorretas(List<PerguntaRequest> perguntas) {
        for (int i = 0; i < perguntas.size(); i++) {
            long corretas = perguntas.get(i).alternativas().stream().filter(AlternativaRequest::correta).count();
            if (corretas != 1) {
                throw new RegraNegocioException("A pergunta " + (i + 1) + " deve ter exatamente uma alternativa correta.");
            }
        }
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private static String limitar(String texto, int tamanho) {
        return texto.length() <= tamanho ? texto : texto.substring(0, tamanho);
    }
}
