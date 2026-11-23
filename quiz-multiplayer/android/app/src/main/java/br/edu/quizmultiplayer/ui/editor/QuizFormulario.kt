package br.edu.quizmultiplayer.ui.editor

import br.edu.quizmultiplayer.data.remote.AlternativaRequest
import br.edu.quizmultiplayer.data.remote.PerguntaRequest
import br.edu.quizmultiplayer.data.remote.QuizDetalhe
import br.edu.quizmultiplayer.data.remote.QuizRequest

/** Estado editável de uma pergunta na tela. A chave estável identifica o item na lista. */
data class PerguntaForm(
    val chave: Long,
    val enunciado: String = "",
    val tempo: String = TEMPO_PADRAO.toString(),
    val alternativas: List<String> = List(MAX_ALTERNATIVAS) { "" },
    val indiceCorreta: Int = 0,
) {
    companion object {
        const val TEMPO_PADRAO = 20
        const val MAX_ALTERNATIVAS = 4
    }
}

/** Regras de validação e conversão do formulário, isoladas da interface para serem testáveis. */
object QuizFormulario {

    private val FAIXA_TEMPO = 5..120

    fun validar(titulo: String, perguntas: List<PerguntaForm>): String? {
        if (titulo.isBlank()) return "Informe o título do quiz."
        if (perguntas.isEmpty()) return "Adicione ao menos uma pergunta."
        perguntas.forEachIndexed { indice, pergunta ->
            val numero = indice + 1
            if (pergunta.enunciado.isBlank()) return "Pergunta $numero: informe o enunciado."
            val tempo = pergunta.tempo.toIntOrNull()
            if (tempo == null || tempo !in FAIXA_TEMPO) {
                return "Pergunta $numero: o tempo deve ficar entre ${FAIXA_TEMPO.first} e ${FAIXA_TEMPO.last} segundos."
            }
            if (pergunta.alternativas.count { it.isNotBlank() } < 2) {
                return "Pergunta $numero: preencha ao menos duas alternativas."
            }
            if (pergunta.alternativas.getOrNull(pergunta.indiceCorreta).isNullOrBlank()) {
                return "Pergunta $numero: a alternativa marcada como correta está vazia."
            }
        }
        return null
    }

    /** Alternativas vazias são descartadas; a marcada como correta é preservada. */
    fun paraRequest(titulo: String, descricao: String, perguntas: List<PerguntaForm>) = QuizRequest(
        titulo = titulo.trim(),
        descricao = descricao.trim().ifBlank { null },
        perguntas = perguntas.map { pergunta ->
            PerguntaRequest(
                enunciado = pergunta.enunciado.trim(),
                tempoLimiteSegundos = pergunta.tempo.toInt(),
                alternativas = pergunta.alternativas.mapIndexedNotNull { indice, texto ->
                    texto.trim().takeIf { it.isNotEmpty() }
                        ?.let { AlternativaRequest(it, indice == pergunta.indiceCorreta) }
                },
            )
        },
    )

    fun paraFormulario(quiz: QuizDetalhe, novaChave: () -> Long): List<PerguntaForm> = quiz.perguntas.map { pergunta ->
        val textos = pergunta.alternativas.map { it.texto }
        PerguntaForm(
            chave = novaChave(),
            enunciado = pergunta.enunciado,
            tempo = pergunta.tempoLimiteSegundos.toString(),
            alternativas = textos + List(PerguntaForm.MAX_ALTERNATIVAS - textos.size) { "" },
            indiceCorreta = pergunta.alternativas.indexOfFirst { it.correta }.coerceAtLeast(0),
        )
    }
}
