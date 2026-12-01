import test from "node:test";
import assert from "node:assert/strict";
import { chaveHistorico, lerHistorico, guardarSenha, atualizarSenha } from "../src/historico.mjs";

test("guarda senhas sem duplicar e ordena da mais recente", () => {
    let lista = guardarSenha([], { numero: "N001", status: "AGUARDANDO" }, "2026-12-01T10:00:00Z");
    lista = guardarSenha(lista, { numero: "P001", status: "AGUARDANDO" }, "2026-12-01T10:05:00Z");
    lista = guardarSenha(lista, { numero: "N001", status: "ATENDIDA" }, "2026-12-01T10:10:00Z");
    assert.deepEqual(lista.map(s => s.numero), ["P001", "N001"]);
    assert.equal(lista[1].status, "ATENDIDA");
    assert.equal(lista[1].criadaEm, "2026-12-01T10:00:00Z");
    assert.deepEqual(lerHistorico(JSON.stringify(lista)), lista);
});
test("atualiza apenas senhas já registradas", () => {
    const lista = guardarSenha([], { numero: "N001", status: "AGUARDANDO" });
    assert.deepEqual(atualizarSenha(lista, { numero: "N999", status: "ATENDIDA" }), lista);
    assert.equal(atualizarSenha(lista, { numero: "N001", status: "ATENDIDA" })[0].status, "ATENDIDA");
});
test("separa histórico por endereço e tolera dados inválidos", () => {
    assert.notEqual(chaveHistorico("http://a:8080"), chaveHistorico("http://b:8080"));
    assert.deepEqual(lerHistorico(null), []);
    assert.deepEqual(lerHistorico("inválido"), []);
    assert.deepEqual(lerHistorico("{}"), []);
});
