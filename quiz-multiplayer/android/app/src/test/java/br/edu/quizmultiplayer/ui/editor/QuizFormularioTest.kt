package br.edu.quizmultiplayer.ui.editor

import br.edu.quizmultiplayer.data.remote.AlternativaDetalhe
import br.edu.quizmultiplayer.data.remote.PerguntaDetalhe
import br.edu.quizmultiplayer.data.remote.QuizDetalhe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizFormularioTest {

    private val perguntaValida = PerguntaForm(
        chave = 1,
        enunciado = "Quanto é 2 + 2?",
        tempo = "20",
        alternativas = listOf("3", "4", "", ""),
        indiceCorreta = 1,
    )

    @Test
    fun `formulario completo e valido`() {
        assertNull(QuizFormulario.validar("Matemática", listOf(perguntaValida)))
    }

    @Test
    fun `exige titulo`() {
        assertEquals("Informe o título do quiz.", QuizFormulario.validar(" ", listOf(perguntaValida)))
    }

    @Test
    fun `rejeita tempo fora da faixa`() {
        val erro = QuizFormulario.validar("Quiz", listOf(perguntaValida.copy(tempo = "300")))
        assertTrue(erro!!.contains("tempo"))
    }

    @Test
    fun `rejeita alternativa correta vazia`() {
        val erro = QuizFormulario.validar("Quiz", listOf(perguntaValida.copy(indiceCorreta = 2)))
        assertTrue(erro!!.contains("correta"))
    }

    @Test
    fun `exige ao menos duas alternativas`() {
        val erro = QuizFormulario.validar("Quiz", listOf(perguntaValida.copy(alternativas = listOf("", "4", "", ""))))
        assertTrue(erro!!.contains("duas alternativas"))
    }

    @Test
    fun `descarta alternativas vazias e preserva a correta`() {
        val requisicao = QuizFormulario.paraRequest(" Quiz ", "", listOf(perguntaValida))
        val alternativas = requisicao.perguntas.single().alternativas
        assertEquals("Quiz", requisicao.titulo)
        assertNull(requisicao.descricao)
        assertEquals(2, alternativas.size)
        assertEquals("4", alternativas.single { it.correta }.texto)
    }

    @Test
    fun `converte quiz da API completando quatro campos`() {
        val quiz = QuizDetalhe(
            id = 1, titulo = "Q", descricao = null,
            perguntas = listOf(
                PerguntaDetalhe(
                    id = 10, enunciado = "P?", tempoLimiteSegundos = 15, ordem = 0,
                    alternativas = listOf(AlternativaDetalhe(100, "Sim", false), AlternativaDetalhe(101, "Não", true)),
                ),
            ),
        )
        var chave = 0L
        val formulario = QuizFormulario.paraFormulario(quiz) { chave++ }.single()
        assertEquals(listOf("Sim", "Não", "", ""), formulario.alternativas)
        assertEquals(1, formulario.indiceCorreta)
        assertEquals("15", formulario.tempo)
    }
}
