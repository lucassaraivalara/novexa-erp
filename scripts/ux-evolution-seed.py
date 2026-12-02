#!/usr/bin/env python3
"""Create deterministic UX Evolution sample records through the local Novexa API."""

from __future__ import annotations

import argparse
import binascii
import json
import struct
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid
import zlib
from datetime import date, timedelta
from decimal import Decimal
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
AGENTS = {
    "integration": {"port": 8080, "database": "novexa_ux_evolution_v82"},
    "codex": {"port": 8081, "database": "novexa_ux_codex_v82"},
    "argon": {"port": 8082, "database": "novexa_ux_argon_v82"},
    "copilot": {"port": 8083, "database": "novexa_ux_copilot_v82"},
}
SEED = "UX03"
PRODUCT_SPECS = {
    "cafe-torrado": {
        "category": "UX03 Mercearia",
        "brand": "UX03 Aurora",
        "supplier": "UX03 Alimentos",
        "unit": "UN",
        "cost": "13.20",
        "price": "25.90",
        "minimum": "4",
    },
    "arroz-integral": {
        "category": "UX03 Mercearia",
        "brand": "UX03 Raiz",
        "supplier": "UX03 Alimentos",
        "unit": "KG",
        "cost": "4.10",
        "price": "8.20",
        "minimum": "6",
    },
    "agua-mineral": {
        "category": "UX03 Bebidas",
        "brand": "UX03 Fonte",
        "supplier": "UX03 Bebidas",
        "unit": "LT",
        "cost": "1.25",
        "price": "3.40",
        "minimum": "8",
    },
    "suco-integral": {
        "category": "UX03 Bebidas",
        "brand": "UX03 Aurora",
        "supplier": "UX03 Bebidas",
        "unit": "PCT",
        "cost": "6.30",
        "price": "12.50",
        "minimum": "5",
    },
    "detergente-neutro": {
        "category": "UX03 Limpeza",
        "brand": "UX03 Casa",
        "supplier": "UX03 Casa",
        "unit": "UN",
        "cost": "2.10",
        "price": "4.80",
        "minimum": "5",
    },
    "papel-toalha": {
        "category": "UX03 Limpeza",
        "brand": "UX03 Casa",
        "supplier": "UX03 Casa",
        "unit": "CX",
        "cost": "8.90",
        "price": "19.90",
        "minimum": "3",
    },
}
PRODUCT_ORDER = list(PRODUCT_SPECS)
PRODUCT_CODES = {
    slug: "UX03-%03d" % (index + 1) for index, slug in enumerate(PRODUCT_ORDER)
}
PRODUCT_NAMES = {
    "cafe-torrado": "Cafe torrado 500 g",
    "arroz-integral": "Arroz integral 1 kg",
    "agua-mineral": "Agua mineral 1 L",
    "suco-integral": "Suco integral 1 L",
    "detergente-neutro": "Detergente neutro 500 ml",
    "papel-toalha": "Papel toalha 2 rolos",
}


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, request, response, code, message, headers, new_url):
        return None


class LocalApi:
    def __init__(self, agent: str):
        self.port = AGENTS[agent]["port"]
        self.base = "http://127.0.0.1:%d" % self.port
        self.opener = urllib.request.build_opener(NoRedirect())

    def request(self, method: str, path: str, token: str | None = None,
                body: dict | None = None, raw: bytes | None = None,
                content_type: str | None = None, accept: str = "application/json"):
        url = path if path.startswith("http://") else self.base + path
        parsed = urllib.parse.urlparse(url)
        if parsed.scheme != "http" or parsed.hostname != "127.0.0.1" or parsed.port != self.port:
            raise RuntimeError("Request blocked: destination is not the selected UX loopback API.")

        headers = {"Accept": accept}
        if token:
            headers["Authorization"] = "Bearer " + token
        data = raw
        if body is not None:
            data = json.dumps(body, separators=(",", ":"), ensure_ascii=False).encode("utf-8")
            headers["Content-Type"] = "application/json"
        elif content_type:
            headers["Content-Type"] = content_type

        request = urllib.request.Request(url, data=data, headers=headers, method=method)
        try:
            with self.opener.open(request, timeout=30) as response:
                response_body = response.read()
                response_type = response.headers.get("Content-Type", "")
        except urllib.error.HTTPError as error:
            detail = error.read(700).decode("utf-8", errors="replace")
            raise RuntimeError("%s %s returned HTTP %s: %s" %
                               (method, parsed.path, error.code, detail)) from error
        except urllib.error.URLError as error:
            raise RuntimeError("%s %s failed: %s" %
                               (method, parsed.path, error.reason)) from error

        if not response_body:
            return None
        if "json" in response_type.lower():
            return json.loads(response_body.decode("utf-8"))
        return response_body

    def get(self, path: str, token: str | None = None):
        return self.request("GET", path, token=token)

    def post(self, path: str, token: str, body: dict):
        return self.request("POST", path, token=token, body=body)


