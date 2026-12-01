package PainelSenhas.gerador.service;

import PainelSenhas.gerador.factory.SenhaFactory;
import PainelSenhas.gerador.factory.SenhaFactoryProvider;
import PainelSenhas.gerador.model.Senha;
import PainelSenhas.gerador.model.StatusSenha;
import PainelSenhas.gerador.model.TipoSenha;
import lombok.Getter;
import PainelSenhas.gerador.repository.RepositorioSenhas;
import java.nio.file.Path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Queue;

/**
 * Singleton responsável por orquestrar todo o ciclo de vida das senhas:
 * geração (delegada à {@link SenhaFactoryProvider}, Factory Method),
 * fila de espera de cada tipo e chamada pelo atendente.
 * <p>
 * É a única instância do sistema que guarda esse estado — tanto a tela de
 * atendimento quanto o painel público e o totem de autoatendimento
 * conversam com o mesmo objeto, garantido pelo padrão Singleton.
 */
public class GerenciadorSenhasService {

    private static GerenciadorSenhasService instancia;
    private RepositorioSenhas repositorio;

    private int numeroNormal;
    private int numeroPreferencial;

    @Getter
    private Senha senhaAtual;

    @Getter
    private Senha senhaNormalAtual;

    @Getter
    private Senha senhaPreferencialAtual;

    // Filas de espera: quem retirou senha no totem e ainda não foi chamado.
    private final Queue<Senha> filaNormal = new LinkedList<>();
    private final Queue<Senha> filaPreferencial = new LinkedList<>();

    // Histórico exibido nas telas (só as últimas chamadas).
    private final List<Senha> historico = new ArrayList<>();

    // Registro completo de todas as senhas já chamadas, usado apenas
    // para os cálculos estatísticos (não tem limite de tamanho).
    private final List<Senha> registroAtendimentos = new ArrayList<>();

    private GerenciadorSenhasService() {
    }

    // Construtor usado nos testes de recuperação, com um banco temporário.
    GerenciadorSenhasService(Path caminhoBanco) {
        configurarPersistencia(caminhoBanco);
    }

    public synchronized void configurarPersistencia(Path caminhoBanco) {
        RepositorioSenhas novoRepositorio = new RepositorioSenhas(caminhoBanco);
        var registros = novoRepositorio.carregar();
        repositorio = novoRepositorio;
        restaurarRegistros(registros);
    }

    private void restaurarRegistros(List<RepositorioSenhas.Registro> registros) {
        limparMemoria();
        for (var registro : registros) {
            Senha senha = registro.senha();
            if (senha.getTipo() == TipoSenha.NORMAL) {
                numeroNormal = Math.max(numeroNormal, registro.sequencial());
            } else {
                numeroPreferencial = Math.max(numeroPreferencial, registro.sequencial());
            }
            if (senha.getStatus() == StatusSenha.AGUARDANDO) {
                getFila(senha.getTipo()).add(senha);
            } else if (registro.ordemChamada() > 0) {
                registroAtendimentos.add(senha);
                historico.add(0, senha);
                if (historico.size() > 20) historico.remove(historico.size() - 1);
            }
        }
        atualizarSenhasAtuais();
    }

    // Salva as senhas alteradas na mesma transação, inclusive a troca de paciente.
    private void persistir(Senha... senhas) {
        if (repositorio == null) return;
        List<RepositorioSenhas.Registro> registros = new ArrayList<>();
        for (Senha senha : senhas) {
            if (senha == null) continue;
            int sequencial = Integer.parseInt(senha.getNumero().substring(1));
            int ordemChamada = registroAtendimentos.indexOf(senha) + 1;
            registros.add(new RepositorioSenhas.Registro(senha, sequencial, ordemChamada));
        }
        try {
            repositorio.salvar(registros);
        } catch (RuntimeException erro) {
            // Se a gravação falhar, recupera o último estado confirmado no banco.
            try {
                restaurarRegistros(repositorio.carregar());
            } catch (RuntimeException recuperacao) {
                erro.addSuppressed(recuperacao);
            }
            throw erro;
        }
    }

