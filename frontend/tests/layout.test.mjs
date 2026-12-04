import { after, before, test } from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { createServer } from "vite";
import { chromium, expect } from "@playwright/test";

let server;
let browser;
let url;
const fixture = `
import React from 'react';
import {createRoot} from 'react-dom/client';
import {ThemeProvider,CssBaseline} from '@mui/material';
import {BrowserRouter,Routes,Route,useLocation} from 'react-router-dom';
import MainLayout from '/src/components/layout/MainLayout.tsx';
import AppRoutes from '/src/routes/AppRoutes.tsx';
import theme from '/src/theme/theme.ts';
function Content(){const location=useLocation();return React.createElement('h2',null,'Conteudo '+location.pathname);}
createRoot(document.getElementById('root')).render(React.createElement(ThemeProvider,{theme},
    React.createElement(CssBaseline),React.createElement(BrowserRouter,null,
    new URLSearchParams(location.search).has('real') ? React.createElement(AppRoutes) : React.createElement(Routes,null,
        React.createElement(Route,{path:'/login',element:React.createElement('h2',null,'Login') }),
        React.createElement(Route,{element:React.createElement(MainLayout)},
            React.createElement(Route,{path:'*',element:React.createElement(Content)}))))));
`;

before(async () => {
    server = await createServer({
        cacheDir: "node_modules/.vite-layout-tests",
        server: {host:"127.0.0.1",port:0,hmr:false},
        plugins: [{
            name: "layout-test-fixture",
            resolveId(id) { if (id === "/layout-fixture.js") return "\0layout-fixture.js"; },
            load(id) { if (id === "\0layout-fixture.js") return fixture; },
            configureServer(vite) {
                vite.middlewares.use(async (req,res,next) => {
                    if (!["/configuracoes/recebimentos-caixa","/dashboard","/pdv","/vendas","/estoque","/clientes","/produtos","/empresa","/usuarios","/configuracoes","/financeiro/contas-pagar","/financeiro/recebiveis","/financeiro/contas-financeiras","/financeiro/formas-pagamento","/financeiro/dados-bancarios","/login"].includes(req.url.split('?')[0])) return next();
                    res.setHeader("Content-Type","text/html");
                    res.end(await vite.transformIndexHtml(req.url,'<div id="root"></div><script type="module" src="/layout-fixture.js"></script>'));
                });
            },
        }],
    });
    await server.listen();
    url = `http://127.0.0.1:${server.httpServer.address().port}`;
    browser = await chromium.launch({headless:true});
});
after(async () => { await browser?.close(); await server?.close(); });

async function withLayout(run, options = {}) {
    const page = await browser.newPage({viewport:{width:1440,height:900}});
    await page.addInitScript(session => localStorage.setItem("novexa-auth",JSON.stringify(session)), {
        token:"test",perfil:options.perfil ?? "ADMIN",nomeUsuario:options.usuario ?? "Maria Silva",
        empresa:{id:1,nomeFantasia:options.empresa ?? "Loja Novexa",razaoSocial:"Razao social",logomarca:options.logo},
    });
    try {
        await page.goto(`${url}/clientes`);
        await page.getByRole("navigation",{name:"Menu principal"}).waitFor();
        await run(page);
    } finally { await page.close(); }
}

