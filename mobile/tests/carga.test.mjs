import test from "node:test";
import assert from "node:assert/strict";
import { guardarSenha, atualizarSenha, lerHistorico, chaveHistorico } from "../src/historico.mjs";

test("histórico de 1000 senhas mantém identidade e conclusão após serialização", () => {
    let lista = [];
    for (let i = 1; i <= 1000; i++) {
        lista = guardarSenha(lista, {numero: "N" + String(i).padStart(3, "0"), tipo: "NORMAL", status: "AGUARDANDO"}, new Date(i * 1000).toISOString());
    }
    lista = atualizarSenha(lista, {numero: "N001", status: "ATENDIDA"});
    lista = atualizarSenha(lista, {numero: "P999", status: "ATENDIDA"});
    const recuperada = lerHistorico(JSON.stringify(lista));
    assert.equal(recuperada.length, 1000);
    assert.equal(new Set(recuperada.map(s => s.numero)).size, 1000);
    assert.equal(recuperada[0].numero, "N1000");
    assert.equal(recuperada.find(s => s.numero === "N001").status, "ATENDIDA");
    assert.equal(recuperada.some(s => s.numero === "P999"), false);
    assert.notEqual(chaveHistorico("http://unidade-a:8080"), chaveHistorico("http://unidade-b:8080"));
});
test("histórico inválido não derruba a leitura", () => {
    assert.deepEqual(lerHistorico("json inválido"), []);
    assert.deepEqual(lerHistorico("null"), []);
});
