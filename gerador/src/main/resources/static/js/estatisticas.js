document.addEventListener("DOMContentLoaded", () => {

    const statTotal = document.getElementById("statTotal");
    const statMedia = document.getElementById("statMedia");
    const statTempoMedio = document.getElementById("statTempoMedio");
    const statDesvio = document.getElementById("statDesvio");
    const tabelaGuiches = document.getElementById("tabelaGuiches");
    const guichesVazio = document.getElementById("guichesVazio");
    const statsPorTipo = document.getElementById("statsPorTipo");

    const TEXTO_TIPO = {
        NORMAL: "NORMAL",
        PREFERENCIAL: "PREFERENCIAL"
    };

    function formatarUm(valor) {
        return Number(valor).toFixed(1);
    }

    function atualizarGuiches(mapaGuiches) {
        const entradas = Object.entries(mapaGuiches || {});

        if (entradas.length === 0) {
            if (tabelaGuiches) tabelaGuiches.classList.add("is-hidden");
            if (guichesVazio) guichesVazio.classList.remove("is-hidden");
            return;
        }

        if (guichesVazio) guichesVazio.classList.add("is-hidden");
        if (!tabelaGuiches) return;

        tabelaGuiches.classList.remove("is-hidden");

        let tbody = tabelaGuiches.querySelector("tbody");
        if (!tbody) {
            tabelaGuiches.innerHTML = "<thead><tr><th>Guichê</th><th>Senhas chamadas</th></tr></thead><tbody></tbody>";
            tbody = tabelaGuiches.querySelector("tbody");
        }

        tbody.innerHTML = entradas
            .sort((a, b) => Number(a[0]) - Number(b[0]))
            .map(([guiche, total]) => `<tr><td>Guichê ${guiche}</td><td>${total}</td></tr>`)
            .join("");
    }

    function atualizarPorTipo(mapaTipos) {
        if (!statsPorTipo) return;

        const entradas = Object.entries(mapaTipos || {});

        statsPorTipo.innerHTML = entradas.map(([tipo, media]) => `
            <div class="stats-tipo-row">
                <span class="stats-tipo-nome">${TEXTO_TIPO[tipo] || tipo}</span>
                <span class="stats-tipo-valor">${media != null ? formatarUm(media) + "s" : "sem dados ainda"}</span>
            </div>
        `).join("");
    }

    function formatarTempo(valor) {
        return valor == null ? "—" : formatarUm(valor) + "s";
    }

    function atualizarMetricas(id, mapa, prefixo) {
        const tabela = document.getElementById(id);
        const corpo = tabela.querySelector("tbody");
        corpo.replaceChildren();
        for (const [grupo, dados] of Object.entries(mapa || {})) {
            const linha = corpo.insertRow();
            [prefixo + grupo, dados.concluidas, formatarTempo(dados.esperaMediaSegundos),
                formatarTempo(dados.atendimentoMedioSegundos), formatarTempo(dados.desvioEsperaSegundos),
                formatarTempo(dados.desvioAtendimentoSegundos)].forEach(valor => {
                    linha.insertCell().textContent = valor;
                });
        }
        if (!corpo.rows.length) {
            const celula = corpo.insertRow().insertCell();
            celula.colSpan = 6;
            celula.textContent = "Sem dados ainda";
        }
    }

    function atualizarChegadas(mapa) {
        const painel = document.getElementById("taxaChegada");
        painel.replaceChildren();
        for (const tipo of ["NORMAL", "PREFERENCIAL"]) {
            const linha = document.createElement("div");
            linha.className = "stats-tipo-row";
            const nome = document.createElement("span");
            nome.className = "stats-tipo-nome";
            nome.textContent = tipo;
            const valor = document.createElement("span");
            valor.className = "stats-tipo-valor";
            valor.textContent = (mapa[tipo] ?? 0) + " senhas/h";
            linha.append(nome, valor);
            painel.append(linha);
        }
    }

    async function atualizar() {
        try {
            const response = await fetch("/api/estatisticas", {
                method: "GET",
                cache: "no-store",
                headers: { "Accept": "application/json" }
            });

            if (!response.ok) return;

            const dados = await response.json();

            if (statTotal) statTotal.textContent = dados.totalAtendidas;
            if (statMedia) statMedia.textContent = formatarUm(dados.mediaSenhasPorGuiche);
            if (statTempoMedio) {
                statTempoMedio.textContent = dados.tempoMedioEsperaSegundos != null
                    ? `${Math.round(dados.tempoMedioEsperaSegundos)}s`
                    : "—";
            }
            if (statDesvio) {
                statDesvio.textContent = dados.desvioPadraoEsperaSegundos != null
                    ? `${formatarUm(dados.desvioPadraoEsperaSegundos)}s`
                    : "—";
            }

            atualizarGuiches(dados.atendimentosPorGuiche);
            atualizarPorTipo(dados.tempoMedioEsperaPorTipo);
            document.getElementById("statConcluidas").textContent = dados.totalConcluidas;
            document.getElementById("statAtendimento").textContent = formatarTempo(dados.tempoMedioAtendimentoSegundos);
            document.getElementById("statDesvioAtendimento").textContent = formatarTempo(dados.desvioPadraoAtendimentoSegundos);
            atualizarMetricas("metricasGuiche", dados.metricasPorGuiche, "Guichê ");
            atualizarMetricas("metricasSetor", dados.metricasPorSetor, "");
            atualizarChegadas(dados.taxaChegadaPorHora);

        } catch (erro) {
            console.warn("Não foi possível atualizar as estatísticas:", erro);
        }
    }

    // A primeira renderização já vem pronta do Thymeleaf (server-side);
    // a partir daqui, só mantemos os números frescos sem precisar recarregar.
    atualizar();
    setInterval(atualizar, 5000);
});