test("Sidebar organiza grupos, atalhos e hierarquia de submenus", () => withLayout(async page => {
    const nav = page.getByRole("navigation",{name:"Menu principal"});
    const areas = nav.getByRole("list",{name:"Áreas do sistema"});
    assert.equal(await areas.getByRole("link",{name:"Visão geral",exact:true}).getAttribute("href"),"/dashboard");
    for (const domain of ["Cadastros","Estoque","Vendas","Financeiro"]) {
        assert.equal(await areas.getByRole("button",{name:domain,exact:true}).count(),1);
    }
    assert.equal(await nav.getByRole("link",{name:"Configurações",exact:true}).getAttribute("href"),"/configuracoes");
    assert.equal(await nav.getByRole("link",{name:"Abrir PDV",exact:true}).getAttribute("href"),"/pdv");
    assert.deepEqual(await areas.getByRole("link").allTextContents(),["Visão geral","Produtos","Minha Loja Virtual","Clientes","Fornecedores"]);
    const active = areas.getByRole("link",{name:"Clientes",exact:true});
    assert.equal(await active.getAttribute("aria-current"),"page");
    assert.equal(await nav.getByRole("button",{name:/Novo Cliente/}).count(),0);
    await areas.getByRole("button",{name:"Vendas",exact:true}).click();
    assert.equal(await nav.getByRole("link",{name:"PDV",exact:true}).getAttribute("href"),"/pdv");
    await areas.getByRole("button",{name:"Financeiro",exact:true}).click();
    assert.deepEqual(await areas.getByRole("link").allTextContents(),[
        "Visão geral","Produtos","Minha Loja Virtual","Clientes","Fornecedores","PDV","Central de Vendas",
        "Caixas","Contas e saldos","Contas a Pagar","Contas a Receber","Recebimentos de cartão",
    ]);
    assert.equal(await nav.getByRole("link",{name:"Caixas",exact:true}).getAttribute("href"),"/financeiro/caixas");
    assert.equal(new URL(page.url()).pathname,"/clientes");
}));

test("Novos labels preservam URLs e titulos da topbar", () => withLayout(async page => {
    for (const [label,path,title,domain] of [
        ["Central de Vendas","/vendas","Central de Vendas","Vendas"], ["Recebimentos de cartão","/financeiro/recebiveis","Recebimentos de cartão","Financeiro"],
        ["Contas e saldos","/financeiro/contas-financeiras","Contas e saldos","Financeiro"],
    ]) {
        const nav = page.getByRole("navigation",{name:"Menu principal"});
        const breadcrumb = page.getByRole("navigation",{name:"Navegação estrutural"});
        const group = nav.getByRole("button",{name:domain,exact:true});
        if (await group.getAttribute("aria-expanded") !== "true") await group.click();
        const link = nav.getByRole("link",{name:label,exact:true});
        assert.equal(await link.getAttribute("href"),path);
        await link.click();
        await page.waitForURL(`${url}${path}`);
        await expect(breadcrumb.getByText(title,{exact:true})).toBeVisible();
        await page.getByRole("heading",{name:`Conteudo ${path}`,exact:true}).waitFor();
        assert.equal(new URL(page.url()).pathname,path);
        await expect(link).toHaveAttribute("aria-current","page");
    }
}));

async function mockCatalogs(page) {
    await page.route("http://localhost:8080/**",route => {
        const path = new URL(route.request().url()).pathname;
        const data = path === "/dashboard/resumo"
            ? {faturamentoHoje:0,quantidadeVendasHoje:0,ticketMedioHoje:0,quantidadeProdutosEstoqueBaixo:0,quantidadeClientesAtivos:0,sessoesCaixaAbertas:[]}
            : path.endsWith("/pagina") || ["/clientes","/produtos","/fornecedores","/vendas","/estoque/entradas"].includes(path)
                ? {items:[],page:0,size:25,totalItems:0,totalPages:0} : [];
        return route.fulfill({status:200,contentType:"application/json",body:JSON.stringify(data)});
    });
}

test("Visão geral abre Dashboard diretamente em desktop e mobile", () => withLayout(async page => {
    await mockCatalogs(page);
    for (const width of [1440,390]) {
        await page.setViewportSize({width,height:844});
        await page.goto(`${url}/clientes?real`);
        const nav = page.getByRole("navigation",{name:width < 600 ? "Atalhos rápidos" : "Menu principal"});
        const overview = nav.getByRole("link",{name:width < 600 ? "Início" : "Visão geral",exact:true});
        assert.equal(await overview.getAttribute("href"),"/dashboard");
        await overview.focus();
        await page.keyboard.press("Enter");
        await page.getByRole("heading",{name:/Maria Silva/}).waitFor();
        assert.equal(new URL(page.url()).pathname,"/dashboard");
        assert.equal(await page.getByRole("navigation",{name:"Menu principal"}).count(),width < 600 ? 0 : 1);
    }
}));

