package PainelSenhas.gerador.estatistica;

import PainelSenhas.gerador.model.Senha;
import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class EstatisticaServiceTest {
    private final EstatisticaService service = new EstatisticaService(GerenciadorSenhasService.getInstancia());

    // Usa horários e durações conhecidos para testar as fórmulas sem depender do relógio.
    private Senha senha(TipoSenha tipo, int guiche, Long espera, Long atendimento, LocalDateTime chegada) {
        return new Senha("TESTE", tipo) {
            @Override public int getGuiche() { return guiche; }
            @Override public Long getTempoEsperaSegundos() { return espera; }
            @Override public Long getTempoAtendimentoSegundos() { return atendimento; }
            @Override public LocalDateTime getHoraGeracao() { return chegada; }
        };
    }

    @Test
    void calculaMediasDesviosEChegadas() {
        var agora = LocalDateTime.of(2026, 12, 1, 12, 0);
        var a = senha(TipoSenha.NORMAL, 1, 10L, 20L, agora.minusMinutes(10));
        var b = senha(TipoSenha.PREFERENCIAL, 1, 30L, 40L, agora.minusMinutes(20));
        var c = senha(TipoSenha.NORMAL, 2, 20L, null, agora.minusMinutes(70));
        var aguardando = senha(TipoSenha.NORMAL, 0, null, null, agora.minusMinutes(5));
        var resultado = service.calcular(List.of(a,b,c), List.of(a,b,c,aguardando), agora);
        assertEquals(3L, resultado.totalAtendidas());
        assertEquals(2L, resultado.totalConcluidas());
        assertEquals(20.0, resultado.tempoMedioEsperaSegundos(), 0.001);
        assertEquals(10.0, resultado.desvioPadraoEsperaSegundos(), 0.001);
        assertEquals(30.0, resultado.tempoMedioAtendimentoSegundos(), 0.001);
        assertEquals(Math.sqrt(200), resultado.desvioPadraoAtendimentoSegundos(), 0.001);
        assertEquals(20.0, resultado.metricasPorGuiche().get(1).esperaMediaSegundos(), 0.001);
        assertNull(resultado.metricasPorGuiche().get(2).atendimentoMedioSegundos());
        assertEquals(30.0, resultado.metricasPorSetor().get("Recepção").atendimentoMedioSegundos(), 0.001);
        assertEquals(2L, resultado.taxaChegadaPorHora().get(TipoSenha.NORMAL).longValue());
        assertEquals(1L, resultado.taxaChegadaPorHora().get(TipoSenha.PREFERENCIAL).longValue());
    }

    @Test
    void naoInventaMediasSemDados() {
        var resultado = service.calcular(List.of(), List.of(), LocalDateTime.now());
        assertNull(resultado.tempoMedioEsperaSegundos());
        assertNull(resultado.tempoMedioAtendimentoSegundos());
        assertNull(resultado.desvioPadraoAtendimentoSegundos());
        assertEquals(0L, resultado.taxaChegadaPorHora().get(TipoSenha.NORMAL).longValue());
        assertTrue(resultado.metricasPorGuiche().isEmpty());
    }

    @Test
    void incluiSenhasAguardandoNaTaxaDeChegada() {
        var gerenciador = GerenciadorSenhasService.getInstancia();
        gerenciador.resetar();
        try {
            gerenciador.gerarSenha(TipoSenha.NORMAL);
            gerenciador.gerarSenha(TipoSenha.PREFERENCIAL);
            gerenciador.chamarProxima(TipoSenha.NORMAL, 1);
            var resultado = service.calcular();
            assertEquals(1L, resultado.totalAtendidas());
            assertEquals(0L, resultado.totalConcluidas());
            assertEquals(1L, resultado.taxaChegadaPorHora().get(TipoSenha.NORMAL).longValue());
            assertEquals(1L, resultado.taxaChegadaPorHora().get(TipoSenha.PREFERENCIAL).longValue());
        } finally {
            gerenciador.resetar();
        }
    }
}