def parse_credentials(path: Path) -> dict[str, str]:
    resolved = path.expanduser().resolve()
    try:
        resolved.relative_to(ROOT)
    except ValueError:
        pass
    else:
        raise RuntimeError("Credentials file must be outside the repository.")
    if not resolved.is_file():
        raise RuntimeError("Credentials file does not exist: %s" % resolved)

    values = {}
    for line in resolved.read_text(encoding="utf-8-sig").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip().strip("\"'")
    required = (
        "UX_ADMIN_CPF",
        "UX_ADMIN_PASSWORD",
        "UX_OPERATOR_CPF",
        "UX_OPERATOR_PASSWORD",
    )
    missing = [key for key in required if not values.get(key)]
    if missing:
        raise RuntimeError("Missing credential keys: " + ", ".join(missing))
    return values


def login(api: LocalApi, cpf: str, password: str, expected_profile: str) -> dict:
    result = api.post("/auth/login", "", {"cpf": cpf, "senha": password})
    if not result or not result.get("token"):
        raise RuntimeError("Local login did not return an access token.")
    if result.get("perfil") != expected_profile:
        raise RuntimeError("Expected local profile %s but received %s." %
                           (expected_profile, result.get("perfil")))
    return result


def page_items(api: LocalApi, path: str, token: str) -> list[dict]:
    result = api.get(path, token)
    if not isinstance(result, dict) or not isinstance(result.get("items"), list):
        raise RuntimeError("Expected a paginated response from %s." % path)
    return result["items"]


def ensure_named(api: LocalApi, token: str, path: str, list_path: str,
                 name_field: str, name: str, payload: dict) -> dict:
    for item in page_items(api, list_path, token):
        if item.get(name_field) == name:
            return item
    return api.post(path, token, payload)


def png_chunk(chunk_type: bytes, data: bytes) -> bytes:
    checksum = binascii.crc32(chunk_type + data) & 0xFFFFFFFF
    return struct.pack(">I", len(data)) + chunk_type + data + struct.pack(">I", checksum)


def synthetic_png(seed: int) -> bytes:
    width = 180
    height = 180
    palette = [
        (38 + (seed * 27) % 170, 72 + (seed * 41) % 150, 95 + (seed * 19) % 140),
        (235, 190 + (seed * 11) % 55, 100 + (seed * 17) % 120),
        (244, 246, 248),
    ]
    rows = bytearray()
    center = width // 2
    radius = 44 + (seed % 3) * 4
    for y in range(height):
        rows.append(0)
        for x in range(width):
            dx = x - center
            dy = y - center
            if 12 <= x < 168 and 12 <= y < 168 and (dx * dx + dy * dy) < radius * radius:
                color = palette[1]
            elif x in range(24, 156) and y in range(24, 156) and (
                    x < 30 or x > 149 or y < 30 or y > 149):
                color = palette[2]
            else:
                mix = min(1.0, max(0.0, (x + y) / (2 * width)))
                color = tuple(int(palette[0][i] * (1 - mix) + palette[2][i] * mix)
                              for i in range(3))
            rows.extend(color)
    header = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
    return (
        b"\x89PNG\r\n\x1a\n"
        + png_chunk(b"IHDR", header)
        + png_chunk(b"IDAT", zlib.compress(bytes(rows), level=9))
        + png_chunk(b"IEND", b"")
    )


def multipart_image(api: LocalApi, token: str, product_id: int, image: bytes, seed: int):
    boundary = "----NovexaUX03" + uuid.uuid4().hex
    body = (
        ("--%s\r\n" % boundary).encode()
        + b'Content-Disposition: form-data; name="arquivo"; filename="ux03-product-%02d.png"\r\n'
          b"Content-Type: image/png\r\n\r\n" % seed
        + image
        + ("\r\n--%s--\r\n" % boundary).encode()
    )
    return api.request(
        "POST",
        "/produtos/%d/imagem" % product_id,
        token=token,
        raw=body,
        content_type="multipart/form-data; boundary=%s" % boundary,
    )


