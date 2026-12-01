package PainelSenhas.gerador.estatistica;

import PainelSenhas.gerador.model.Senha;
import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;

import java.time.LocalDateTime;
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
        synchronized (gerenciador) {
            return calcular(gerenciador.getRegistroAtendimentos(),
                    gerenciador.getRegistroSenhasEmitidas(), LocalDateTime.now());
        }
    }

    EstatisticaResumo calcular(List<Senha> atendidas, List<Senha> emitidas, LocalDateTime agora) {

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

        List<Long> temposAtendimento = temposDeAtendimento(atendidas);
        Double mediaAtendimento = media(temposAtendimento);

        Map<Integer, EstatisticaResumo.MetricasGrupo> metricasPorGuiche = new TreeMap<>();
        atendidas.stream().collect(Collectors.groupingBy(Senha::getGuiche))
                .forEach((guiche, senhas) -> metricasPorGuiche.put(guiche, calcularGrupo(senhas)));

        // Os cinco guichês atuais pertencem à recepção; ajustar se houver outros setores.
        Map<String, EstatisticaResumo.MetricasGrupo> metricasPorSetor = new TreeMap<>();
        atendidas.stream().collect(Collectors.groupingBy(senha -> setorDoGuiche(senha.getGuiche())))
                .forEach((setor, senhas) -> metricasPorSetor.put(setor, calcularGrupo(senhas)));

        // Taxa observada em uma janela móvel de uma hora, incluindo quem ainda aguarda.
        Map<TipoSenha, Long> taxaChegadaPorHora = new EnumMap<>(TipoSenha.class);
        for (TipoSenha tipo : TipoSenha.values()) {
            long quantidade = emitidas.stream()
                    .filter(senha -> senha.getTipo() == tipo)
                    .filter(senha -> senha.getHoraGeracao().isAfter(agora.minusHours(1))
                            && !senha.getHoraGeracao().isAfter(agora))
                    .count();
            taxaChegadaPorHora.put(tipo, quantidade);
        }

        return new EstatisticaResumo(
                atendidas.size(),
                atendimentosPorGuiche,
                mediaSenhasPorGuiche,
                tempoMedioEsperaSegundos,
                desvioPadraoEsperaSegundos,
                tempoMedioEsperaPorTipo,
                temposAtendimento.size(),
                mediaAtendimento,
                desvioPadrao(temposAtendimento, mediaAtendimento),
                metricasPorGuiche,
                metricasPorSetor,
                taxaChegadaPorHora
        );
    }

    private String setorDoGuiche(int guiche) {
        return guiche >= 1 && guiche <= 5 ? "Recepção" : "Não definido";
    }

    private EstatisticaResumo.MetricasGrupo calcularGrupo(List<Senha> senhas) {
        List<Long> espera = temposDeEspera(senhas);
        List<Long> atendimento = temposDeAtendimento(senhas);
        Double mediaEspera = media(espera);
        Double mediaAtendimento = media(atendimento);
        return new EstatisticaResumo.MetricasGrupo(senhas.size(), atendimento.size(),
                mediaEspera, mediaAtendimento,
                desvioPadrao(espera, mediaEspera), desvioPadrao(atendimento, mediaAtendimento));
    }

    private List<Long> temposDeAtendimento(List<Senha> senhas) {
        return senhas.stream().map(Senha::getTempoAtendimentoSegundos)
                .filter(Objects::nonNull).collect(Collectors.toList());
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
