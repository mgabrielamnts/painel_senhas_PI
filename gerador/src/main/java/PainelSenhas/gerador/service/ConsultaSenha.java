package PainelSenhas.gerador.service;

import PainelSenhas.gerador.model.StatusSenha;
import PainelSenhas.gerador.model.TipoSenha;

/**
 * Retrato de uma senha específica no momento da consulta: para onde a tela
 * de acompanhamento (mobile) olha para saber "quanto falta para a minha vez".
 * <p>
 * Dobra como corpo de resposta da API REST (é devolvido diretamente pelo
 * controller), já que é um objeto de leitura, imutável e sem nenhuma regra
 * de negócio — só os dados que a view/app precisa exibir.
 *
 * @param numero           identificador da senha (ex.: "N004")
 * @param tipo             tipo da senha
 * @param status           situação atual (aguardando, em atendimento, etc.)
 * @param guiche           guichê que chamou a senha, ou {@code null} se ainda não foi chamada
 * @param posicaoNaFila    posição na fila de espera (1 = próxima), ou 0 se não está mais esperando
 * @param tempoEsperaSegundos tempo de espera já decorrido (ou total, se já chamada), em segundos
 */
public record ConsultaSenha(
        String numero,
        TipoSenha tipo,
        StatusSenha status,
        Integer guiche,
        int posicaoNaFila,
        Long tempoEsperaSegundos
) {
}
