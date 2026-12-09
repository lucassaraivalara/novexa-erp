"""Exercise only the dedicated synthetic consolidation API; never prints tokens."""
import json
import urllib.request
import urllib.error
import uuid
from pathlib import Path

BASE = "http://127.0.0.1:8087"
OUT = Path(__file__).resolve().parents[1] / "docs/deploy/consolidation001-api-evidence.json"

def request(method, path, payload=None, token=None):
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, data=None if payload is None else json.dumps(payload).encode(), headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        body = error.read()
        try:
            parsed = json.loads(body) if body else None
        except json.JSONDecodeError:
            parsed = {"contentType": error.headers.get("Content-Type")}
        return error.code, parsed

def main():
    code, login = request("POST", "/auth/login", {"cpf": "02360684663", "senha": "Evo005-Homolog-Only-2026!"})
    assert code == 200, (code, login)
    token = login["token"]
    suffix = uuid.uuid4().hex[:6]
    simple = dict(nome="Consolidacao componente real", codigoInterno="CONSOL-001", unidadeMedida="UN", precoCusto=3, precoVenda=10, estoqueMinimo=0, estoqueInicial=10, controlaEstoque=True, ativo=True)
    simple["codigoInterno"] += "-" + suffix
    code, component = request("POST", "/produtos", simple, token)
    assert code == 201, (code, component)
    assert component["estoqueAtual"] == 10, component
    kit = dict(nome="Consolidacao Kit persistido", codigoInterno="CONSOL-KIT-001", unidadeMedida="UN", precoVenda=25, composto=True, controlaEstoque=True, ativo=True, componentes=[dict(produtoId=component["id"], quantidade=2, fator=1, unidade="UN")])
    kit["codigoInterno"] += "-" + suffix
    kit["nome"] += " " + suffix
    code, created = request("POST", "/produtos", kit, token)
    assert code == 201, (code, created)
    assert created["precoCusto"] == 6, created
    simple.pop("estoqueInicial")
    simple["precoCusto"] = 4
    code, updated = request("PUT", f'/produtos/{component["id"]}', simple, token)
    assert code == 200, (code, updated)
    code, history = request("GET", f'/produtos/{created["id"]}/historico-precos?tipo=CUSTO', token=token)
    assert code == 200, (code, history)
    event = history["historico"]["items"][0]
    assert event["tipo"] == "CUSTO_CALCULADO" and event["valorAnterior"] == 6 and event["valorNovo"] == 8, event
    assert event["componentesResponsaveis"][0]["id"] == component["id"], event
    kit["componentes"][0]["quantidade"] = 3
    code, changed = request("PUT", f'/produtos/{created["id"]}', kit, token)
    assert code == 200 and changed["precoCusto"] == 12, (code, changed)
    code, history = request("GET", f'/produtos/{created["id"]}/historico-precos?tipo=CUSTO', token=token)
    assert code == 200 and history["historico"]["totalItems"] == 2, history
    assert request("GET", f'/produtos/{created["id"]}/historico-precos')[0] == 401
    evidence = dict(api=BASE, kitCreateStatus=201, componentId=component["id"], kitId=created["id"], initialStock=10, initialKitCost=6, afterComponentCost=8, afterCompositionCost=12, history=history)
    OUT.write_text(json.dumps(evidence, indent=2, ensure_ascii=False), encoding="utf-8")
    print(json.dumps({k: v for k, v in evidence.items() if k != "history"}))

if __name__ == "__main__":
    main()