test("Central compacta preserva destinos, teclado e acesso no rodape sem consultar catalogos", () => withLayout(async page => {
    const requests = [];
    const statusCaixa = "/financeiro/caixas/sessoes/abertas";
    await page.route(`**${statusCaixa}`,route => route.fulfill({status:200,contentType:"application/json",body:"[]"}));
    page.on("request",request => {
        if (["xhr","fetch"].includes(request.resourceType()) && !request.url().includes(statusCaixa)) requests.push(request.url());
    });
    for (const [width,height] of [[1440,900],[1366,768],[1024,768],[390,844],[320,568],[1024,320],[390,320]]) {
        await page.setViewportSize({width,height});
        await page.goto(`${url}/configuracoes?real`);
        const main = page.getByRole("main");
        await main.getByRole("heading",{name:"Configurações",exact:true}).waitFor();
        assert.deepEqual(await main.getByRole("heading",{level:2}).allTextContents(),["Empresa","Usuários e acesso","Financeiro","Produtos"]);
        const links = main.getByRole("link");
        assert.deepEqual(await links.evaluateAll(items => items.map(item => item.getAttribute("href"))),[
            "/empresa","/usuarios","/configuracoes/recebimentos-caixa","/financeiro/formas-pagamento","/financeiro/dados-bancarios","/configuracoes/categorias-produtos","/configuracoes/marcas-produtos",
        ]);
        for (const link of await links.all()) {
            await link.focus();
            await expect(link).toBeFocused();
            const bounds = await link.boundingBox();
            assert.ok(bounds.y >= -1 && bounds.y + bounds.height <= height + 1,`Link fora da janela em ${width}x${height}`);
        }
        if (width < 600) await page.getByRole("navigation",{name:"Atalhos rápidos"}).getByRole("button",{name:"Mais",exact:true}).click();
        const nav = page.getByRole("navigation",{name:"Menu principal"});
        const config = nav.getByRole("link",{name:"Configurações",exact:true});
        await config.scrollIntoViewIfNeeded();
        await expect(config).toHaveAttribute("aria-current","page");
        assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),true);
        if (height >= 568) {
            const bounds = await config.boundingBox();
            const menuBounds = await nav.boundingBox();
            assert.ok(bounds.y >= menuBounds.y && bounds.y + bounds.height <= menuBounds.y + menuBounds.height);
            if (width >= 600) {
                const hoverPreference = nav.getByRole("switch",{name:"Expandir ao passar o mouse",exact:true});
                const preferenceBounds = await hoverPreference.boundingBox();
                assert.ok(bounds.y + bounds.height <= preferenceBounds.y,"Configurações deve ficar acima da preferência de hover");
            }
        }
        if (process.env.NOVEXA_NAV_SCREENSHOTS) await page.screenshot({path:`node_modules/.vite-layout-tests/configuracoes-${width}-${height}.png`,fullPage:true});
    }
    assert.deepEqual(requests,[],"A central não deve consultar catálogos; o cabeçalho pode consultar o estado do Caixa");
}));

test("Rotas administrativas diretas mantem Configuracoes ativa, retorno e historico", () => withLayout(async page => {
    await mockCatalogs(page);
    const nav = page.getByRole("navigation",{name:"Menu principal"});
    for (const [path,title] of [["/empresa","Empresas"],["/usuarios","Usuários"],["/financeiro/formas-pagamento","Formas de pagamento"],["/financeiro/dados-bancarios","Dados bancários"]]) {
        await page.goto(`${url}${path}?real&origem=atalho`);
        await page.getByRole("main").getByRole("heading",{name:title,exact:true}).waitFor();
        const config = nav.getByRole("link",{name:"Configurações",exact:true});
        await expect(config).toHaveAttribute("aria-current","page");
        const back = page.getByRole("link",{name:"Voltar às configurações",exact:true});
        assert.equal(await back.getAttribute("href"),"/configuracoes");
        assert.equal(new URL(page.url()).searchParams.get("origem"),"atalho");
        await back.click();
        await page.getByRole("main").getByRole("heading",{name:"Configurações",exact:true}).waitFor();
        await page.goBack();
        await page.getByRole("main").getByRole("heading",{name:title,exact:true}).waitFor();
        assert.equal(new URL(page.url()).searchParams.get("origem"),"atalho");
        await config.click();
        await page.getByRole("main").locator(`a[href="${path}"]`).click();
        await page.getByRole("main").getByRole("heading",{name:title,exact:true}).waitFor();
        assert.equal(new URL(page.url()).pathname,path);
    }
}));

