// Cada unidade tem seu próprio histórico. Não importa senhas de outros pacientes.
export function chaveHistorico(servidor) {
    return "vida-mais:senhas:" + servidor;
}

export function lerHistorico(valor) {
    if (!valor) return [];
    try {
        const dados = JSON.parse(valor);
        return Array.isArray(dados) ? dados.filter(item => item && typeof item.numero === "string") : [];
    } catch {
        return [];
    }
}

export function guardarSenha(lista, senha, criadaEm = new Date().toISOString()) {
    const anterior = lista.find(item => item.numero === senha.numero);
    return [{ ...senha, criadaEm: anterior?.criadaEm || criadaEm },
        ...lista.filter(item => item.numero !== senha.numero)]
        .sort((a,b) => b.criadaEm.localeCompare(a.criadaEm));
}

// Consultas manuais não entram no histórico pessoal.
export function atualizarSenha(lista, senha) {
    return lista.map(item => item.numero === senha.numero
        ? { ...item, ...senha, criadaEm: item.criadaEm } : item);
}
