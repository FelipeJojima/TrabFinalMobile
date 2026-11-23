package br.edu.quizmultiplayer.ui.partida

import androidx.lifecycle.SavedStateHandle
import br.edu.quizmultiplayer.data.Resultado
import br.edu.quizmultiplayer.data.remote.AlternativaPartida
import br.edu.quizmultiplayer.data.remote.EntrarSalaResponse
import br.edu.quizmultiplayer.data.remote.EstadoSala
import br.edu.quizmultiplayer.data.remote.JogadorResumo
import br.edu.quizmultiplayer.data.remote.PerguntaPartida
import br.edu.quizmultiplayer.data.remote.RespostaRegistrada
import br.edu.quizmultiplayer.data.remote.SalaCriada
import br.edu.quizmultiplayer.data.remote.StatusSala
import br.edu.quizmultiplayer.data.repository.SalaRepository
import br.edu.quizmultiplayer.ui.navigation.Papel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PartidaViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val repositorio = SalaRepositoryFalso()
    private var agoraMs = 0L

    @Before
    fun configurar() = Dispatchers.setMain(dispatcher)

    @After
    fun limpar() = Dispatchers.resetMain()

    @Test
    fun `jogador responde uma unica vez por pergunta`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()

        vm.responder(10)
        vm.responder(11)

        assertEquals(listOf(10L), repositorio.respostasEnviadas)
        assertEquals(10L, vm.ui.value.alternativaEnviadaId)
        vm.pararAtualizacao()
    }

    @Test
    fun `falha de rede libera nova tentativa`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        repositorio.resultadoResposta = Resultado.Erro("Sem conexão")
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()

        vm.responder(10)

        assertNull(vm.ui.value.alternativaEnviadaId)
        assertEquals("Sem conexão", vm.ui.value.mensagem)
        vm.pararAtualizacao()
    }

    @Test
    fun `conflito de resposta duplicada mantem a escolha`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        repositorio.resultadoResposta = Resultado.Erro("Você já respondeu", codigoHttp = 409)
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()

        vm.responder(10)

        assertEquals(10L, vm.ui.value.alternativaEnviadaId)
        vm.pararAtualizacao()
    }

    @Test
    fun `nova pergunta libera o jogador para responder de novo`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA, perguntaId = 1)
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()
        vm.responder(10)

        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA, perguntaId = 2)
        advanceTimeBy(PartidaViewModel.INTERVALO_POLLING_MS + 1)

        assertEquals(2L, vm.ui.value.estado?.pergunta?.id)
        assertNull(vm.ui.value.alternativaEnviadaId)
        vm.pararAtualizacao()
    }

    @Test
    fun `polling para ao finalizar e carrega o ranking`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        repositorio.proximosEstados += estado(StatusSala.FINALIZADA, perguntaId = null)
        val vm = criarViewModel(Papel.JOGADOR)

        vm.iniciarAtualizacao()
        advanceTimeBy(PartidaViewModel.INTERVALO_POLLING_MS + 1)
        assertEquals(2, repositorio.consultasDeEstado)
        assertEquals("Bia", vm.ui.value.rankingFinal.first().apelido)

        advanceTimeBy(PartidaViewModel.INTERVALO_POLLING_MS * 5)
        assertEquals(2, repositorio.consultasDeEstado)
    }

    @Test
    fun `anfitriao avanca enviando a versao que esta vendo`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.RESULTADO_PERGUNTA, versao = 7)
        val vm = criarViewModel(Papel.ANFITRIAO)
        vm.iniciarAtualizacao()

        vm.avancar()

        assertEquals(7L, repositorio.versaoEnviadaAoAvancar)
        vm.pararAtualizacao()
    }

    @Test
    fun `anfitriao nao envia respostas`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        val vm = criarViewModel(Papel.ANFITRIAO)
        vm.iniciarAtualizacao()

        vm.responder(10)

        assertTrue(repositorio.respostasEnviadas.isEmpty())
        vm.pararAtualizacao()
    }

    @Test
    fun `encerrar partida leva ao ranking final`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        val vm = criarViewModel(Papel.ANFITRIAO)
        vm.iniciarAtualizacao()

        vm.encerrarPartida()

        assertEquals(StatusSala.FINALIZADA, vm.ui.value.estado?.status)
        assertEquals("Bia", vm.ui.value.rankingFinal.first().apelido)
        vm.pararAtualizacao()
    }

    @Test
    fun `avisa quando a partida avancou durante a ausencia`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA, perguntaId = 1, numero = 1)
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()
        vm.pararAtualizacao()

        agoraMs += 40_000
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA, perguntaId = 3, numero = 3)
        vm.iniciarAtualizacao()

        assertTrue(vm.ui.value.mensagem.orEmpty().contains("avançou 2 pergunta"))
        vm.pararAtualizacao()
    }

    @Test
    fun `avisa ausencia longa mesmo sem perder pergunta`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()
        vm.pararAtualizacao()

        agoraMs += PartidaViewModel.LIMITE_AUSENCIA_MS + 1
        vm.iniciarAtualizacao()

        assertTrue(vm.ui.value.mensagem.orEmpty().contains("ausente"))
        vm.pararAtualizacao()
    }

    @Test
    fun `ausencia curta como girar a tela nao gera aviso`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()
        vm.pararAtualizacao()

        agoraMs += 500
        vm.iniciarAtualizacao()

        assertNull(vm.ui.value.mensagem)
        vm.pararAtualizacao()
    }

    @Test
    fun `avisa quando a partida terminou durante a ausencia`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA)
        val vm = criarViewModel(Papel.JOGADOR)
        vm.iniciarAtualizacao()
        vm.pararAtualizacao()

        repositorio.proximosEstados += estado(StatusSala.FINALIZADA, perguntaId = null, numero = 2)
        vm.iniciarAtualizacao()

        assertTrue(vm.ui.value.mensagem.orEmpty().contains("terminou"))
    }

    @Test
    fun `anfitriao nao recebe aviso de ausencia`() = runTest(dispatcher) {
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA, numero = 1)
        val vm = criarViewModel(Papel.ANFITRIAO)
        vm.iniciarAtualizacao()
        vm.pararAtualizacao()

        agoraMs += 60_000
        repositorio.proximosEstados += estado(StatusSala.PERGUNTA_ATIVA, perguntaId = 4, numero = 4)
        vm.iniciarAtualizacao()

        assertNull(vm.ui.value.mensagem)
        vm.pararAtualizacao()
    }

    private fun criarViewModel(papel: Papel) = PartidaViewModel(
        savedStateHandle = SavedStateHandle(mapOf("codigo" to "ABC123", "papel" to papel.name)),
        repository = repositorio,
        relogio = { agoraMs },
    )

    private fun estado(status: StatusSala, perguntaId: Long? = 1, versao: Long = 1, numero: Int = 1) = EstadoSala(
        codigo = "ABC123",
        tituloQuiz = "Teste",
        status = status,
        versao = versao,
        numeroPerguntaAtual = numero,
        totalPerguntas = 2,
        tempoRestanteMs = 10_000,
        totalJogadores = 2,
        respostasRecebidas = 0,
        possuiProximaPergunta = true,
        pergunta = perguntaId?.let {
            PerguntaPartida(
                id = it,
                enunciado = "Pergunta $it",
                tempoLimiteSegundos = 20,
                alternativas = listOf(AlternativaPartida(10, "A", null), AlternativaPartida(11, "B", null)),
                alternativaCorretaId = null,
            )
        },
        minhaResposta = null,
        jogadorAtual = null,
        jogadores = emptyList(),
    )
}