test("Dados Bancários restaura a aba pela URL e preserva outros parâmetros", () => withLayout(async page => {
    await mockCatalogs(page);
    await page.goto(`${url}/financeiro/dados-bancarios?real&origem=atalho&aba=agencias`);
    const tabs = page.getByRole("tablist", { name: "Cadastros de dados bancários" });
    await expect(tabs.getByRole("tab", { name: "Agências", exact: true })).toHaveAttribute("aria-selected", "true");

    await tabs.getByRole("tab", { name: "Contas Bancárias", exact: true }).click();
    let parametros = new URL(page.url()).searchParams;
    assert.equal(parametros.get("aba"), "contas");
    assert.equal(parametros.get("origem"), "atalho");
    await expect(tabs.getByRole("tab", { name: "Contas Bancárias", exact: true })).toHaveAttribute("aria-selected", "true");

    await tabs.getByRole("tab", { name: "Bancos", exact: true }).click();
    parametros = new URL(page.url()).searchParams;
    assert.equal(parametros.has("aba"), false);
    assert.equal(parametros.get("origem"), "atalho");
    await expect(tabs.getByRole("tab", { name: "Bancos", exact: true })).toHaveAttribute("aria-selected", "true");
}));

test("Vender abre o PDV real na rota protegida e sem duplicar layout", () => withLayout(async page => {
    await mockCatalogs(page);
    await page.goto(`${url}/clientes?real`);
    const sell = page.getByRole("navigation",{name:"Menu principal"}).getByRole("link",{name:"Abrir PDV",exact:true});
    assert.equal(await sell.getAttribute("href"),"/pdv");
    await sell.click();
    // Sem caixa aberto, o dialog operacional existente oculta o conteudo de fundo do leitor de tela.
    await page.getByRole("heading",{name:/Vender/,includeHidden:true}).waitFor();
    assert.equal(new URL(page.url()).pathname,"/pdv");
    assert.equal(await page.getByRole("navigation",{name:"Menu principal"}).count(),0);
}));

test("Produtos e Estoque preservam abas contextuais reais", () => withLayout(async page => {
    await mockCatalogs(page);
    await page.goto(`${url}/produtos?real&origem=atalho`);
    const products = page.getByRole("tablist",{name:"Cadastros de produtos"});
    await products.waitFor();
    assert.deepEqual(await products.getByRole("tab").allTextContents(),["Produtos","Fornecedores"]);
    await products.getByRole("tab",{name:"Fornecedores",exact:true}).click();
    await expect(products.getByRole("tab",{name:"Fornecedores",exact:true})).toHaveAttribute("aria-selected","true");
    assert.equal(new URL(page.url()).searchParams.get("aba"),"fornecedores");
    assert.equal(new URL(page.url()).searchParams.get("origem"),"atalho");
    const nav = page.getByRole("navigation",{name:"Menu principal"});
    await expect(nav.getByRole("link",{name:"Fornecedores",exact:true})).toHaveAttribute("aria-current","page");
    await page.getByRole("link",{name:"Produtos",exact:true}).click();
    await expect(products.getByRole("tab",{name:"Produtos",exact:true})).toHaveAttribute("aria-selected","true");
    await nav.getByRole("link",{name:"Fornecedores",exact:true}).click();
    await expect(products.getByRole("tab",{name:"Fornecedores",exact:true})).toHaveAttribute("aria-selected","true");
    await page.goto(`${url}/estoque?real&origem=atalho`);
    const stock = page.getByRole("tablist",{name:"Área de estoque"});
    await stock.waitFor();
    assert.deepEqual(await stock.getByRole("tab").allTextContents(),["Saldo","Entradas de mercadoria"]);
    await stock.getByRole("tab",{name:"Entradas de mercadoria",exact:true}).click();
    await page.getByRole("button",{name:"Entrada manual",exact:true}).waitFor();
    assert.equal(await stock.getByRole("tab",{name:"Entradas de mercadoria",exact:true}).getAttribute("aria-selected"),"true");
    assert.equal(new URL(page.url()).searchParams.get("aba"),"entradas");
    assert.equal(new URL(page.url()).searchParams.get("origem"),"atalho");
    await expect(nav.getByRole("link",{name:"Entradas de mercadoria",exact:true})).toHaveAttribute("aria-current","page");
    await page.getByRole("link",{name:"Saldo",exact:true}).click();
    await expect(stock.getByRole("tab",{name:"Saldo",exact:true})).toHaveAttribute("aria-selected","true");
    await nav.getByRole("link",{name:"Entradas de mercadoria",exact:true}).click();
    await expect(stock.getByRole("tab",{name:"Entradas de mercadoria",exact:true})).toHaveAttribute("aria-selected","true");
}));

