package PainelSenhas.gerador.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Controller de VIEW (camada MVC) da tela de acompanhamento — a segunda
 * metade do componente mobile: pensada para abrir no celular do próprio
 * paciente (ex.: por um QR Code impresso no totem), mostrando em tempo real
 * a posição dele na fila, sem precisar ficar de pé olhando o painel.
 */
@Controller
public class AcompanhamentoController {

    @GetMapping("/acompanhar")
    public String acompanhar(@RequestParam(required = false) String numero, Model model) {
        model.addAttribute("numero", numero);
        return "acompanhar";
    }
}
