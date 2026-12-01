package PainelSenhas.gerador.repository;

import PainelSenhas.gerador.model.Senha;
import PainelSenhas.gerador.model.StatusSenha;
import PainelSenhas.gerador.model.TipoSenha;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Responsável por guardar e recuperar as senhas no banco H2 local.
 * O gerenciador continua responsável pelas regras de atendimento.
 */
public class RepositorioSenhas {

    public record Registro(Senha senha, int sequencial, int ordemChamada) {}

    private final String url;

    public RepositorioSenhas(Path caminho) {
        Path banco = caminho.toAbsolutePath().normalize();
        try {
            Files.createDirectories(banco.getParent());
        } catch (IOException erro) {
            throw new RuntimeException("Não foi possível criar a pasta do banco de dados.", erro);
        }
        url = "jdbc:h2:file:" + banco;
        try (var conexao = conectar(); var comando = conexao.createStatement()) {
            comando.execute("""
                CREATE TABLE IF NOT EXISTS senhas (
                    numero VARCHAR(32) PRIMARY KEY,
                    tipo VARCHAR(20) NOT NULL,
                    sequencial INT NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    guiche INT NOT NULL,
                    hora_geracao TIMESTAMP(9) NOT NULL,
                    hora_chamada TIMESTAMP(9),
                    hora_finalizacao TIMESTAMP(9),
                    ordem_chamada INT NOT NULL
                )
                """);
        } catch (SQLException erro) {
            throw new RuntimeException("Não foi possível inicializar o banco de dados.", erro);
        }
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    public List<Registro> carregar() {
        List<Registro> registros = new ArrayList<>();
        // As filas seguem o número de emissão e o histórico segue a ordem das chamadas.
        try (var conexao = conectar();
             var comando = conexao.createStatement();
             var resultado = comando.executeQuery("SELECT * FROM senhas ORDER BY ordem_chamada, sequencial")) {
            while (resultado.next()) {
                Senha senha = Senha.restaurar(
                        resultado.getString("numero"),
                        TipoSenha.valueOf(resultado.getString("tipo")),
                        StatusSenha.valueOf(resultado.getString("status")),
                        resultado.getInt("guiche"),
                        resultado.getObject("hora_geracao", LocalDateTime.class),
                        resultado.getObject("hora_chamada", LocalDateTime.class),
                        resultado.getObject("hora_finalizacao", LocalDateTime.class));
                registros.add(new Registro(senha, resultado.getInt("sequencial"), resultado.getInt("ordem_chamada")));
            }
            return registros;
        } catch (SQLException erro) {
            throw new RuntimeException("Não foi possível recuperar as senhas do banco.", erro);
        }
    }

    public void salvar(List<Registro> registros) {
        try (var conexao = conectar()) {
            conexao.setAutoCommit(false);
            try (var comando = conexao.prepareStatement("""
                MERGE INTO senhas (numero, tipo, sequencial, status, guiche, hora_geracao,
                    hora_chamada, hora_finalizacao, ordem_chamada)
                KEY (numero) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
                for (Registro registro : registros) {
                    Senha senha = registro.senha();
                    comando.setString(1, senha.getNumero());
                    comando.setString(2, senha.getTipo().name());
                    comando.setInt(3, registro.sequencial());
                    comando.setString(4, senha.getStatus().name());
                    comando.setInt(5, senha.getGuiche());
                    comando.setObject(6, senha.getHoraGeracao());
                    comando.setObject(7, senha.getHoraChamada(), java.sql.Types.TIMESTAMP);
                    comando.setObject(8, senha.getHoraFinalizacao(), java.sql.Types.TIMESTAMP);
                    comando.setInt(9, registro.ordemChamada());
                    comando.addBatch();
                }
                comando.executeBatch();
                conexao.commit();
            } catch (SQLException erro) {
                conexao.rollback();
                throw erro;
            }
        } catch (SQLException erro) {
            throw new RuntimeException("Não foi possível salvar as senhas no banco.", erro);
        }
    }

    public void limpar() {
        try (var conexao = conectar(); var comando = conexao.createStatement()) {
            comando.executeUpdate("DELETE FROM senhas");
        } catch (SQLException erro) {
            throw new RuntimeException("Não foi possível limpar o banco.", erro);
        }
    }
}