test("Cabecalhos de pagina e atalhos usam a nomenclatura da navegacao", async () => {
    for (const [file,title] of [["Financeiro/Recebiveis","Recebimentos de cartão"],["Financeiro/ContasFinanceiras","Contas Financeiras"],["Financeiro/FormasPagamento","Formas de pagamento"],["Vendas/CentralVendas","Central de Vendas"]]) {
        const source = await readFile(new URL(`../src/pages/${file}.tsx`,import.meta.url),"utf8");
        const tituloDireto = source.includes(`titulo="${title}"`);
        const tituloCondicional = file === "Vendas/CentralVendas" && source.includes(`titulo={analise ? "Análise de vendas" : "${title}"}`);
        assert.ok(tituloDireto || tituloCondicional);
    }
    for (const file of ["Dashboard/Dashboard","Vendas/CentralVendas"]) {
        const source = await readFile(new URL(`../src/pages/${file}.tsx`,import.meta.url),"utf8");
        assert.match(source,/to="\/pdv"/);
        assert.match(source,/startIcon={<AddShoppingCartRoundedIcon/);
        assert.match(source,file === "Dashboard/Dashboard" ? />Vender<\/Button>/ : />Nova venda<\/Button>/);
    }
});

test("Sidebar preserva navegacao, expansao e foco de teclado", () => withLayout(async page => {
    const nav = page.getByRole("navigation",{name:"Menu principal"});
    const domain = nav.getByRole("button",{name:"Cadastros",exact:true});
    await domain.focus();
    await page.keyboard.press("ArrowRight");
    const products = nav.getByRole("link",{name:"Produtos",exact:true});
    assert.equal(await products.evaluate(el => el === document.activeElement),true);
    await page.keyboard.press("ArrowLeft");
    assert.equal(await domain.evaluate(el => el === document.activeElement),true);
    await page.keyboard.press("ArrowRight");
    await expect(products).toBeFocused();
    await page.keyboard.press("Enter");
    await page.getByRole("heading",{name:"Conteudo /produtos"}).waitFor();
    await expect(products).toHaveAttribute("aria-current","page");
    const group = nav.getByRole("button",{name:"Financeiro",exact:true});
    await group.click();
    assert.equal(await group.getAttribute("aria-expanded"),"true");
    await group.click();
    assert.equal(await group.getAttribute("aria-expanded"),"false");
    await group.click();
    await nav.getByRole("link",{name:"Contas a Pagar",exact:true}).click();
    await page.getByRole("heading",{name:"Conteudo /financeiro/contas-pagar",exact:true}).waitFor();
}));

for (const perfil of ["ADMIN","GERENTE","OPERADOR","USUARIO"]) test(`Central e rota preservam restricao de Usuarios para ${perfil}`, () => withLayout(async page => {
    await mockCatalogs(page);
    await page.goto(`${url}/configuracoes?real`);
    const central = page.getByRole("main");
    await central.getByRole("heading",{name:"Configurações",exact:true}).waitFor();
    assert.equal(await central.getByRole("link",{name:/Usuários/}).count(),perfil === "ADMIN" ? 1 : 0);
    assert.equal(await central.getByRole("region",{name:"Usuários e acesso",exact:true}).count(),perfil === "ADMIN" ? 1 : 0);
    assert.equal(await central.getByRole("link",{name:/Empresas/}).count(),1);
    await page.getByRole("button",{name:"Cadastros",exact:true}).click();
    assert.equal(await page.getByRole("navigation").getByRole("link",{name:"Clientes",exact:true}).count(),1);
    await page.goto(`${url}/usuarios?real`);
    if (perfil === "ADMIN") await page.getByRole("main").getByRole("heading",{name:"Usuários",exact:true}).waitFor();
    else await page.waitForURL(`${url}/dashboard`);
}, {perfil}));

test("Sidebar mostra tooltip apenas no rail recolhido", () => withLayout(async page => {
    const nav = page.getByRole("navigation",{name:"Menu principal"});
    await nav.getByRole("button",{name:"Cadastros",exact:true}).hover();
    await page.waitForTimeout(700);
    assert.equal(await page.getByRole("tooltip").count(),0);
    await nav.getByRole("button",{name:"Desafixar menu",exact:true}).click();
    await page.mouse.move(700,100);
    await nav.getByRole("button",{name:"Cadastros",exact:true}).hover();
    await page.getByRole("tooltip",{name:"Cadastros",exact:true}).waitFor();
}));

test("Rail desktop e menu móvel preservam alvos e acesso administrativo em janelas baixas", () => withLayout(async page => {
    await page.setViewportSize({width:1024,height:320});
    const nav = page.getByRole("navigation",{name:"Menu principal"});
    await nav.getByRole("button",{name:"Desafixar menu",exact:true}).click();
    await page.mouse.move(700,100);
    const rail = page.getByLabel("Áreas compactas",{exact:true});
    const admin = nav.getByRole("link",{name:"Configurações",exact:true});
    await rail.hover();
    await page.mouse.wheel(0,600);
    await expect.poll(() => rail.evaluate(element => element.scrollTop),{timeout:1500}).toBeGreaterThan(0);
    const sizes = await rail.locator("button,a").evaluateAll(elements => elements.map(element => element.getBoundingClientRect().height));
    assert.ok(sizes.every(height => height >= 40),`compact targets shrank at 1024px: ${sizes}`);
    const bounds = await admin.boundingBox();
    assert.ok(bounds.y >= 0 && bounds.y + bounds.height <= 320);
    await admin.focus();
    await page.keyboard.press("Enter");
    await page.waitForURL(`${url}/configuracoes`);
    await expect(nav.getByRole("link",{name:"Configurações",exact:true})).toHaveAttribute("aria-current","page");
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),true);

    await page.setViewportSize({width:390,height:320});
    const bottomNav = page.getByRole("navigation",{name:"Atalhos rápidos"});
    await expect(bottomNav.locator(".MuiBottomNavigation-root")).toHaveCSS("height","56px");
    const more = bottomNav.getByRole("button",{name:"Mais",exact:true});
    await more.focus();
    await page.keyboard.press("Enter");
    const mobileNav = page.getByRole("navigation",{name:"Menu principal"});
    const mobileConfig = mobileNav.getByRole("link",{name:"Configurações",exact:true});
    await mobileConfig.focus();
    await page.keyboard.press("Enter");
    await page.waitForURL(`${url}/configuracoes`);
    await bottomNav.getByRole("button",{name:"Mais",exact:true}).click();
    await expect(page.getByRole("navigation",{name:"Menu principal"}).getByRole("link",{name:"Configurações",exact:true}))
        .toHaveAttribute("aria-current","page");
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),true);
}));

