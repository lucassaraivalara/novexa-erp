import os
import re
from pathlib import Path

from playwright.sync_api import sync_playwright, expect


PRODUCT_NAME = "Café especial sintético"


def abrir_historico(page, base_url):
    page.goto(f"{base_url}/produtos")
    page.wait_for_load_state("networkidle")
    expect(page.get_by_role("heading", name="Produtos")).to_be_visible()
    row = page.get_by_role("row").filter(has_text=PRODUCT_NAME)
    expect(row).to_be_visible()
    row.get_by_role("button", name="Editar produto").click()
    cadastro = page.get_by_role("dialog", name="Editar produto")
    expect(cadastro).to_be_visible()
    page.get_by_role("tab", name="Preços e estoque").click()
    cadastro.get_by_role("button", name="Histórico de preços").click()
    historico = page.get_by_role("dialog", name="Histórico de preços")
    expect(historico).to_be_visible()
    page.wait_for_function("""() => {
        const paper = document.querySelector('.MuiDrawer-paper');
        return paper && Math.abs(paper.getBoundingClientRect().right - window.innerWidth) < 1;
    }""")
    expect(historico.get_by_text(PRODUCT_NAME, exact=True)).to_be_visible()
    return cadastro, historico


def main():
    base_url = os.environ.get("EVO005_BASE_URL", "http://127.0.0.1:5285")
    cpf = os.environ["EVO005_SYNTHETIC_CPF"]
    password = os.environ["EVO005_SYNTHETIC_PASSWORD"]
    evidence_dir = Path(__file__).resolve().parents[2] / "docs" / "evolucao-operacional" / "evidencias" / "EVO-005"
    evidence_dir.mkdir(parents=True, exist_ok=True)
    page_errors = []

    with sync_playwright() as playwright:
        browser = playwright.chromium.launch(headless=True)
        page = browser.new_page(viewport={"width": 1440, "height": 960}, device_scale_factor=1)
        page.on("pageerror", lambda error: page_errors.append(str(error)))

        page.goto(f"{base_url}/login")
        page.get_by_label("CPF").fill(cpf)
        page.get_by_label("Senha", exact=True).fill(password)
        page.get_by_role("button", name="Acessar", exact=True).click()
        expect(page).to_have_url(re.compile(r"/dashboard$"))

        # Alteração real pelo cadastro: ambos os eventos devem ser persistidos.
        page.goto(f"{base_url}/produtos")
        page.wait_for_load_state("networkidle")
        row = page.get_by_role("row").filter(has_text=PRODUCT_NAME)
        expect(row).to_be_visible()
        row.get_by_role("button", name="Editar produto").click()
        page.get_by_role("tab", name="Preços e estoque").click()
        page.get_by_role("textbox", name="Preço de custo").fill("13,50")
        page.get_by_role("textbox", name="Preço de venda").fill("27,90")
        page.get_by_role("button", name="Salvar alterações").click()
        expect(page.get_by_text("Produto atualizado com sucesso.")).to_be_visible()

        # Verifica que a consulta contextual preserva um campo não salvo.
        page.get_by_role("row").filter(has_text=PRODUCT_NAME).get_by_role("button", name="Editar produto").click()
        cadastro = page.get_by_role("dialog", name="Editar produto")
        campo_nome = cadastro.get_by_role("textbox", name="Nome")
        campo_nome.fill("Rascunho ainda não salvo")
        page.get_by_role("tab", name="Preços e estoque").click()
        cadastro.get_by_role("button", name="Histórico de preços").click()
        historico = page.get_by_role("dialog", name="Histórico de preços")
        expect(historico).to_be_visible()
        expect(historico.get_by_text("R$ 13,50", exact=True).first).to_be_visible()
        expect(historico.get_by_text("R$ 27,90", exact=True).first).to_be_visible()
        expect(historico.get_by_text("R$ 12,50", exact=True)).to_be_visible()
        expect(historico.get_by_text("R$ 24,90", exact=True)).to_be_visible()
        historico.get_by_role("tab", name="Custo").click()
        expect(historico.get_by_text("R$ 12,50", exact=True)).to_be_visible()
        expect(historico.get_by_text("R$ 24,90", exact=True)).to_have_count(0)
        historico.get_by_role("tab", name="Todos").click()
        historico.get_by_role("button", name="Fechar histórico de preços").click()
        expect(historico).to_be_hidden()
        page.get_by_role("tab", name="Dados gerais").click()
        expect(campo_nome).to_have_value("Rascunho ainda não salvo")

        for theme in ("light", "dark"):
            for width, height, device in ((1440, 960, "desktop"), (390, 844, "mobile")):
                page.evaluate("choice => localStorage.setItem('novexa-theme-choice', choice)", theme)
                page.set_viewport_size({"width": width, "height": height})
                page.reload()
                cadastro, historico = abrir_historico(page, base_url)
                expect(historico.get_by_role("tab", name="Todos")).to_be_visible()
                expect(historico.get_by_text("Lucas Saraiva", exact=False).first).to_be_visible()
                page.screenshot(path=str(evidence_dir / f"historico-precos-{device}-{theme}.png"))
                historico.get_by_role("button", name="Fechar histórico de preços").click()
                expect(cadastro).to_be_visible()

        browser.close()
    if page_errors:
        raise AssertionError("Erros JavaScript na interface: " + " | ".join(page_errors))
    print(f"Homologação Playwright real concluída. Capturas: {evidence_dir}")


if __name__ == "__main__":
    main()
