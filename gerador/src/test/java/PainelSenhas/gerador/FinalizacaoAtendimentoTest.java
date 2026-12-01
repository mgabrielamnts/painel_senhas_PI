package PainelSenhas.gerador;

import PainelSenhas.gerador.api.AtendimentoApiController;
import PainelSenhas.gerador.api.PainelApiController;
import PainelSenhas.gerador.model.StatusSenha;
import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class FinalizacaoAtendimentoTest {

    private final GerenciadorSenhasService gerenciador = GerenciadorSenhasService.getInstancia();
    private final AtendimentoApiController atendimento = new AtendimentoApiController();

    @BeforeEach
    @AfterEach
    void limparFilas() {
        gerenciador.resetar();
    }

    @Test
    void deveFinalizarSenhaELiberarGuiche() {
        var senha = gerenciador.gerarSenha(TipoSenha.NORMAL);
        var proxima = gerenciador.gerarSenha(TipoSenha.NORMAL);
        atendimento.chamar(1, TipoSenha.NORMAL);

        assertEquals(1, gerenciador.getTamanhoFila(TipoSenha.NORMAL));
        assertThrows(ResponseStatusException.class, () -> atendimento.finalizar(2, senha.getNumero()));
        assertThrows(ResponseStatusException.class, () -> atendimento.finalizar(1, proxima.getNumero()));

        atendimento.finalizar(1, senha.getNumero());
        assertEquals(StatusSenha.ATENDIDA, gerenciador.consultarSenha(senha.getNumero()).status());
        assertNotNull(senha.getHoraFinalizacao());
        assertTrue(senha.getTempoAtendimentoSegundos() >= 0);
        assertNull(new PainelApiController().estado().get("senhaNormalAtual"));
        assertEquals(1, gerenciador.getHistorico().size());
        assertThrows(ResponseStatusException.class, () -> atendimento.finalizar(1, senha.getNumero()));

        atendimento.chamar(1, TipoSenha.NORMAL);
        assertEquals(proxima.getNumero(), gerenciador.getSenhaNormalAtual().getNumero());
    }

    @Test
    void deveFinalizarAnteriorAoChamarProximaDeQualquerTipo() {
        var primeira = gerenciador.gerarSenha(TipoSenha.NORMAL);
        var segunda = gerenciador.gerarSenha(TipoSenha.PREFERENCIAL);
        var outra = gerenciador.gerarSenha(TipoSenha.NORMAL);
        atendimento.chamar(1, TipoSenha.NORMAL);
        atendimento.chamar(2, TipoSenha.NORMAL);

        atendimento.chamar(1, TipoSenha.PREFERENCIAL);
        assertEquals(StatusSenha.ATENDIDA, primeira.getStatus());
        assertNotNull(primeira.getTempoAtendimentoSegundos());
        assertEquals(StatusSenha.EM_ATENDIMENTO, segunda.getStatus());
        assertEquals(StatusSenha.EM_ATENDIMENTO, outra.getStatus());
        assertEquals(outra.getNumero(), gerenciador.getSenhaNormalAtual().getNumero());
        assertEquals(segunda.getNumero(), gerenciador.getSenhaPreferencialAtual().getNumero());
        assertEquals(3, gerenciador.getHistorico().size());
    }

    @Test
    void naoDeveCriarSenhaNemEncerrarAtendimentoComFilaVazia() {
        var senha = gerenciador.gerarSenha(TipoSenha.NORMAL);
        atendimento.chamar(1, TipoSenha.NORMAL);
        var erro = assertThrows(ResponseStatusException.class, () -> atendimento.chamar(1, TipoSenha.NORMAL));
        assertEquals(409, erro.getStatusCode().value());
        assertEquals(StatusSenha.EM_ATENDIMENTO, senha.getStatus());
        assertEquals(1, gerenciador.getHistorico().size());
        assertThrows(ResponseStatusException.class, () -> atendimento.chamar(2, TipoSenha.PREFERENCIAL));
        assertEquals(1, gerenciador.getHistorico().size());
        atendimento.finalizar(1, senha.getNumero());
        assertEquals(StatusSenha.ATENDIDA, senha.getStatus());
    }

    @Test
    void deveManterAtendimentoDeOutroGuiche() {
        var normal = gerenciador.gerarSenha(TipoSenha.NORMAL);
        var preferencial = gerenciador.gerarSenha(TipoSenha.PREFERENCIAL);
        atendimento.chamar(1, TipoSenha.NORMAL);
        atendimento.chamar(2, TipoSenha.PREFERENCIAL);
        atendimento.finalizar(1, normal.getNumero());
        assertEquals(StatusSenha.EM_ATENDIMENTO, gerenciador.consultarSenha(preferencial.getNumero()).status());
        assertEquals(preferencial.getNumero(), gerenciador.getSenhaPreferencialAtual().getNumero());
        assertThrows(ResponseStatusException.class, () -> atendimento.chamar(6, TipoSenha.NORMAL));
    }
}
