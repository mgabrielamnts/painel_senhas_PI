package PainelSenhas.gerador.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Controller de VIEW (camada MVC) do totem de autoatendimento — o
 * componente mobile do projeto: uma tela touch-first, pensada para rodar
 * num tablet fixado na recepção, onde o próprio paciente retira a senha
 * (ao invés de pedir ao atendente). A geração da senha em si acontece via
 * AJAX em {@link PainelSenhas.gerador.api.SenhaApiController}.
 */
@Controller
public class TotemController {

    @GetMapping("/totem")
    public String totem() {
        return "totem";
    }
}