def fetch_image(api: LocalApi, url: str) -> bytes:
    if url.startswith("/"):
        url = api.base + url
    parsed = urllib.parse.urlparse(url)
    if parsed.scheme != "http" or parsed.hostname != "127.0.0.1" or parsed.port != api.port:
        raise RuntimeError("Image URL is not restricted to the selected local API.")
    return api.request("GET", url, accept="image/webp")


def ensure_product_image(api: LocalApi, token: str, product: dict, seed: int):
    product = api.get("/produtos/%d" % product["id"], token)
    image_url = product.get("imagemUrl")
    if image_url:
        try:
            image = fetch_image(api, image_url)
            if image:
                return product, False
        except RuntimeError:
            pass
    updated = multipart_image(api, token, product["id"], synthetic_png(seed), seed)
    return updated, True


def ensure_stock(api: LocalApi, token: str, product_id: int):
    reason = "UX03: estoque inicial"
    movements = page_items(
        api,
        "/estoque/movimentacoes/produto/%d?page=0&size=100" % product_id,
        token,
    )
    if any(item.get("motivo") == reason for item in movements):
        return False
    api.post(
        "/estoque/movimentacoes/entrada",
        token,
        {"produtoId": product_id, "quantidade": 30, "motivo": reason},
    )
    return True


def ensure_payment_config(api: LocalApi, token: str, forms: dict, name: str,
                          form_type: str, wallet_id: int | None, card: bool = False) -> dict:
    configs = api.get("/financeiro/configuracoes-formas-pagamento?situacao=todas", token)
    for config in configs:
        if config.get("nomeExibicao") == name:
            if not config.get("ativo"):
                raise RuntimeError("Payment configuration is inactive: %s." % name)
            return config
    form = forms.get(form_type)
    if not form:
        raise RuntimeError("Payment form is unavailable in the local catalog: %s." % form_type)
    payload = {
        "formaPagamentoId": form["id"],
        "nomeExibicao": name,
        "ativo": True,
    }
    if wallet_id is not None:
        payload["contaFinanceiraDestinoId"] = wallet_id
    if card:
        payload.update({
            "taxaPercentual": 1.5,
            "taxaFixa": 0,
            "prazoRecebimentoDias": 2,
            "maximoParcelasConsumidor": 6,
        })
    return api.post("/financeiro/configuracoes-formas-pagamento", token, payload)


def deterministic_key(value: str) -> str:
    return str(uuid.uuid5(uuid.NAMESPACE_URL, "novexa-ux-evolution/" + value))


def ensure_finance_account(api: LocalApi, token: str) -> dict:
    for account in api.get("/financeiro/contas-financeiras", token):
        if account.get("nome") == "UX03 Carteira digital":
            return account
    return api.post(
        "/financeiro/contas-financeiras",
        token,
        {
            "nome": "UX03 Carteira digital",
            "tipo": "CARTEIRA_DIGITAL",
            "saldoInicial": 5000,
        },
    )


def ensure_cashbox(api: LocalApi, token: str) -> dict:
    for cashbox in api.get("/financeiro/caixas", token):
        if cashbox.get("descricao") == "UX03 PDV principal":
            return cashbox
    return api.post(
        "/financeiro/caixas",
        token,
        {"descricao": "UX03 PDV principal", "ativo": True},
    )


def ensure_open_session(api: LocalApi, token: str, cashbox: dict, operator_id: int) -> dict:
    path = "/financeiro/caixas/%d/sessoes/aberta" % cashbox["id"]
    try:
        session = api.get(path, token)
    except RuntimeError as error:
        if "returned HTTP 404" not in str(error):
            raise
        session = None
    if session:
        if session.get("usuarioAberturaId") != operator_id:
            raise RuntimeError(
                "The seeded cashbox already has an open session owned by another user; "
                "close or coordinate it before seeding."
            )
        return session
    return api.post(
        "/financeiro/caixas/%d/sessoes" % cashbox["id"],
        token,
        {"saldoInicial": 0, "chaveRequisicao": deterministic_key("cash-session")},
    )


