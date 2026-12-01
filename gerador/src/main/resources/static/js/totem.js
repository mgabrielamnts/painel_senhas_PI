document.addEventListener("DOMContentLoaded", () => {

    const botoes = document.querySelectorAll(".totem-option-btn[data-tipo]");
    const selecao = document.getElementById("totemSelecao");
    const resultado = document.getElementById("totemResultado");
    const numero = document.getElementById("totemNumero");
    const posicao = document.getElementById("totemPosicao");
    const acompanharLink = document.getElementById("totemAcompanharLink");
    const btnNovaSenha = document.getElementById("totemNovaSenha");

    let gerandoSenha = false;

    async function gerarSenha(tipo) {
        // Evita gerar duas senhas se a pessoa tocar mais de uma vez.
        if (gerandoSenha) return;
        gerandoSenha = true;
        botoes.forEach(botao => botao.disabled = true);
        try {
            const response = await fetch(`/api/senhas?tipo=${encodeURIComponent(tipo)}`, {
                method: "POST",
                headers: { "Accept": "application/json" }
            });

            if (!response.ok) {
                throw new Error(`Erro HTTP: ${response.status}`);
            }

            const senha = await response.json();

            numero.textContent = senha.numero;
            posicao.textContent = senha.posicaoNaFila;
            acompanharLink.href = `/acompanhar?numero=${encodeURIComponent(senha.numero)}`;

            selecao.classList.add("is-hidden");
            resultado.classList.remove("is-hidden");

        } catch (erro) {
            console.error(erro);
            alert("Não foi possível gerar a sua senha. Chame um atendente, por favor.");
        } finally {
            gerandoSenha = false;
            botoes.forEach(botao => botao.disabled = false);
        }
    }

    botoes.forEach(botao => {
        botao.addEventListener("click", () => gerarSenha(botao.dataset.tipo));
    });

    if (btnNovaSenha) {
        btnNovaSenha.addEventListener("click", () => {
            resultado.classList.add("is-hidden");
            selecao.classList.remove("is-hidden");
        });
    }
});