/** Repositório em memória: devolve os estados enfileirados e registra o que o ViewModel enviou. */
private class SalaRepositoryFalso : SalaRepository {

    val proximosEstados = ArrayDeque<EstadoSala>()
    private var ultimoEstado: EstadoSala? = null

    var consultasDeEstado = 0
    val respostasEnviadas = mutableListOf<Long>()
    var resultadoResposta: Resultado<RespostaRegistrada> = Resultado.Sucesso(RespostaRegistrada(1, 10, "ok"))
    var versaoEnviadaAoAvancar: Long? = null

    override suspend fun obterEstado(codigo: String, comoJogador: Boolean): Resultado<EstadoSala> {
        consultasDeEstado++
        ultimoEstado = proximosEstados.removeFirstOrNull() ?: ultimoEstado
        return Resultado.Sucesso(checkNotNull(ultimoEstado) { "Nenhum estado configurado no teste" })
    }

    override suspend fun responder(codigo: String, alternativaId: Long): Resultado<RespostaRegistrada> {
        respostasEnviadas += alternativaId
        return resultadoResposta
    }

    override suspend fun avancar(codigo: String, versaoVista: Long): Resultado<EstadoSala> {
        versaoEnviadaAoAvancar = versaoVista
        return Resultado.Sucesso(checkNotNull(ultimoEstado))
    }

    override suspend fun encerrar(codigo: String): Resultado<EstadoSala> {
        val finalizado = checkNotNull(ultimoEstado).copy(status = StatusSala.FINALIZADA, pergunta = null)
        ultimoEstado = finalizado
        return Resultado.Sucesso(finalizado)
    }

    override suspend fun ranking(codigo: String): Resultado<List<JogadorResumo>> =
        Resultado.Sucesso(listOf(JogadorResumo(1, "Bia", 900), JogadorResumo(2, "Caio", 400)))

    override suspend fun iniciar(codigo: String): Resultado<EstadoSala> = error("Não usado nestes testes")
    override suspend fun criar(quizId: Long): Resultado<SalaCriada> = error("Não usado nestes testes")
    override suspend fun entrar(codigo: String, apelido: String): Resultado<EntrarSalaResponse> =
        error("Não usado nestes testes")
}
