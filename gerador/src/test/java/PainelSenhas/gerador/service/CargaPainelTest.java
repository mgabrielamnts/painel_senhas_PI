package PainelSenhas.gerador.service;

import PainelSenhas.gerador.estatistica.EstatisticaService;
import PainelSenhas.gerador.model.StatusSenha;
import PainelSenhas.gerador.model.TipoSenha;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class CargaPainelTest {
    @TempDir Path pasta;

    @Test
    void emissoesConcorrentesChamadasEmCincoGuichesERecuperacao() throws Exception {
        Path banco = pasta.resolve("carga");
        var g = new GerenciadorSenhasService(banco);
        int total = 240;
        var executor = Executors.newFixedThreadPool(16);
        try {
            List<Callable<String>> emissoes = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                TipoSenha tipo = i % 2 == 0 ? TipoSenha.NORMAL : TipoSenha.PREFERENCIAL;
                emissoes.add(() -> g.gerarSenha(tipo).getNumero());
            }
            var numeros = new HashSet<String>();
            for (var f : executor.invokeAll(emissoes, 90, TimeUnit.SECONDS)) {
                assertTrue(numeros.add(f.get()));
            }
            assertEquals(total, numeros.size());
            for (var tipo : TipoSenha.values()) {
                assertEquals(120, g.getTamanhoFila(tipo));
                String prefixo = tipo == TipoSenha.NORMAL ? "N" : "P";
                for (int i = 1; i <= 120; i++) {
                    assertEquals(i, g.consultarSenha(String.format(prefixo + "%03d", i)).posicaoNaFila());
                }
            }
            // Cinco guichês chamam em paralelo, com duas filas independentes.
            List<Callable<String>> chamadas = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                int guiche = i % 5 + 1;
                TipoSenha tipo = i % 2 == 0 ? TipoSenha.NORMAL : TipoSenha.PREFERENCIAL;
                chamadas.add(() -> g.chamarProxima(tipo, guiche).getNumero());
            }
            var chamadasUnicas = new HashSet<String>();
            for (var f : executor.invokeAll(chamadas, 90, TimeUnit.SECONDS)) {
                assertTrue(chamadasUnicas.add(f.get()));
            }
            assertEquals(numeros, chamadasUnicas);
            assertEquals(0, g.getTamanhoFila(TipoSenha.NORMAL));
            assertEquals(0, g.getTamanhoFila(TipoSenha.PREFERENCIAL));
            assertEquals(5, g.getAtendimentosEmAndamento().size());
            assertEquals(20, g.getHistorico().size());
            var ativos = g.getAtendimentosEmAndamento();
            ativos.forEach((guiche, numero) -> g.finalizarAtendimento(guiche, numero));
            var stats = new EstatisticaService(g).calcular();
            assertEquals(total, stats.totalAtendidas());
            assertEquals(total, stats.totalConcluidas());
            assertEquals(120L, stats.taxaChegadaPorHora().get(TipoSenha.NORMAL).longValue());
            assertEquals(120L, stats.taxaChegadaPorHora().get(TipoSenha.PREFERENCIAL).longValue());
            assertEquals(5, stats.metricasPorGuiche().size());
            var recuperado = new GerenciadorSenhasService(banco);
            for (String numero : numeros) {
                assertEquals(StatusSenha.ATENDIDA, recuperado.consultarSenha(numero).status());
            }
            assertEquals(total, new EstatisticaService(recuperado).calcular().totalConcluidas());
            assertEquals("N121", recuperado.gerarSenha(TipoSenha.NORMAL).getNumero());
            assertEquals("P121", recuperado.gerarSenha(TipoSenha.PREFERENCIAL).getNumero());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void chamadasInvalidasNaoAlteramFilaNemAtendimento() {
        var g = new GerenciadorSenhasService(pasta.resolve("invalidos"));
        String numero = g.gerarSenha(TipoSenha.NORMAL).getNumero();
        assertThrows(IllegalArgumentException.class, () -> g.chamarProxima(TipoSenha.NORMAL, 0));
        assertThrows(IllegalArgumentException.class, () -> g.chamarProxima(TipoSenha.NORMAL, 6));
        assertEquals(1, g.getTamanhoFila(TipoSenha.NORMAL));
        g.chamarProxima(TipoSenha.NORMAL, 1);
        assertThrows(IllegalStateException.class, () -> g.chamarProxima(TipoSenha.NORMAL, 1));
        assertThrows(IllegalStateException.class, () -> g.finalizarAtendimento(2, numero));
        assertThrows(IllegalStateException.class, () -> g.finalizarAtendimento(1, "N999"));
        assertEquals(StatusSenha.EM_ATENDIMENTO, g.consultarSenha(numero).status());
        g.finalizarAtendimento(1, numero);
        assertThrows(IllegalStateException.class, () -> g.finalizarAtendimento(1, numero));
        assertEquals(StatusSenha.ATENDIDA, g.consultarSenha(numero).status());
        assertNull(g.consultarSenha("P999"));
    }

    @Test
    void numeracaoAcimaDe999NaoColide() {
        var fabrica = new PainelSenhas.gerador.factory.SenhaNormalFactory();
        assertEquals("N999", fabrica.criarSenha(999).getNumero());
        assertEquals("N1000", fabrica.criarSenha(1000).getNumero());
        assertEquals("N1001", fabrica.criarSenha(1001).getNumero());
    }
}
