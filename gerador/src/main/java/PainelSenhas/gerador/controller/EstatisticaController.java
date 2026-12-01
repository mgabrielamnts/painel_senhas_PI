package PainelSenhas.gerador.controller;

import PainelSenhas.gerador.estatistica.EstatisticaService;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller de VIEW (camada MVC) da tela de estatísticas, voltada ao
 * gestor da unidade. Os mesmos números em JSON ficam disponíveis em
 * {@link PainelSenhas.gerador.api.EstatisticaApiController}.
 */
@Controller
public class EstatisticaController {

    private final EstatisticaService estatisticaService;

    public EstatisticaController() {
        this.estatisticaService = new EstatisticaService(GerenciadorSenhasService.getInstancia());
    }

    @GetMapping("/estatisticas")
    public String estatisticas(Model model) {
        model.addAttribute("estatisticas", estatisticaService.calcular());
        return "estatisticas";
    }
}
