package PainelSenhas.gerador.api;

import PainelSenhas.gerador.model.Senha;
import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API REST usada pela tela do atendente para chamar a próxima senha da fila.
 */
@RestController
@RequestMapping("/api/atendimento")
public class AtendimentoApiController {

    private final GerenciadorSenhasService gerenciador;

    public AtendimentoApiController() {
        this.gerenciador = GerenciadorSenhasService.getInstancia();
    }

    /**
     * Chama a próxima senha da fila de espera do tipo informado para o
     * guichê indicado (ou gera e chama na hora, se não houver ninguém
     * esperando no totem).
     */
    @PostMapping("/chamar")
    public Map<String, Object> chamar(
            @RequestParam int guiche,
            @RequestParam(defaultValue = "NORMAL") TipoSenha tipo
    ) {
        Senha senhaChamada = gerenciador.chamarProxima(tipo, guiche);

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("senhaChamada", senhaChamada);
        resposta.put("senhaNormalAtual", gerenciador.getSenhaNormalAtual());
        resposta.put("senhaPreferencialAtual", gerenciador.getSenhaPreferencialAtual());
        resposta.put("historico", gerenciador.getHistorico());
        resposta.put("filaNormal", gerenciador.getTamanhoFila(TipoSenha.NORMAL));
        resposta.put("filaPreferencial", gerenciador.getTamanhoFila(TipoSenha.PREFERENCIAL));

        return resposta;
    }
}
