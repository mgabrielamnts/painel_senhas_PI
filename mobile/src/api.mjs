// As mesmas rotas REST usadas pelo totem e pelo painel web.
export function normalizarEndereco(valor) {
    const endereco = valor.trim().replace(/\/+$/, "");
    if (!/^https?:\/\/[^\s/]+$/i.test(endereco)) {
        throw new Error("Informe o endereço do servidor, por exemplo http://192.168.1.10:8080");
    }
    return endereco;
}

// Na rede local, o servidor Java usa o mesmo computador do Expo, na porta 8080.
// Um endereço configurado pelo responsável tem prioridade sobre a detecção.
export function enderecoInicial(configurado, urlBundle) {
    if (configurado && configurado.trim()) {
        try { return normalizarEndereco(configurado); } catch { return ""; }
    }
    const host = /^(?:https?|exps?):\/\/(\[[0-9a-f:]+\]|[a-z0-9.-]+)(?::\d+)?(?:[/?#]|$)/i.exec(urlBundle || "")?.[1];
    if (!host) return "";
    // Não tenta conectar automaticamente ao domínio de um túnel do Expo.
    const partes = host.split(".").map(Number);
    const ipv4 = partes.length === 4 && partes.every(n => Number.isInteger(n) && n >= 0 && n <= 255);
    const local = host === "localhost" || host.endsWith(".local") || (ipv4 &&
        (partes[0] === 10 || partes[0] === 127 ||
        (partes[0] === 192 && partes[1] === 168) ||
        (partes[0] === 172 && partes[1] >= 16 && partes[1] <= 31)));
    if (!local) return "";
    return "http://" + host + ":8080";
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
            throw new Error("Não foi possível conectar ao servidor. Verifique se o painel está ligado e se o celular está na mesma rede Wi-Fi.");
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