    public static synchronized GerenciadorSenhasService getInstancia() {
        if (instancia == null) {
            instancia = new GerenciadorSenhasService();
        }
        return instancia;
    }

    /**
     * Gera uma nova senha e a coloca na fila de espera do seu tipo.
     * Usado pelo totem de autoatendimento: o paciente retira a senha
     * mas ela só é chamada depois, pelo atendente.
     */
    public synchronized Senha gerarSenha(TipoSenha tipo) {
        Senha senha = criarNovaSenha(tipo);
        getFila(tipo).add(senha);
        persistir(senha);
        return senha;
    }

    /**
     * Chama a próxima senha da fila de espera do tipo informado.
     * Finaliza a senha anterior do mesmo guichê quando há uma próxima
     * senha para chamar. Se a fila estiver vazia, não altera o atendimento.
     */
    public synchronized Senha chamarProxima(TipoSenha tipo, int guiche) {
        validarGuiche(guiche);
        Senha senha = getFila(tipo).peek();

        if (senha == null) {
            throw new IllegalStateException("Não há pacientes aguardando nesta fila.");
        }

        // Ao chamar o próximo paciente, encerra o anterior do mesmo guichê.
        Senha anterior = buscarAtendimentoAtual(guiche);
        if (anterior != null) {
            anterior.marcarComoAtendida();
            atualizarSenhasAtuais();
        }
        getFila(tipo).poll();

        senha.marcarComoChamada(guiche);

        senhaAtual = senha;

        if (tipo == TipoSenha.NORMAL) {
            senhaNormalAtual = senha;
        } else {
            senhaPreferencialAtual = senha;
        }

        historico.add(0, senha);
        if (historico.size() > 20) {
            historico.remove(historico.size() - 1);
        }

        registroAtendimentos.add(senha);
        persistir(anterior, senha);

        return senha;
    }

    // Busca a senha em atendimento no guichê selecionado.
    private Senha buscarAtendimentoAtual(int guiche) {
        return registroAtendimentos.stream()
                .filter(senha -> senha.getGuiche() == guiche && senha.getStatus() == StatusSenha.EM_ATENDIMENTO)
                .findFirst().orElse(null);
    }

    private void validarGuiche(int guiche) {
        if (guiche < 1 || guiche > 5) {
            throw new IllegalArgumentException("Guichê inválido.");
        }
    }

    public synchronized Map<Integer, String> getAtendimentosEmAndamento() {
        Map<Integer, String> atendimentos = new TreeMap<>();
        for (Senha senha : registroAtendimentos) {
            if (senha.getStatus() == StatusSenha.EM_ATENDIMENTO) {
                atendimentos.put(senha.getGuiche(), senha.getNumero());
            }
        }
        return atendimentos;
    }

    public synchronized Senha finalizarAtendimento(int guiche, String numero) {
        validarGuiche(guiche);
        Senha senha = buscarAtendimentoAtual(guiche);
        if (senha == null || !senha.getNumero().equals(numero)) {
            throw new IllegalStateException("Essa senha não está em atendimento no guichê.");
        }
        senha.marcarComoAtendida();

        // Mantém o histórico e atualiza as senhas que ainda estão em atendimento.
        atualizarSenhasAtuais();
        persistir(senha);
        return senha;
    }

    private void atualizarSenhasAtuais() {
        senhaAtual = ultimaSenhaEmAtendimento(null);
        senhaNormalAtual = ultimaSenhaEmAtendimento(TipoSenha.NORMAL);
        senhaPreferencialAtual = ultimaSenhaEmAtendimento(TipoSenha.PREFERENCIAL);
    }

    private Senha ultimaSenhaEmAtendimento(TipoSenha tipo) {
        for (int i = registroAtendimentos.size() - 1; i >= 0; i--) {
            Senha senha = registroAtendimentos.get(i);
            if (senha.getStatus() == StatusSenha.EM_ATENDIMENTO && (tipo == null || senha.getTipo() == tipo)) {
                return senha;
            }
        }
        return null;
    }

