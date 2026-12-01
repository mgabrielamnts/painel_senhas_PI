package PainelSenhas.gerador.service;

import PainelSenhas.gerador.estatistica.EstatisticaService;
import PainelSenhas.gerador.model.StatusSenha;
import PainelSenhas.gerador.model.TipoSenha;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class PersistenciaSenhasTest {

    @TempDir
    Path pasta;

    @Test
    void recuperaFilasHistoricoHorariosESequencia() {
        Path banco = pasta.resolve("painel");
        var inicial = new GerenciadorSenhasService(banco);
        var primeira = inicial.gerarSenha(TipoSenha.NORMAL);
        var segunda = inicial.gerarSenha(TipoSenha.NORMAL);
        var terceira = inicial.gerarSenha(TipoSenha.NORMAL);
        var preferencial = inicial.gerarSenha(TipoSenha.PREFERENCIAL);
        inicial.chamarProxima(TipoSenha.NORMAL, 1);
        inicial.chamarProxima(TipoSenha.NORMAL, 1);

        // Uma nova instância recupera os dados do arquivo, sem usar a memória anterior.
        var recuperado = new GerenciadorSenhasService(banco);
        assertEquals(StatusSenha.ATENDIDA, recuperado.consultarSenha(primeira.getNumero()).status());
        assertEquals(StatusSenha.EM_ATENDIMENTO, recuperado.consultarSenha(segunda.getNumero()).status());
        assertEquals(segunda.getNumero(), recuperado.getAtendimentosEmAndamento().get(1));
        assertEquals(1, recuperado.getTamanhoFila(TipoSenha.NORMAL));
        assertEquals(1, recuperado.getTamanhoFila(TipoSenha.PREFERENCIAL));
        assertEquals(1, recuperado.consultarSenha(terceira.getNumero()).posicaoNaFila());
        assertEquals(1, recuperado.consultarSenha(preferencial.getNumero()).posicaoNaFila());
        assertEquals(segunda.getNumero(), recuperado.getHistorico().get(0).getNumero());
        assertEquals(primeira.getHoraGeracao(), recuperado.getHistorico().get(1).getHoraGeracao());
        assertEquals(primeira.getHoraChamada(), recuperado.getHistorico().get(1).getHoraChamada());
        assertEquals(primeira.getHoraFinalizacao(), recuperado.getHistorico().get(1).getHoraFinalizacao());

        var stats = new EstatisticaService(recuperado).calcular();
        assertEquals(2L, stats.totalAtendidas());
        assertEquals(1L, stats.totalConcluidas());
        assertEquals(3L, stats.taxaChegadaPorHora().get(TipoSenha.NORMAL).longValue());
        assertEquals(1L, stats.taxaChegadaPorHora().get(TipoSenha.PREFERENCIAL).longValue());
        assertEquals("N004", recuperado.gerarSenha(TipoSenha.NORMAL).getNumero());
        assertEquals("P002", recuperado.gerarSenha(TipoSenha.PREFERENCIAL).getNumero());

        recuperado.finalizarAtendimento(1, segunda.getNumero());
        var novamente = new GerenciadorSenhasService(banco);
        assertEquals(StatusSenha.ATENDIDA, novamente.consultarSenha(segunda.getNumero()).status());
        assertTrue(novamente.getAtendimentosEmAndamento().isEmpty());
        assertEquals(terceira.getNumero(), novamente.chamarProxima(TipoSenha.NORMAL, 2).getNumero());
    }

    @Test
    void bancoVazioEFilasMantemOrdemAposReinicio() {
        Path banco = pasta.resolve("filas");
        var inicial = new GerenciadorSenhasService(banco);
        assertTrue(inicial.getRegistroSenhasEmitidas().isEmpty());
        inicial.gerarSenha(TipoSenha.PREFERENCIAL);
        inicial.gerarSenha(TipoSenha.PREFERENCIAL);
        inicial.gerarSenha(TipoSenha.NORMAL);
        var recuperado = new GerenciadorSenhasService(banco);
        assertEquals("P001", recuperado.chamarProxima(TipoSenha.PREFERENCIAL, 2).getNumero());
        assertEquals("P002", recuperado.chamarProxima(TipoSenha.PREFERENCIAL, 3).getNumero());
        assertEquals("N001", recuperado.chamarProxima(TipoSenha.NORMAL, 1).getNumero());
        var novamente = new GerenciadorSenhasService(banco);
        assertEquals(3, novamente.getAtendimentosEmAndamento().size());
        assertEquals("N001", novamente.getHistorico().get(0).getNumero());
    }
}