test("AppHeader preserva titulo, empresa, usuario, iniciais e logout", () => withLayout(async page => {
    await page.getByRole("navigation",{name:"Navegação estrutural"}).getByText("Clientes",{exact:true}).waitFor();
    await page.getByText("Loja Novexa",{exact:true}).waitFor();
    await page.getByText("Maria Silva",{exact:true}).waitFor();
    await page.getByText("MS",{exact:true}).waitFor();
    const logout = page.getByRole("button",{name:"Sair",exact:true});
    await logout.hover();
    await page.getByRole("tooltip",{name:"Sair",exact:true}).waitFor();
    await logout.click();
    await page.getByRole("heading",{name:"Login",exact:true}).waitFor();
    assert.equal(await page.evaluate(() => localStorage.getItem("novexa-auth")),null);
}));

test("Dashboard usa identidade real, atalhos funcionais e não transborda nos breakpoints alvo", () => withLayout(async page => {
    await mockCatalogs(page);
    await page.goto(`${url}/dashboard?real`);
    await page.getByRole("heading",{name:/Maria Silva/}).waitFor();
    await page.getByText("Loja Novexa",{exact:true}).waitFor();
    for (const [label,path] of [
        [/Nova venda/,"/pdv"], [/Entrada de mercadoria/,"/estoque?aba=entradas"], [/Confirmar PIX/,"/vendas"], [/Pagar conta/,"/financeiro/contas-pagar"],
    ]) assert.equal(await page.getByRole("link",{name:label}).getAttribute("href"),path);
    await page.getByText("Nenhum caixa aberto no momento.").waitFor();
    assert.equal(await page.getByRole("link",{name:"Abrir caixa",exact:true}).getAttribute("href"),"/financeiro/caixas");
    for (const width of [1440,1024,390]) {
        await page.setViewportSize({width,height:900});
        await expect(page.getByRole("main")).toHaveCSS("width",`${width - (width < 600 ? 0 : 244)}px`);
        assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth),true,`horizontal overflow at ${width}px`);
        const rows = await page.locator('a[aria-label^="Nova venda"],a[aria-label^="Entrada de mercadoria"],a[aria-label^="Confirmar PIX"],a[aria-label^="Pagar conta"]').evaluateAll(links => new Set(links.map(link => Math.round(link.getBoundingClientRect().top))).size);
        assert.equal(rows,2,`quick actions should remain 2x2 at ${width}px`);
        if (process.env.NOVEXA_DASHBOARD_SCREENSHOTS) await page.screenshot({path:`node_modules/.vite-layout-tests/dashboard-${width}.png`,fullPage:true});
    }
    await page.getByRole("link",{name:/Entrada de mercadoria/}).click();
    await page.waitForURL(`${url}/estoque?aba=entradas`);
    assert.equal(await page.getByRole("tab",{name:"Entradas de mercadoria",exact:true}).getAttribute("aria-selected"),"true");
}, {usuario:"Maria Silva",empresa:"Loja Novexa"}));

