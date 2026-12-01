package PainelSenhas.gerador.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Representa uma senha de atendimento (Model, na arquitetura MVC do projeto).
 * <p>
 * O estado da senha muda através dos métodos de chamada e finalização, que
 * concentram essas regras dentro do próprio objeto,
 * em vez de deixá-la espalhada em setters públicos usados pelo serviço.
 * O horário de geração e o horário da chamada ficam registrados para que a
 * camada de estatística calcule o tempo de espera de cada senha.
 */
public class Senha {

    private final String numero;
    private final TipoSenha tipo;
    private final LocalDateTime horaGeracao;

    private StatusSenha status;
    private int guiche;
    private LocalDateTime horaChamada;
    private LocalDateTime horaFinalizacao;

    public Senha(String numero, TipoSenha tipo) {
        this(numero, tipo, StatusSenha.AGUARDANDO, 0, LocalDateTime.now(), null, null);
    }

    // Reconstrói uma senha salva sem alterar seus horários originais.
    private Senha(String numero, TipoSenha tipo, StatusSenha status, int guiche,
                  LocalDateTime horaGeracao, LocalDateTime horaChamada, LocalDateTime horaFinalizacao) {
        this.numero = numero;
        this.tipo = tipo;
        this.status = status;
        this.guiche = guiche;
        this.horaGeracao = horaGeracao;
        this.horaChamada = horaChamada;
        this.horaFinalizacao = horaFinalizacao;
    }

    public static Senha restaurar(String numero, TipoSenha tipo, StatusSenha status, int guiche,
                                  LocalDateTime horaGeracao, LocalDateTime horaChamada, LocalDateTime horaFinalizacao) {
        return new Senha(numero, tipo, status, guiche, horaGeracao, horaChamada, horaFinalizacao);
    }

    /**
     * Marca a senha como chamada para um guichê: atualiza status, guichê
     * e registra o horário da chamada (usado depois para o cálculo do
     * tempo de espera).
     */
    public void marcarComoChamada(int guiche) {
        if (status != StatusSenha.AGUARDANDO) {
            throw new IllegalStateException("A senha não está aguardando.");
        }
        this.guiche = guiche;
        this.status = StatusSenha.EM_ATENDIMENTO;
        this.horaChamada = LocalDateTime.now();
    }

    /**
     * @return tempo de espera em segundos, da geração até a chamada,
     * ou {@code null} se a senha ainda estiver aguardando na fila.
     * Usado pela camada de estatística (só entra na média quem já foi
     * efetivamente chamado).
     */
    public Long getTempoEsperaSegundos() {
        if (horaChamada == null) {
            return null;
        }
        return Duration.between(horaGeracao, horaChamada).getSeconds();
    }

    /**
     * @return há quantos segundos esta senha foi gerada, até agora (se ainda
     * aguarda na fila) ou até o momento em que foi chamada. Usado pela tela
     * de acompanhamento para mostrar "você já espera há X" em tempo real.
     */
    public long getTempoDecorridoSegundos() {
        LocalDateTime fim = horaChamada != null ? horaChamada : LocalDateTime.now();
        return Duration.between(horaGeracao, fim).getSeconds();
    }

    // Registra o fim do atendimento para calcular sua duração.
    public void marcarComoAtendida() {
        if (status != StatusSenha.EM_ATENDIMENTO) {
            throw new IllegalStateException("A senha não está em atendimento.");
        }
        horaFinalizacao = LocalDateTime.now();
        status = StatusSenha.ATENDIDA;
    }

    public LocalDateTime getHoraFinalizacao() {
        return horaFinalizacao;
    }

    public Long getTempoAtendimentoSegundos() {
        if (horaChamada == null || horaFinalizacao == null) {
            return null;
        }
        return Duration.between(horaChamada, horaFinalizacao).getSeconds();
    }

    public String getNumero() {
        return numero;
    }

    public TipoSenha getTipo() {
        return tipo;
    }

    public StatusSenha getStatus() {
        return status;
    }

    public int getGuiche() {
        return guiche;
    }

    public LocalDateTime getHoraGeracao() {
        return horaGeracao;
    }

    public LocalDateTime getHoraChamada() {
        return horaChamada;
    }
}