def ensure_sale(api: LocalApi, token: str, key: str, items: list[dict],
                customer_id: int, session_id: int, payment_config: dict | None = None,
                installments: list[dict] | None = None) -> dict:
    total = sum(
        (Decimal(str(item["quantidade"])) * Decimal(item["precoUnitarioEsperado"])
         for item in items),
        Decimal("0.00"),
    )
    payload = {
        "chaveRequisicao": deterministic_key("sale/" + key),
        "itens": items,
        "clienteId": customer_id,
        "desconto": 0,
        "totalEsperado": float(total),
        "sessaoCaixaId": session_id,
        "observacoes": "UX03: cenario sintetico " + key,
    }
    if payment_config:
        payload["pagamentos"] = [{
            "configuracaoFormaPagamentoId": payment_config["id"],
            "valor": float(total),
            "valorRecebido": float(total),
        }]
    else:
        payload["pagamentos"] = []
        payload["parcelasPrazo"] = installments
    sale = api.post("/vendas", token, payload)
    if Decimal(str(sale.get("total", "0"))).quantize(Decimal("0.01")) != total.quantize(Decimal("0.01")):
        raise RuntimeError("Sale %s returned a different total than its deterministic request." % key)
    return sale


def ensure_payables(api: LocalApi, token: str, supplier_id: int, wallet_id: int):
    today = date.today()
    definitions = [
        ("UX03 Fornecedor vencido", today - timedelta(days=8), "185.75", False),
        ("UX03 Reposicao de estoque", today + timedelta(days=10), "94.20", True),
        ("UX03 Servico mensal", today + timedelta(days=28), "129.00", False),
    ]
    existing = page_items(api, "/financeiro/contas-pagar?page=0&size=100", token)
    by_name = {item.get("descricao"): item for item in existing}
    result = []
    for description, due, value, should_pay in definitions:
        payable = by_name.get(description)
        if payable is None:
            payable = api.post(
                "/financeiro/contas-pagar",
                token,
                {
                    "descricao": description,
                    "documento": "UX03-" + description[-6:].replace(" ", ""),
                    "fornecedorId": supplier_id,
                    "categoria": "UX03 Operacao",
                    "dataEmissao": today.isoformat(),
                    "dataVencimento": due.isoformat(),
                    "valor": float(Decimal(value)),
                    "observacao": "Registro sintetico para homologacao local.",
                },
            )
        if should_pay and payable.get("status") != "PAGA":
            payable = api.post(
                "/financeiro/contas-pagar/%d/pagar" % payable["id"],
                token,
                {
                    "contaFinanceiraId": wallet_id,
                    "dataPagamento": today.isoformat(),
                    "valorPago": float(Decimal(value)),
                    "juros": 0,
                    "multa": 0,
                    "desconto": 0,
                },
            )
        result.append(payable)
    return result


def ensure_receivables(api: LocalApi, token: str, sale: dict, wallet_id: int):
    receivables = sale.get("contasReceber") or []
    if len(receivables) != 3:
        raise RuntimeError("The installment sale must have exactly three receivables.")
    target = receivables[1]
    if target.get("status") not in ("PAGA", "RECEBIDA") and Decimal(
            str(target.get("saldo", "0"))) > 0:
        return api.post(
            "/financeiro/contas-receber/%d/receber" % target["id"],
            token,
            {
                "contaFinanceiraId": wallet_id,
                "valor": float(Decimal(str(target["saldo"]))),
                "dataRecebimento": date.today().isoformat(),
                "observacao": "UX03: recebimento sintetico.",
                "chaveRequisicao": deterministic_key("receivable-payment/" + str(target["id"])),
            },
        )
    return target