test("AppHeader preserva logo e nomes longos com ellipsis e tooltip condicional", () => withLayout(async page => {
    const company = "Empresa com nome fantasia muito longo para testar truncamento visual sem perda de conteudo";
    const user = "Usuario com nome completo muito longo para verificar o tooltip do header";
    const logo = page.getByRole("img",{name:company,exact:true});
    await logo.waitFor();
    assert.equal(await logo.evaluate(img => img.complete && img.naturalWidth > 0),true);
    for (const name of [company,user]) {
        const label = page.getByText(name,{exact:true});
        assert.equal(await label.evaluate(el => getComputedStyle(el).textOverflow),"ellipsis");
        assert.equal(await label.evaluate(el => el.scrollWidth > el.clientWidth),true);
        await label.hover();
        await page.getByRole("tooltip",{name,exact:true}).waitFor();
        await page.mouse.move(0,0);
        await page.getByRole("tooltip").waitFor({state:"hidden"});
    }
}, {empresa:"Empresa com nome fantasia muito longo para testar truncamento visual sem perda de conteudo",usuario:"Usuario com nome completo muito longo para verificar o tooltip do header",logo:"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a3ioAAAAASUVORK5CYII="}));

test("MainLayout preserva Outlet e estrutura fluida nos tres breakpoints", () => withLayout(async page => {
    for (const width of [1440,1024,390]) {
        await page.setViewportSize({width,height:900});
        await page.getByRole("heading",{name:"Conteudo /clientes"}).waitFor();
        const nav = page.getByRole("navigation",{name:"Menu principal"});
        const bottomNav = page.getByRole("navigation",{name:"Atalhos rápidos"});
        if (width < 600) {
            await expect(nav).toHaveCount(0);
            await expect(bottomNav.locator(".MuiBottomNavigation-root")).toHaveCSS("height","56px");
        } else {
            await expect(nav).toHaveCSS("width","244px");
            await expect(bottomNav).toHaveCount(0);
        }
        const sizes = await page.evaluate(() => ({page:document.documentElement.scrollWidth,header:document.querySelector('header').getBoundingClientRect().height,
            sidebar:document.querySelector('nav[aria-label="Menu principal"]')?.getBoundingClientRect().width ?? 0,
            padding:getComputedStyle(document.querySelector('main')).paddingLeft}));
        assert.ok(sizes.page <= width);
        assert.equal(sizes.header,53);
        assert.equal(sizes.sidebar,width < 600 ? 0 : 244);
        assert.equal(sizes.padding,width < 600 ? "12px" : "20px");
        assert.equal(await page.getByText("Loja Novexa",{exact:true}).isVisible(),width >= 900);
        assert.equal(await page.getByRole("button",{name:"Sair",exact:true}).isVisible(),true);
        if (width < 600) {
            await bottomNav.getByRole("button",{name:"Mais",exact:true}).click();
            await expect(nav.getByRole("link",{name:"Configurações",exact:true})).toBeVisible();
        } else {
            assert.equal(await nav.getByRole("button",{name:"Financeiro",exact:true}).isVisible(),true);
        }
        if (process.env.NOVEXA_NAV_SCREENSHOTS) await page.screenshot({path:`node_modules/.vite-layout-tests/navigation-${width}.png`,fullPage:true});
    }
}));

