document.addEventListener("DOMContentLoaded", () => {

    const form = document.getElementById("acompanharForm");
    const input = document.getElementById("numeroInput");

    const card = document.getElementById("acompanharCard");
    const vazio = document.getElementById("acompanharVazio");
    const erro = document.getElementById("acompanharErro");

    const numeroEl = document.getElementById("acompanharNumero");
    const statusEl = document.getElementById("acompanharStatus");
    const statusTextoEl = document.getElementById("acompanharStatusTexto");
    const tipoEl = document.getElementById("acompanharTipo");
    const posicaoBox = document.getElementById("acompanharPosicaoBox");
    const posicaoEl = document.getElementById("acompanharPosicao");
    const guicheBox = document.getElementById("acompanharGuicheBox");
    const guicheEl = document.getElementById("acompanharGuiche");
    const tempoEl = document.getElementById("acompanharTempo");

    let intervalo = null;

    const TEXTO_STATUS = {
        AGUARDANDO: "Aguardando na fila",
        EM_ATENDIMENTO: "Chamada! Dirija-se ao guichê",
        ATENDIDA: "Atendimento concluído",
        CANCELADA: "Senha cancelada"
    };

    const TEXTO_TIPO = {
        NORMAL: "Normal",
        PREFERENCIAL: "Preferencial"
    };

    function formatarTempo(segundos) {
        if (segundos == null) return "--";
        const min = Math.floor(segundos / 60);
        const seg = segundos % 60;
        return min > 0 ? `${min} min ${seg}s` : `${seg}s`;
    }

    function mostrar(elemento) {
        elemento.classList.remove("is-hidden");
    }

    function esconder(elemento) {
        elemento.classList.add("is-hidden");
    }

    function pararPolling() {
        if (intervalo) {
            clearInterval(intervalo);
            intervalo = null;
        }
    }

    async function buscar(numero) {
        if (!numero) return;

        try {
            const response = await fetch(`/api/senhas/${encodeURIComponent(numero)}`, {
                method: "GET",
                cache: "no-store",
                headers: { "Accept": "application/json" }
            });

            if (response.status === 404) {
                pararPolling();
                esconder(card);
                esconder(vazio);
                mostrar(erro);
                return;
            }

            if (!response.ok) return;

            const consulta = await response.json();

            esconder(vazio);
            esconder(erro);
            mostrar(card);

            numeroEl.textContent = consulta.numero;
            tipoEl.textContent = TEXTO_TIPO[consulta.tipo] || consulta.tipo;
            statusTextoEl.textContent = TEXTO_STATUS[consulta.status] || consulta.status;
            tempoEl.textContent = formatarTempo(consulta.tempoEsperaSegundos);

            const chamada = consulta.status === "EM_ATENDIMENTO";
            statusEl.classList.toggle("status-chamada", chamada);

            if (chamada) {
                esconder(posicaoBox);
                mostrar(guicheBox);
                guicheEl.textContent = consulta.guiche != null ? consulta.guiche : "--";
                // Continua acompanhando até o atendimento ser finalizado.
            } else if (consulta.status === "AGUARDANDO") {
                mostrar(posicaoBox);
                esconder(guicheBox);
                posicaoEl.textContent = consulta.posicaoNaFila;
            } else {
                esconder(posicaoBox);
                esconder(guicheBox);
                pararPolling();
            }

        } catch (erroRequisicao) {
            console.warn("Não foi possível consultar a senha:", erroRequisicao);
        }
    }

    function iniciarBusca(numero) {
        pararPolling();
        buscar(numero);
        intervalo = setInterval(() => buscar(numero), 4000);
    }

    form.addEventListener("submit", (evento) => {
        evento.preventDefault();
        const numero = input.value.trim().toUpperCase();
        input.value = numero;
        iniciarBusca(numero);
    });

    // Se a tela já chegou com um número (ex.: vindo do totem via link), busca direto.
    const numeroInicial = input.value.trim().toUpperCase();
    if (numeroInicial) {
        iniciarBusca(numeroInicial);
    } else {
        esconder(card);
    }
});
