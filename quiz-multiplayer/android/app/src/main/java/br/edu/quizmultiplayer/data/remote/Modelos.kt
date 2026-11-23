package br.edu.quizmultiplayer.data.remote

// Modelos espelham os DTOs da API. Campos que a API pode devolver nulos são declarados como anuláveis.

data class RegistroRequest(val nome: String, val email: String, val senha: String)
data class LoginRequest(val email: String, val senha: String)
data class TokenResponse(val token: String, val usuarioId: Long, val nome: String)

data class AlternativaRequest(val texto: String, val correta: Boolean)
data class PerguntaRequest(val enunciado: String, val tempoLimiteSegundos: Int, val alternativas: List<AlternativaRequest>)
data class QuizRequest(val titulo: String, val descricao: String?, val perguntas: List<PerguntaRequest>)
data class ImportarQuizRequest(val titulo: String, val quantidade: Int, val dificuldade: String?, val categoria: Int?)

data class QuizResumo(val id: Long, val titulo: String, val descricao: String?, val totalPerguntas: Long)
data class AlternativaDetalhe(val id: Long, val texto: String, val correta: Boolean)
data class PerguntaDetalhe(
    val id: Long,
    val enunciado: String,
    val tempoLimiteSegundos: Int,
    val ordem: Int,
    val alternativas: List<AlternativaDetalhe>,
)
data class QuizDetalhe(val id: Long, val titulo: String, val descricao: String?, val perguntas: List<PerguntaDetalhe>)

data class CriarSalaRequest(val quizId: Long)
data class SalaCriada(val codigo: String, val quizId: Long, val tituloQuiz: String)
data class EntrarSalaRequest(val apelido: String)
data class EntrarSalaResponse(val jogadorId: Long, val apelido: String, val token: String, val codigo: String)
data class ResponderRequest(val alternativaId: Long)
data class RespostaRegistrada(val perguntaId: Long, val alternativaId: Long, val mensagem: String)

enum class StatusSala { AGUARDANDO_JOGADORES, PERGUNTA_ATIVA, RESULTADO_PERGUNTA, FINALIZADA }

data class AlternativaPartida(val id: Long, val texto: String, val totalRespostas: Long?)
data class PerguntaPartida(
    val id: Long,
    val enunciado: String,
    val tempoLimiteSegundos: Int,
    val alternativas: List<AlternativaPartida>,
    val alternativaCorretaId: Long?,
)
data class JogadorResumo(val posicao: Int, val apelido: String, val pontuacao: Int)
data class MinhaResposta(val alternativaId: Long, val correta: Boolean?, val pontos: Int?)

data class EstadoSala(
    val codigo: String,
    val tituloQuiz: String,
    val status: StatusSala,
    val versao: Long,
    val numeroPerguntaAtual: Int,
    val totalPerguntas: Int,
    val tempoRestanteMs: Long,
    val totalJogadores: Int,
    val respostasRecebidas: Long,
    val possuiProximaPergunta: Boolean,
    val pergunta: PerguntaPartida?,
    val minhaResposta: MinhaResposta?,
    val jogadorAtual: JogadorResumo?,
    val jogadores: List<JogadorResumo>,
)

data class ErroResponse(val status: Int?, val erro: String?, val mensagem: String?, val campos: Map<String, String>?)