test("Menu flutuante sobrepoe conteudo sem deslocamento e fecha ao clicar fora", () => withLayout(async page => {
    await mockCatalogs(page);
    await page.goto(`${url}/dashboard?real`);
    await page.getByRole("heading",{name:/Maria Silva/}).waitFor();
    const nav = page.getByRole("navigation",{name:"Menu principal"});
    for (const [width,height] of [[1366,768],[1920,1080],[1024,768]]) {
        await page.setViewportSize({width,height});
        await nav.getByRole("button",{name:"Desafixar menu",exact:true}).click();
        await page.mouse.move(width-20,100);
        await expect(nav).toHaveCSS("width","64px");
        await expect(page.getByRole("main")).toHaveCSS("width",`${width - 64}px`);
        const before = await page.locator("main").boundingBox();
        const trigger = nav.getByRole("button",{name:"Financeiro",exact:true});
        const bounds = await trigger.boundingBox();
        await trigger.click();
        const region = page.getByRole("region",{name:"Funções de Financeiro"});
        await region.waitFor();
        assert.deepEqual(await page.locator("main").boundingBox(),before,"opening submenu must not move content");
        const popover = await region.boundingBox();
        assert.ok(bounds.x >= 0 && bounds.y >= 0 && bounds.y + bounds.height <= height);
        assert.ok(popover.x >= 0 && popover.x + popover.width <= width);
        assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth),true);
        assert.equal(await region.getByRole("link",{name:"Recebimentos de cartão",exact:true}).isVisible(),true);
        if (process.env.NOVEXA_NAV_SCREENSHOTS) await page.screenshot({path:`node_modules/.vite-layout-tests/navigation-open-${width}.png`});
        await page.mouse.click(width-2,height-2);
        await expect(region).toHaveCount(0);
        await nav.getByRole("button",{name:"Expandir menu",exact:true}).click();
        if (process.env.NOVEXA_NAV_SCREENSHOTS) await page.screenshot({path:`node_modules/.vite-layout-tests/navigation-closed-${width}.png`});
    }

    await page.setViewportSize({width:390,height:844});
    const bottomNav = page.getByRole("navigation",{name:"Atalhos rápidos"});
    await bottomNav.getByRole("button",{name:"Mais",exact:true}).click();
    const mobileNav = page.getByRole("navigation",{name:"Menu principal"});
    const before = await page.locator("main").boundingBox();
    await mobileNav.getByRole("button",{name:"Financeiro",exact:true}).click();
    await expect(mobileNav.getByRole("link",{name:"Recebimentos de cartão",exact:true})).toBeVisible();
    assert.deepEqual(await page.locator("main").boundingBox(),before,"mobile navigation must overlay without moving content");
    await mobileNav.getByRole("link",{name:"Recebimentos de cartão",exact:true}).click();
    await page.waitForURL(`${url}/financeiro/recebiveis`);
    await expect(page.getByRole("navigation",{name:"Menu principal"})).toHaveCount(0);
}));