    private Senha criarNovaSenha(TipoSenha tipo) {
        int numero = (tipo == TipoSenha.NORMAL) ? ++numeroNormal : ++numeroPreferencial;

        SenhaFactory factory = SenhaFactoryProvider.getFactory(tipo);

        return factory.criarSenha(numero);
    }

    /**
     * @return quantas senhas daquele tipo estão aguardando na fila
     * (contando a mais recente retirada).
     */
    public synchronized int getTamanhoFila(TipoSenha tipo) {
        return getFila(tipo).size();
    }

    /**
     * @return a posição (1 = próxima a ser chamada) da senha com esse
     * número dentro da fila de espera do tipo, ou 0 se ela não estiver
     * mais na fila (já foi chamada, ou o número não existe).
     */
    public synchronized int getPosicaoNaFila(TipoSenha tipo, String numero) {
        int posicao = 1;

        for (Senha senha : getFila(tipo)) {
            if (senha.getNumero().equals(numero)) {
                return posicao;
            }
            posicao++;
        }

        return 0;
    }

    /**
     * Procura uma senha pelo número, em qualquer fase do atendimento:
     * ainda na fila de espera (de qualquer tipo) ou já chamada. É a consulta
     * usada pela tela mobile de acompanhamento, para o paciente saber a
     * posição na fila sem precisar perguntar ao atendente.
     *
     * @return os dados da senha encontrada, ou {@code null} se o número
     * não existir (ou já tiver sido apagado por um {@link #resetar()}).
     */
    public synchronized ConsultaSenha consultarSenha(String numero) {
        for (TipoSenha tipo : TipoSenha.values()) {
            int posicao = getPosicaoNaFila(tipo, numero);
            if (posicao > 0) {
                Senha senha = getFila(tipo).stream()
                        .filter(s -> s.getNumero().equals(numero))
                        .findFirst()
                        .orElse(null);

                long tempoDecorrido = senha != null ? senha.getTempoDecorridoSegundos() : 0L;

                return new ConsultaSenha(numero, tipo, StatusSenha.AGUARDANDO, null, posicao, tempoDecorrido);
            }
        }

        for (int i = registroAtendimentos.size() - 1; i >= 0; i--) {
            Senha senha = registroAtendimentos.get(i);
            if (senha.getNumero().equals(numero)) {
                return new ConsultaSenha(
                        senha.getNumero(),
                        senha.getTipo(),
                        senha.getStatus(),
                        senha.getGuiche(),
                        0,
                        senha.getTempoEsperaSegundos()
                );
            }
        }

        return null;
    }

    private Queue<Senha> getFila(TipoSenha tipo) {
        return tipo == TipoSenha.NORMAL ? filaNormal : filaPreferencial;
    }

    public synchronized List<Senha> getHistorico() {
        return Collections.unmodifiableList(new ArrayList<>(historico));
    }

    /**
     * @return todas as senhas já chamadas desde o último reset, para uso
     * exclusivo da camada de estatística.
     */
    public synchronized List<Senha> getRegistroAtendimentos() {
        return Collections.unmodifiableList(new ArrayList<>(registroAtendimentos));
    }

    // Inclui as senhas que ainda aguardam, necessárias para a taxa de chegada.
    public synchronized List<Senha> getRegistroSenhasEmitidas() {
        List<Senha> emitidas = new ArrayList<>(registroAtendimentos);
        emitidas.addAll(filaNormal);
        emitidas.addAll(filaPreferencial);
        return Collections.unmodifiableList(emitidas);
    }

    public synchronized void resetar() {
        if (repositorio != null) repositorio.limpar();
        limparMemoria();
    }

    private void limparMemoria() {
        numeroNormal = 0;
        numeroPreferencial = 0;
        senhaAtual = null;
        senhaNormalAtual = null;
        senhaPreferencialAtual = null;
        filaNormal.clear();
        filaPreferencial.clear();
        historico.clear();
        registroAtendimentos.clear();
    }
}
