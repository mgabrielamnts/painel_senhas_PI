package PainelSenhas.gerador.api;

import PainelSenhas.gerador.model.Senha;
import PainelSenhas.gerador.model.TipoSenha;
import PainelSenhas.gerador.service.ConsultaSenha;
import PainelSenhas.gerador.service.GerenciadorSenhasService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST do ciclo de vida da senha: geração (totem de autoatendimento) e
 * consulta de status/posição na fila (tela mobile de acompanhamento).
 * <p>
 * Fica isolado dos {@code @Controller} de tela (pacote {@code controller}),
 * que só devolvem views — esse separação é o que permite, no futuro, um
 * app mobile nativo (ou qualquer outro cliente) consumir exatamente estas
 * mesmas rotas sem depender do HTML gerado pelo servidor.
 */
@RestController
@RequestMapping("/api/senhas")
public class SenhaApiController {

    private final GerenciadorSenhasService gerenciador;

    public SenhaApiController() {
        this.gerenciador = GerenciadorSenhasService.getInstancia();
    }

    /**
     * Gera uma nova senha do tipo informado e a coloca na fila de espera.
     * É a rota usada pelo totem: o paciente toca em "Normal" ou
     * "Preferencial" e recebe de volta o número da própria senha já com a
     * posição em que ficou na fila.
     */
    @PostMapping
    public ConsultaSenha gerar(@RequestParam(defaultValue = "NORMAL") TipoSenha tipo) {
        Senha senha = gerenciador.gerarSenha(tipo);
        return gerenciador.consultarSenha(senha.getNumero());
    }

    /**
     * Consulta o status atual de uma senha específica: ainda aguardando
     * (com a posição na fila) ou já chamada (com o guichê). Usada pela tela
     * de acompanhamento, que faz polling nesta rota a cada poucos segundos.
     */
    @GetMapping("/{numero}")
    public ResponseEntity<ConsultaSenha> consultar(@PathVariable String numero) {
        ConsultaSenha consulta = gerenciador.consultarSenha(numero);

        if (consulta == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(consulta);
    }
}
