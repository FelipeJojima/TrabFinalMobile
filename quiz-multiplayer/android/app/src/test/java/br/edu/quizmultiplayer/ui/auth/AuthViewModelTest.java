package br.edu.quizmultiplayer.ui.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AuthViewModelTest {

    @Test
    public void loginValidoNaoExigeNome() {
        assertNull(AuthViewModel.validar(false, "", "ana@teste.com", "123456"));
    }

    @Test
    public void cadastroExigeNome() {
        assertEquals("Informe o seu nome.", AuthViewModel.validar(true, " ", "ana@teste.com", "123456"));
    }

    @Test
    public void senhaCurtaEhRecusada() {
        assertEquals("A senha deve ter pelo menos 6 caracteres.",
                AuthViewModel.validar(false, "", "ana@teste.com", "123"));
    }
}
