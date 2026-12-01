package PainelSenhas.gerador;

import PainelSenhas.gerador.api.AtendimentoApiController;
import PainelSenhas.gerador.api.PainelApiController;
import PainelSenhas.gerador.api.SenhaApiController;
import PainelSenhas.gerador.model.StatusSenha;
import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FluxoAutoatendimentoTest {

    private final GerenciadorSenhasService gerenciador = GerenciadorSenhasService.getInstancia();

    @BeforeEach
    @AfterEach
    void limparFilas() {
        gerenciador.resetar();
    }

    @Test
    void deveAtualizarFilaEPainelAoRetirarEChamarSenha() {
        var senhas = new SenhaApiController();
        var atendimento = new AtendimentoApiController();
        var painel = new PainelApiController();

        // A senha retirada pelo celular entra na fila, mas ainda não foi chamada.
        var primeira = senhas.gerar(TipoSenha.NORMAL);
        var segunda = senhas.gerar(TipoSenha.NORMAL);
        senhas.gerar(TipoSenha.PREFERENCIAL);

        assertEquals(1, primeira.posicaoNaFila());
        assertEquals(2, segunda.posicaoNaFila());
        assertEquals(2, painel.estado().get("filaNormal"));
        assertEquals(1, painel.estado().get("filaPreferencial"));
        assertNull(painel.estado().get("senhaNormalAtual"));

        // Ao chamar, a primeira senha sai da fila e aparece no painel.
        atendimento.chamar(3, TipoSenha.NORMAL);
        assertEquals(primeira.numero(), gerenciador.getSenhaNormalAtual().getNumero());
        assertEquals(1, painel.estado().get("filaNormal"));
        assertEquals(1, painel.estado().get("filaPreferencial"));
        assertEquals(StatusSenha.EM_ATENDIMENTO, senhas.consultar(primeira.numero()).getBody().status());
        assertEquals(3, senhas.consultar(primeira.numero()).getBody().guiche());
        assertEquals(1, senhas.consultar(segunda.numero()).getBody().posicaoNaFila());
    }
}
