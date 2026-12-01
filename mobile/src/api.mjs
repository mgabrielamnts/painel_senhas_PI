// As mesmas rotas REST usadas pelo totem e pelo painel web.
export function normalizarEndereco(valor) {
    const endereco = valor.trim().replace(/\/+$/, "");
    if (!/^https?:\/\/[^\s/]+$/i.test(endereco)) {
        throw new Error("Informe o endereço do servidor, por exemplo http://192.168.1.10:8080");
    }
    return endereco;
}

export function normalizarNumero(valor) {
    const numero = valor.trim().toUpperCase();
    if (!/^[NP]\d{3,}$/.test(numero)) throw new Error("Informe uma senha válida, como N001 ou P001.");
    return numero;
}

export async function requisitar(endereco, caminho, metodo = "GET", fetcher = fetch) {
    const url = normalizarEndereco(endereco) + caminho;
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 8000);
    try {
        const resposta = await fetcher(url, {
            method: metodo,
            headers: { Accept: "application/json" },
            signal: controller.signal
        });
        if (resposta.status === 404) throw new Error("Senha não encontrada.");
        if (!resposta.ok) throw new Error("O servidor retornou um erro (" + resposta.status + ").");
        return await resposta.json();
    } catch (erro) {
        if (erro.name === "AbortError" || erro instanceof TypeError) {
            throw new Error("Não foi possível conectar ao servidor. Confira o IP e a rede Wi-Fi.");
        }
        throw erro;
    } finally {
        clearTimeout(timer);
    }
}

export function retirarSenha(endereco, tipo, fetcher = fetch) {
    if (!["NORMAL", "PREFERENCIAL"].includes(tipo)) throw new Error("Tipo de senha inválido.");
    return requisitar(endereco, "/api/senhas?tipo=" + tipo, "POST", fetcher);
}

export function consultarSenha(endereco, numero, fetcher = fetch) {
    return requisitar(endereco, "/api/senhas/" + encodeURIComponent(normalizarNumero(numero)), "GET", fetcher);
}

export function atendimentoEncerrado(status) {
    return status === "ATENDIDA" || status === "CANCELADA";
}

export function mensagemStatus(senha) {
    switch (senha.status) {
        case "AGUARDANDO": return "Aguardando na fila";
        case "EM_ATENDIMENTO": return "Dirija-se ao guichê " + senha.guiche;
        case "ATENDIDA": return "Atendimento concluído";
        case "CANCELADA": return "Senha cancelada";
        default: return senha.status;
    }
}
