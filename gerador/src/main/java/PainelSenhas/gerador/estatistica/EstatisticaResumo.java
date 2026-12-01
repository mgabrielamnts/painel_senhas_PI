package PainelSenhas.gerador.estatistica;

import PainelSenhas.gerador.model.TipoSenha;

import java.util.Map;

/**
 * Retrato estatístico do atendimento em um dado momento (DTO somente leitura).
 * <p>
 * Tempos são expressos em segundos. Campos {@code Double}/{@code null}
 * indicam que ainda não há dados suficientes para o cálculo
 * (ex.: nenhuma senha chamada ainda).
 *
 * @param totalAtendidas              total de senhas já chamadas
 * @param atendimentosPorGuiche       quantas senhas cada guichê já atendeu
 * @param mediaSenhasPorGuiche        média de senhas atendidas por guichê em uso
 * @param tempoMedioEsperaSegundos    tempo médio entre gerar e chamar a senha
 * @param desvioPadraoEsperaSegundos  dispersão do tempo de espera (amostral)
 * @param tempoMedioEsperaPorTipo     tempo médio de espera separado por tipo de senha
 */
public record EstatisticaResumo(
        long totalAtendidas,
        Map<Integer, Long> atendimentosPorGuiche,
        double mediaSenhasPorGuiche,
        Double tempoMedioEsperaSegundos,
        Double desvioPadraoEsperaSegundos,
        Map<TipoSenha, Double> tempoMedioEsperaPorTipo
) {
}
