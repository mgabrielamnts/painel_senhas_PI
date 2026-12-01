package PainelSenhas.gerador.api;

import PainelSenhas.gerador.estatistica.EstatisticaResumo;
import PainelSenhas.gerador.estatistica.EstatisticaService;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST das métricas de atendimento (Estatística Aplicada): a mesma
 * {@link EstatisticaResumo} usada para desenhar a tela de estatísticas,
 * disponível aqui em JSON para qualquer outro consumidor (ex.: uma
 * planilha de gestão, outro sistema, ou a própria tela mobile).
 */
@RestController
@RequestMapping("/api/estatisticas")
public class EstatisticaApiController {

    private final EstatisticaService estatisticaService;

    public EstatisticaApiController() {
        this.estatisticaService = new EstatisticaService(GerenciadorSenhasService.getInstancia());
    }

    @GetMapping
    public EstatisticaResumo estatisticas() {
        return estatisticaService.calcular();
    }
}
