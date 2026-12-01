package PainelSenhas.gerador.estatistica;

import PainelSenhas.gerador.model.Senha;
import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Calcula métricas simples sobre o fluxo de atendimento a partir do
 * registro de senhas já chamadas: tempo médio de espera, desvio padrão
 * e distribuição de atendimentos por guichê — dados que ajudam a gestão
 * da unidade a enxergar gargalos (ex.: um guichê muito mais lento, ou
 * sobrecarregado, que os demais).
 * <p>
 * Não guarda estado próprio: lê sempre o registro atual do Singleton
 * {@link GerenciadorSenhasService}, então pode ser instanciado à vontade.
 */
public class EstatisticaService {

    private final GerenciadorSenhasService gerenciador;

    public EstatisticaService(GerenciadorSenhasService gerenciador) {
        this.gerenciador = gerenciador;
    }

    public EstatisticaResumo calcular() {
        List<Senha> atendidas = gerenciador.getRegistroAtendimentos();

        Map<Integer, Long> atendimentosPorGuiche = new TreeMap<>(
                atendidas.stream()
                        .collect(Collectors.groupingBy(Senha::getGuiche, Collectors.counting()))
        );

        double mediaSenhasPorGuiche = atendimentosPorGuiche.isEmpty()
                ? 0.0
                : atendidas.size() / (double) atendimentosPorGuiche.size();

        List<Long> temposEspera = temposDeEspera(atendidas);

        Double tempoMedioEsperaSegundos = media(temposEspera);
        Double desvioPadraoEsperaSegundos = desvioPadrao(temposEspera, tempoMedioEsperaSegundos);

        Map<TipoSenha, Double> tempoMedioEsperaPorTipo = new EnumMap<>(TipoSenha.class);
        for (TipoSenha tipo : TipoSenha.values()) {
            List<Long> temposDoTipo = temposDeEspera(
                    atendidas.stream().filter(s -> s.getTipo() == tipo).collect(Collectors.toList())
            );
            tempoMedioEsperaPorTipo.put(tipo, media(temposDoTipo));
        }

        return new EstatisticaResumo(
                atendidas.size(),
                atendimentosPorGuiche,
                mediaSenhasPorGuiche,
                tempoMedioEsperaSegundos,
                desvioPadraoEsperaSegundos,
                tempoMedioEsperaPorTipo
        );
    }

    private List<Long> temposDeEspera(List<Senha> senhas) {
        return senhas.stream()
                .map(Senha::getTempoEsperaSegundos)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    private Double media(List<Long> valores) {
        if (valores.isEmpty()) {
            return null;
        }
        return valores.stream().mapToLong(Long::longValue).average().orElse(0.0);
    }

    /**
     * Desvio padrão amostral (divide por n-1). Exige ao menos 2 valores
     * para fazer sentido estatisticamente.
     */
    private Double desvioPadrao(List<Long> valores, Double media) {
        if (media == null || valores.size() < 2) {
            return null;
        }

        double somaDosQuadrados = valores.stream()
                .mapToDouble(v -> Math.pow(v - media, 2))
                .sum();

        return Math.sqrt(somaDosQuadrados / (valores.size() - 1));
    }
}
