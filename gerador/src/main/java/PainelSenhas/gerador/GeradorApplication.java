package PainelSenhas.gerador;

import PainelSenhas.gerador.service.GerenciadorSenhasService;
import java.nio.file.Path;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GeradorApplication {

	public static void main(String[] args) {
		// Carrega o banco local antes de disponibilizar as telas e a API.
		String caminhoBanco = System.getenv().getOrDefault("PAINEL_DB", "dados/painel");
		GerenciadorSenhasService.getInstancia().configurarPersistencia(Path.of(caminhoBanco));
		SpringApplication.run(GeradorApplication.class, args);
	}

}
