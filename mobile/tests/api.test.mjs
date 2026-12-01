import test from "node:test";
import assert from "node:assert/strict";
import { normalizarEndereco, normalizarNumero, retirarSenha, consultarSenha, enderecoInicial, atendimentoEncerrado, mensagemStatus } from "../src/api.mjs";

const base = "http://192.168.1.10:8080";
test("normaliza o servidor e o número da senha", () => {
    assert.equal(normalizarEndereco(" " + base + "/ "), base);
    assert.equal(normalizarNumero(" n001 "), "N001");
    assert.throws(() => normalizarEndereco("localhost"));
    assert.throws(() => normalizarNumero("123"));
});
test("emite senha normal e preferencial via POST", async () => {
    for (const tipo of ["NORMAL", "PREFERENCIAL"]) {
        const resposta = { numero: tipo === "NORMAL" ? "N001" : "P001", status: "AGUARDANDO", posicaoNaFila: 1 };
        const mock = async (url, opcoes) => {
            assert.equal(url, base + "/api/senhas?tipo=" + tipo);
            assert.equal(opcoes.method, "POST");
            return { ok: true, json: async () => resposta };
        };
        assert.deepEqual(await retirarSenha(base, tipo, mock), resposta);
    }
});
test("consulta a senha via GET", async () => {
    const resposta = { numero: "N001", status: "EM_ATENDIMENTO", guiche: 2 };
    const mock = async (url, opcoes) => {
        assert.equal(url, base + "/api/senhas/N001");
        assert.equal(opcoes.method, "GET");
        return { ok: true, json: async () => resposta };
    };
    assert.deepEqual(await consultarSenha(base, "n001", mock), resposta);
});
test("traduz os status do atendimento e identifica a conclusão", () => {
    assert.equal(mensagemStatus({ status: "AGUARDANDO" }), "Aguardando na fila");
    assert.equal(mensagemStatus({ status: "EM_ATENDIMENTO", guiche: 2 }), "Dirija-se ao guichê 2");
    assert.equal(mensagemStatus({ status: "ATENDIDA" }), "Atendimento concluído");
    assert.equal(atendimentoEncerrado("EM_ATENDIMENTO"), false);
    assert.equal(atendimentoEncerrado("ATENDIDA"), true);
    assert.equal(atendimentoEncerrado("CANCELADA"), true);
});
test("trata senha inexistente e falha de conexão", async () => {
    await assert.rejects(consultarSenha(base, "N001", async () => ({ status: 404, ok: false })), /Senha não encontrada/);
    await assert.rejects(consultarSenha(base, "N001", async () => { throw new TypeError("Network error"); }), /Não foi possível conectar/);
});

test("identifica automaticamente o servidor na rede local", () => {
    assert.equal(enderecoInicial("", "http://192.168.100.143:8081/index.bundle?platform=android"), "http://192.168.100.143:8080");
    assert.equal(enderecoInicial("", "exp://10.0.0.7:8081"), "http://10.0.0.7:8080");
    assert.equal(enderecoInicial("https://painel.exemplo.com", "http://192.168.100.143:8081/index.bundle"), "https://painel.exemplo.com");
    assert.equal(enderecoInicial("", "https://expo.exemplo.com/index.bundle"), "");
    assert.equal(enderecoInicial("", ""), "");
});
