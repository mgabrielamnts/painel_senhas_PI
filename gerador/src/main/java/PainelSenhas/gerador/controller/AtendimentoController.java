package PainelSenhas.gerador.controller;

import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller de VIEW (camada MVC): só monta o modelo da tela do atendente e
 * devolve o template. A chamada de senha em si (a ação que muda estado) é
 * feita via AJAX pelo front-end direto na API REST, em
 * {@link PainelSenhas.gerador.api.AtendimentoApiController}.
 */
@Controller
public class AtendimentoController {

    private final GerenciadorSenhasService gerenciador;

    public AtendimentoController() {
        this.gerenciador = GerenciadorSenhasService.getInstancia();
    }

    @GetMapping("/atendimento")
    public String atendimento(Model model) {
        model.addAttribute("senhaAtual", gerenciador.getSenhaAtual());
        model.addAttribute("senhaNormalAtual", gerenciador.getSenhaNormalAtual());
        model.addAttribute("senhaPreferencialAtual", gerenciador.getSenhaPreferencialAtual());
        model.addAttribute("historico", gerenciador.getHistorico());
        model.addAttribute("filaNormal", gerenciador.getTamanhoFila(TipoSenha.NORMAL));
        model.addAttribute("filaPreferencial", gerenciador.getTamanhoFila(TipoSenha.PREFERENCIAL));

        return "Atendimento";
    }
}
