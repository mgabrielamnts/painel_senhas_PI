package PainelSenhas.gerador.controller;

import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller de VIEW (camada MVC) do painel público. A atualização em tempo
 * real da tela é feita via AJAX, consumindo
 * {@link PainelSenhas.gerador.api.PainelApiController}.
 */
@Controller
public class PainelController {

    private final GerenciadorSenhasService gerenciador;

    public PainelController() {
        this.gerenciador = GerenciadorSenhasService.getInstancia();
    }

    @GetMapping("/painel")
    public String painel(Model model) {
        model.addAttribute("senhaAtual", gerenciador.getSenhaAtual());
        model.addAttribute("senhaNormalAtual", gerenciador.getSenhaNormalAtual());
        model.addAttribute("senhaPreferencialAtual", gerenciador.getSenhaPreferencialAtual());
        model.addAttribute("historico", gerenciador.getHistorico());

        return "painel";
    }
}