def list_seed_counts(api: LocalApi, admin_token: str, sale_ids: set[int],
                     product_ids: set[int], category_names: set[str],
                     brand_names: set[str], supplier_names: set[str],
                     customer_names: set[str]) -> dict[str, int]:
    categories = page_items(api, "/produtos/categorias?page=0&size=100", admin_token)
    brands = page_items(api, "/produtos/marcas?page=0&size=100", admin_token)
    products = page_items(api, "/produtos?page=0&size=100", admin_token)
    suppliers = page_items(api, "/fornecedores?page=0&size=100", admin_token)
    customers = page_items(api, "/clientes?page=0&size=100", admin_token)
    payables = page_items(api, "/financeiro/contas-pagar?page=0&size=100", admin_token)
    receivables = page_items(api, "/financeiro/contas-receber/pagina?page=0&size=100", admin_token)
    seed_sale_reasons = {"Venda %d" % sale_id for sale_id in sale_ids}
    stock_movements = []
    for product_id in product_ids:
        stock_movements.extend(item for item in page_items(
            api,
            "/estoque/movimentacoes/produto/%d?page=0&size=100" % product_id,
            admin_token,
        ) if item.get("motivo") == "UX03: estoque inicial"
          or item.get("motivo") in seed_sale_reasons)
    sales = []
    for sale_id in sale_ids:
        sales.append(api.get("/vendas/%d" % sale_id, admin_token))
    payables_prefix = sum(1 for item in payables if (item.get("descricao") or "").startswith("UX03 "))
    seed_payables = [item for item in payables
                     if (item.get("descricao") or "").startswith("UX03 ")]
    seed_receivables = [item for item in receivables if item.get("vendaId") in sale_ids]
    return {
        "categories": sum(1 for item in categories if item.get("nome") in category_names),
        "brands": sum(1 for item in brands if item.get("nome") in brand_names),
        "products": sum(1 for item in products if item.get("id") in product_ids),
        "images": sum(1 for item in products
                      if item.get("id") in product_ids and item.get("imagemPath")),
        "units": len({item.get("unidadeMedida") for item in products if item.get("id") in product_ids}),
        "suppliers": sum(1 for item in suppliers if item.get("razaoSocial") in supplier_names),
        "customers": sum(1 for item in customers if item.get("nome") in customer_names),
        "payment_configs": sum(1 for item in api.get(
            "/financeiro/configuracoes-formas-pagamento?situacao=todas", admin_token)
                               if (item.get("nomeExibicao") or "").startswith("UX03 ")),
        "cashboxes": sum(1 for item in api.get("/financeiro/caixas", admin_token)
                         if item.get("descricao") == "UX03 PDV principal"),
        "stock_movements": len(stock_movements),
        "initial_stock_movements": sum(1 for item in stock_movements
                                       if item.get("motivo") == "UX03: estoque inicial"),
        "sale_stock_movements": sum(1 for item in stock_movements
                                    if item.get("motivo") in seed_sale_reasons),
        "sales": len(sales),
        "receivables": len(seed_receivables),
        "paid_receivables": sum(1 for item in seed_receivables
                                if item.get("status") in ("PAGA", "RECEBIDA")),
        "payables": payables_prefix,
        "paid_payables": sum(1 for item in seed_payables if item.get("status") == "PAGA"),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--agent", required=True, choices=sorted(AGENTS))
    parser.add_argument("--credentials", required=True, type=Path,
                        help="External env file with synthetic ADMIN and OPERADOR credentials.")
    args = parser.parse_args()

    try:
        credentials = parse_credentials(args.credentials)
        api = LocalApi(args.agent)
        health = api.get("/actuator/health")
        if health.get("status") != "UP":
            raise RuntimeError("Selected local backend health is not UP.")
        admin = login(api, credentials["UX_ADMIN_CPF"],
                      credentials["UX_ADMIN_PASSWORD"], "ADMIN")
        operator = login(api, credentials["UX_OPERATOR_CPF"],
                         credentials["UX_OPERATOR_PASSWORD"], "OPERADOR")
        admin_token = admin["token"]
        operator_token = operator["token"]

        category_names = {"UX03 Mercearia", "UX03 Bebidas", "UX03 Limpeza"}
        brand_names = {"UX03 Aurora", "UX03 Raiz", "UX03 Fonte", "UX03 Casa"}
        supplier_names = {"UX03 Alimentos", "UX03 Bebidas", "UX03 Casa"}
        customer_names = {"UX03 Cliente Varejo", "UX03 Cliente Corporativo"}
        categories = {}
        for name in sorted(category_names):
            categories[name] = ensure_named(
                api, admin_token, "/produtos/categorias",
                "/produtos/categorias?page=0&size=100", "nome", name,
                {"nome": name, "ativo": True},
            )
        brands = {}
        for name in sorted(brand_names):
            brands[name] = ensure_named(
                api, admin_token, "/produtos/marcas",
                "/produtos/marcas?page=0&size=100", "nome", name,
                {"nome": name, "ativo": True},
            )
        suppliers = {}
        for name in sorted(supplier_names):
            suppliers[name] = ensure_named(
                api, admin_token, "/fornecedores",
                "/fornecedores?page=0&size=100", "razaoSocial", name,
                {
                    "razaoSocial": name,
                    "nomeFantasia": name + " (sintetico)",
                    "email": "qa+" + name.lower().replace(" ", "-") + "@example.invalid",
                    "ativo": True,
                    "cidade": "Cidade Exemplo",
                    "uf": "SP",
                    "observacao": "Cadastro sintetico UX03.",
                },
            )
        customers = {}
        for name in sorted(customer_names):
            customers[name] = ensure_named(
                api, admin_token, "/clientes",
                "/clientes?page=0&size=100", "nome", name,
                {
                    "nome": name,
                    "nomeFantasia": name,
                    "tipoPessoa": "JURIDICA",
                    "email": "qa+" + name.lower().replace(" ", "-") + "@example.invalid",
                    "ativo": True,
                    "observacoesInternas": "Cliente sintetico UX03.",
                },
            )

        existing_products = page_items(api, "/produtos?page=0&size=100", admin_token)
        products = {}
        for index, slug in enumerate(PRODUCT_ORDER):
            spec = PRODUCT_SPECS[slug]
            code = PRODUCT_CODES[slug]
            product = next((item for item in existing_products
                            if item.get("codigoInterno") == code), None)
            if product is None:
                product = api.post(
                    "/produtos",
                    admin_token,
                    {
                        "codigoInterno": code,
                        "nome": PRODUCT_NAMES[slug],
                        "descricao": "Produto sintetico para testes UX/UI; codigo %s." % code,
                        "unidadeMedida": spec["unit"],
                        "precoCusto": float(Decimal(spec["cost"])),
                        "precoVenda": float(Decimal(spec["price"])),
                        "estoqueMinimo": float(Decimal(spec["minimum"])),
                        "controlaEstoque": True,
                        "ativo": True,
                        "categoriaId": categories[spec["category"]]["id"],
                        "marcaId": brands[spec["brand"]]["id"],
                        "fornecedorId": suppliers[spec["supplier"]]["id"],
                    },
                )
                existing_products.append(product)
            products[slug] = product
            ensure_stock(api, admin_token, product["id"])
            ensure_product_image(api, admin_token, product, index + 1)

        wallet = ensure_finance_account(api, admin_token)
        forms = {form.get("tipo"): form for form in api.get("/financeiro/formas-pagamento", admin_token)}
        configs = {
            "cash": ensure_payment_config(
                api, admin_token, forms, "UX03 Dinheiro", "DINHEIRO", None),
            "pix": ensure_payment_config(
                api, admin_token, forms, "UX03 PIX", "PIX", wallet["id"]),
            "credit": ensure_payment_config(
                api, admin_token, forms, "UX03 Cartao credito", "CREDITO",
                wallet["id"], card=True),
        }
        cashbox = ensure_cashbox(api, admin_token)
        session = ensure_open_session(
            api, operator_token, cashbox, operator["id"])
        session_id = session.get("id", session.get("sessaoId"))
        if not session_id:
            raise RuntimeError("The local cash session response has no ID.")

        cafe = products["cafe-torrado"]
        detergent = products["detergente-neutro"]
        rice = products["arroz-integral"]
        water = products["agua-mineral"]
        paper = products["papel-toalha"]
        juice = products["suco-integral"]
        cash_sale = ensure_sale(
            api, operator_token, "cash",
            [
                {"produtoId": cafe["id"], "quantidade": 1, "precoUnitarioEsperado": 25.90},
                {"produtoId": detergent["id"], "quantidade": 3, "precoUnitarioEsperado": 4.80},
            ],
            customers["UX03 Cliente Varejo"]["id"], session_id, configs["cash"],
        )
        pix_sale = ensure_sale(
            api, operator_token, "pix",
            [{"produtoId": juice["id"], "quantidade": 2, "precoUnitarioEsperado": 12.50}],
            customers["UX03 Cliente Varejo"]["id"], session_id, configs["pix"],
        )
        today = date.today()
        term_sale = ensure_sale(
            api, operator_token, "installments",
            [
                {"produtoId": rice["id"], "quantidade": 1, "precoUnitarioEsperado": 8.20},
                {"produtoId": water["id"], "quantidade": 2, "precoUnitarioEsperado": 3.40},
                {"produtoId": paper["id"], "quantidade": 1, "precoUnitarioEsperado": 19.90},
            ],
            customers["UX03 Cliente Corporativo"]["id"],
            session_id,
            installments=[
                {"valor": 12.00, "vencimento": (today - timedelta(days=8)).isoformat()},
                {"valor": 12.00, "vencimento": (today + timedelta(days=10)).isoformat()},
                {"valor": 10.90, "vencimento": (today + timedelta(days=30)).isoformat()},
            ],
        )
        paid_receivable = ensure_receivables(
            api, admin_token, term_sale, wallet["id"])
        payables = ensure_payables(
            api, admin_token, suppliers["UX03 Alimentos"]["id"], wallet["id"])

        # Exercise removal and re-upload while leaving the final synthetic image available.
        image_product = products["cafe-torrado"]
        image_before = api.get("/produtos/%d" % image_product["id"], admin_token)
        old_image_url = image_before.get("imagemUrl")
        if not old_image_url or not fetch_image(api, old_image_url):
            raise RuntimeError("Product image could not be read from local storage.")
        api.request("DELETE", "/produtos/%d/imagem" % image_product["id"],
                    token=admin_token)
        try:
            fetch_image(api, old_image_url)
        except RuntimeError as error:
            if "returned HTTP 404" not in str(error) and "returned HTTP 410" not in str(error):
                raise
        else:
            raise RuntimeError("Deleted product image remains publicly readable.")
        multipart_image(api, admin_token, image_product["id"], synthetic_png(1), 1)
        restored = api.get("/produtos/%d" % image_product["id"], admin_token)
        if not restored.get("imagemUrl") or not fetch_image(api, restored["imagemUrl"]):
            raise RuntimeError("Product image re-upload did not restore local image access.")

        # Query through the public services used by the application.
        dashboard = api.get("/dashboard/resumo", admin_token)
        product_page = page_items(api, "/produtos?page=0&size=100", admin_token)
        inventory_pages = [
            api.get("/estoque/movimentacoes/produto/%d?page=0&size=100" % p["id"], admin_token)
            for p in products.values()
        ]
        payable_page = page_items(api, "/financeiro/contas-pagar?page=0&size=100", admin_token)
        receivable_page = page_items(
            api, "/financeiro/contas-receber/pagina?page=0&size=100", admin_token)
        if not dashboard or not product_page or not inventory_pages or not payable_page or not receivable_page:
            raise RuntimeError("A required local dashboard/catalog/inventory/finance query was empty.")
        sale_ids = {cash_sale["id"], pix_sale["id"], term_sale["id"]}
        product_ids = {item["id"] for item in products.values()}
        counts = list_seed_counts(
            api, admin_token, sale_ids, product_ids, category_names, brand_names,
            supplier_names, customer_names)
        expected = {
            "categories": 3,
            "brands": 4,
            "products": 6,
            "images": 6,
            "units": 5,
            "suppliers": 3,
            "customers": 2,
            "payment_configs": 3,
            "cashboxes": 1,
            "stock_movements": 12,
            "initial_stock_movements": 6,
            "sale_stock_movements": 6,
            "sales": 3,
            "receivables": 3,
            "paid_receivables": 1,
            "payables": 3,
            "paid_payables": 1,
        }
        failures = ["%s=%s (expected %s)" % (key, counts.get(key), value)
                    for key, value in expected.items() if counts.get(key) != value]
        if failures:
            raise RuntimeError("Seed verification mismatch: " + "; ".join(failures))

        print("Seeded local environment: %s" % args.agent)
        print("Database mapping: %s" % AGENTS[args.agent]["database"])
        for key in sorted(counts):
            print("%s=%d" % (key, counts[key]))
        print("open_cash_session_id=%s" % session_id)
        print("paid_receivable_id=%s" % paid_receivable["id"])
        print("cash_sale_id=%s pix_sale_id=%s term_sale_id=%s" %
              (cash_sale["id"], pix_sale["id"], term_sale["id"]))
        print("paid_payable_id=%s" % next(
            item["id"] for item in payables if item.get("status") == "PAGA"))
        print("image_lifecycle=upload,read,delete,verify-removed,reupload,read")
        print("credentials=not-printed")
        return 0
    except (OSError, ValueError, RuntimeError, KeyError, TypeError) as error:
        print("Seed failed: %s" % error, file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
