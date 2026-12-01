package PainelSenhas.gerador.api;

import PainelSenhas.gerador.service.GerenciadorSenhasService;
import PainelSenhas.gerador.model.TipoSenha;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * API REST consumida pelo painel público (tela de TV na recepção): o
 * front-end faz polling aqui a cada segundo para saber se uma nova senha
 * foi chamada, sem precisar recarregar a página.
 */
@RestController
@RequestMapping("/api/painel")
public class PainelApiController {

    private final GerenciadorSenhasService gerenciador;

    public PainelApiController() {
        this.gerenciador = GerenciadorSenhasService.getInstancia();
    }

    @GetMapping
    public Map<String, Object> estado() {
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("senhaNormalAtual", gerenciador.getSenhaNormalAtual());
        resposta.put("senhaPreferencialAtual", gerenciador.getSenhaPreferencialAtual());
        resposta.put("historico", gerenciador.getHistorico());
        // Mostra também quantas pessoas ainda estão aguardando.
        resposta.put("filaNormal", gerenciador.getTamanhoFila(TipoSenha.NORMAL));
        resposta.put("filaPreferencial", gerenciador.getTamanhoFila(TipoSenha.PREFERENCIAL));
        resposta.put("atendimentosEmAndamento", gerenciador.getAtendimentosEmAndamento());
        return resposta;
    }
}
