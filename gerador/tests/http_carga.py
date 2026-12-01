"""Teste HTTP de integração. Executar apenas contra o banco temporário do CI."""
import concurrent.futures
import json
import os
import subprocess
import tempfile
import time
import urllib.error
import urllib.request
from pathlib import Path

PORT = 18081
URL = f"http://127.0.0.1:{PORT}"
JAR = Path("target/gerador-0.0.1-SNAPSHOT.jar").resolve()

def request(path, method="GET", expected=200):
    req = urllib.request.Request(URL + path, method=method, headers={"Accept": "application/json" if path.startswith("/api/") else "text/html"})
    try:
        with urllib.request.urlopen(req, timeout=45) as res:
            status, body = res.status, res.read()
    except urllib.error.HTTPError as exc:
        status, body = exc.code, exc.read()
    assert status == expected, (path, status, expected, body[:300])
    return json.loads(body) if body and path.startswith("/api/") and body.lstrip().startswith((b"{", b"[")) else body

def parallel(items, operation):
    with concurrent.futures.ThreadPoolExecutor(max_workers=20) as pool:
        return list(pool.map(operation, items))

def start(db, log):
    env = dict(os.environ, PAINEL_DB=str(db))
    proc = subprocess.Popen(["java", "-jar", str(JAR), f"--server.port={PORT}"], env=env, stdout=log, stderr=subprocess.STDOUT)
    try:
        for _ in range(120):
            if proc.poll() is not None:
                raise RuntimeError("Servidor encerrou durante a inicialização")
            try:
                request("/api/painel")
                return proc
            except (OSError, urllib.error.URLError):
                time.sleep(0.5)
        raise RuntimeError("Servidor não iniciou")
    except BaseException:
        stop(proc)
        raise

def stop(proc):
    if proc.poll() is None:
        proc.terminate()
        try:
            proc.wait(timeout=20)
        except subprocess.TimeoutExpired:
            proc.kill()
            proc.wait()

def main():
    with tempfile.TemporaryDirectory() as tmp:
        db = Path(tmp) / "painel"
        logs = Path(tmp) / "servidor.log"
        with logs.open("wb") as log:
            proc = None
            try:
                proc = start(db, log)
                for page in ("/", "/totem", "/painel", "/atendimento", "/estatisticas", "/acompanhar?numero=N001"):
                    assert b"<html" in request(page).lower(), page
                assert request("/api/painel")["filaNormal"] == 0
                request("/api/senhas/N99999", expected=404)
                request("/api/senhas?tipo=INVALIDO", "POST", 400)
                request("/api/atendimento/chamar?guiche=1&tipo=NORMAL", "POST", 409)
                request("/api/atendimento/chamar?guiche=0&tipo=NORMAL", "POST", 400)
                tipos = ["NORMAL", "PREFERENCIAL"] * 80
                emitidas = parallel(tipos, lambda tipo: request("/api/senhas?tipo=" + tipo, "POST"))
                numeros = {s["numero"] for s in emitidas}
                assert len(numeros) == 160
                assert {s["posicaoNaFila"] for s in emitidas if s["tipo"] == "NORMAL"} == set(range(1,81))
                assert {s["posicaoNaFila"] for s in emitidas if s["tipo"] == "PREFERENCIAL"} == set(range(1,81))
                estados = parallel(sorted(numeros), lambda n: request("/api/senhas/" + n))
                assert all(s["status"] == "AGUARDANDO" for s in estados)
                # Cada guichê recebe chamadas simultâneas de clientes diferentes.
                chamadas = parallel(list(enumerate(tipos[:150])), lambda item: request(f"/api/atendimento/chamar?guiche={item[0]%5+1}&tipo={item[1]}", "POST"))
                chamados = {r["senhaChamada"]["numero"] for r in chamadas}
                assert len(chamados) == 150
                painel = request("/api/painel")
                assert painel["filaNormal"] == painel["filaPreferencial"] == 5
                assert len(painel["atendimentosEmAndamento"]) == 5
                assert len(painel["historico"]) == 20
                for guiche, numero in painel["atendimentosEmAndamento"].items():
                    request(f"/api/atendimento/finalizar?guiche={guiche}&numero=INVALIDO", "POST", 409)
                stats = request("/api/estatisticas")
                assert stats["totalAtendidas"] == 150 and stats["totalConcluidas"] == 145
                assert stats["taxaChegadaPorHora"] == {"NORMAL":80,"PREFERENCIAL":80}
                assert len(stats["metricasPorGuiche"]) == 5
                # Reinicia o processo Java com filas e atendimentos ainda ativos.
                stop(proc)
                proc = start(db, log)
                recuperado = request("/api/painel")
                assert recuperado["filaNormal"] == recuperado["filaPreferencial"] == 5
                assert recuperado["atendimentosEmAndamento"] == painel["atendimentosEmAndamento"]
                estados = parallel(sorted(numeros), lambda n: request("/api/senhas/" + n))
                for status, quantidade in [("AGUARDANDO",10),("EM_ATENDIMENTO",5),("ATENDIDA",145)]:
                    assert sum(s["status"] == status for s in estados) == quantidade
                for i,tipo in enumerate(tipos[:10]):
                    request(f"/api/atendimento/chamar?guiche={i%5+1}&tipo={tipo}", "POST")
                painel = request("/api/painel")
                parallel(list(painel["atendimentosEmAndamento"].items()), lambda item: request(f"/api/atendimento/finalizar?guiche={item[0]}&numero={item[1]}", "POST"))
                stats = request("/api/estatisticas")
                assert stats["totalAtendidas"] == stats["totalConcluidas"] == 160
                painel = request("/api/painel")
                assert painel["filaNormal"] == painel["filaPreferencial"] == 0
                assert not painel["atendimentosEmAndamento"]
                assert request("/api/senhas?tipo=NORMAL", "POST")["numero"] == "N081"
                assert request("/api/senhas?tipo=PREFERENCIAL", "POST")["numero"] == "P081"
                print("HTTP OK: 160 emissões únicas, 160 chamadas, 20 clientes concorrentes, 5 guichês, 160 conclusões, reinício real, rotas e erros validados.")
            except BaseException:
                log.flush()
                print(logs.read_text(errors="replace")[-12000:])
                raise
            finally:
                if proc is not None:
                    stop(proc)

if __name__ == "__main__":
    main()
