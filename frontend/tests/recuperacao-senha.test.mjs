import { test } from "node:test";
import assert from "node:assert/strict";
import { createServer } from "vite";
import { chromium } from "@playwright/test";
import { readFileSync, openSync, closeSync } from "node:fs";
import { spawn } from "node:child_process";
import net from "node:net";
import path from "node:path";

async function portaDisponivel() {
    const servidor = net.createServer();
    await new Promise((resolve, reject) => servidor.once("error", reject).listen(0, "127.0.0.1", resolve));
    const porta = servidor.address().port;
    await new Promise((resolve, reject) => servidor.close(erro => erro ? reject(erro) : resolve()));
    return porta;
}

test("política nova usa caracteres Unicode e limite real de bytes sem alterar a senha", async () => {
    const vite = await createServer({ server: { middlewareMode: true }, appType: "custom" });
    try {
        const { novaSenhaValida } = await vite.ssrLoadModule("/src/utils/politicaSenha.ts");
        assert.equal(novaSenhaValida("a".repeat(14)), false);
        assert.equal(novaSenhaValida("a".repeat(15)), true);
        assert.equal(novaSenhaValida("a".repeat(72)), true);
        assert.equal(novaSenhaValida("a".repeat(73)), false);
        assert.equal(novaSenhaValida("😀".repeat(15)), true);
        assert.equal(novaSenhaValida("😀".repeat(19)), false);
    } finally { await vite.close(); }
});

test("navegador → HTTP real → PostgreSQL → caixa local → redefinição → login", { skip: !process.env.RECOVERY_E2E_FIXTURE, timeout: 90000 }, async () => {
    const root = path.resolve("..");
    const fixture = JSON.parse(readFileSync(process.env.RECOVERY_E2E_FIXTURE, "utf8"));
    assert.match(fixture.schema, /^recovery_[a-f0-9]+$/);
    const arquivoLog = path.join(root, ".local-recovery-test/browser-backend.log");
    const log = openSync(arquivoLog, "w");
    const chave = "synthetic-browser-mailbox-key-only-for-tests";
    const apiPort = await portaDisponivel();
    const vitePort = await portaDisponivel();
    const mailboxPort = await portaDisponivel();
    const backend = spawn("java", ["-jar", path.join(root, "backend/novexa-api/target/novexa-api-0.0.1-SNAPSHOT.jar"),
        "--spring.profiles.active=local", "--spring.config.import=", `--server.port=${apiPort}`,
        `--spring.datasource.url=jdbc:postgresql://127.0.0.1:55439/recovery_lab?currentSchema=${fixture.schema}`,
        "--spring.datasource.username=recovery_test", "--spring.datasource.password=",
        `--spring.flyway.default-schema=${fixture.schema}`, `--spring.flyway.schemas=${fixture.schema}`,
        "--novexa.jwt.secret=012345678901234567890123456789012345", "--novexa.jwt.expiration-ms=60000",
        "--novexa.recuperacao.habilitada=true", `--novexa.recuperacao.caixa-chave=${chave}`,
        `--novexa.recuperacao.caixa-porta=${mailboxPort}`, `--novexa.recuperacao.url-local=http://127.0.0.1:${vitePort}/redefinir-senha`,
        `--novexa.cors.allowed-origins=http://127.0.0.1:${vitePort}`, "--spring.jpa.show-sql=false"], { stdio: ["ignore", log, log], windowsHide: true });
    let vite, browser;
    try {
        for (let i = 0; i < 160; i++) {
            assert.equal(backend.exitCode, null, "Backend sintético encerrou; consulte browser-backend.log");
            if (readFileSync(arquivoLog, "utf8").includes(`Tomcat started on port ${apiPort}`)) break;
            await new Promise(r => setTimeout(r, 250));
        }
        assert.ok(readFileSync(arquivoLog, "utf8").includes(`Tomcat started on port ${apiPort}`));
        assert.equal((await (await fetch(`http://127.0.0.1:${apiPort}/auth/recuperacao/disponibilidade`)).json()).habilitada, true);
        const componente = `import React from 'react';import {createRoot} from 'react-dom/client';
import {BrowserRouter,Routes,Route} from 'react-router-dom';import {ThemeProvider,CssBaseline} from '@mui/material';
import theme from '/src/theme/theme.ts';import Recuperacao from '/src/pages/Login/RecuperacaoSenha.tsx';import Login from '/src/pages/Login/Login.tsx';
const routes=React.createElement(Routes,null,
React.createElement(Route,{path:'/recuperar-senha',element:React.createElement(Recuperacao)}),React.createElement(Route,{path:'/redefinir-senha',element:React.createElement(Recuperacao)}),React.createElement(Route,{path:'/login',element:React.createElement(Login)}),React.createElement(Route,{path:'/dashboard',element:React.createElement('h1',null,'Sessão autenticada')}));
createRoot(document.getElementById('root')).render(React.createElement(ThemeProvider,{theme},React.createElement(CssBaseline),React.createElement(BrowserRouter,null,routes)));`;
        vite = await createServer({ appType: "custom", server: { host: "127.0.0.1", port: vitePort, strictPort: true, hmr: false },
            define: { "import.meta.env.VITE_API_URL": JSON.stringify(`http://127.0.0.1:${apiPort}`) },
            plugins: [{ name: "recovery-e2e-fixture", resolveId(id) { if (id === "/recovery-fixture.js") return "\0recovery-fixture"; },
                load(id) { if (id === "\0recovery-fixture") return componente; },
                configureServer(server) { server.middlewares.use(async (req, res, next) => {
                    if (!["/recuperar-senha", "/redefinir-senha", "/login", "/dashboard"].includes(req.url?.split("?")[0])) return next();
                    res.setHeader("Content-Type", "text/html");res.end(await server.transformIndexHtml(req.url, '<div id="root"></div><script type="module" src="/recovery-fixture.js"></script>'));
                }); } }] });
        await vite.listen(); browser = await chromium.launch({ headless: true });
        const page = await browser.newPage({ viewport: { width: 1366, height: 768 } });
        page.setDefaultTimeout(10000);
        const erros = []; page.on("pageerror", e => erros.push(e.message));
        const chamadas = []; page.on("request", r => { if (r.url().includes("/auth/recuperacao")) chamadas.push(r); });
        await page.addInitScript(() => localStorage.setItem("novexa-auth", JSON.stringify({ token: "jwt-antigo", perfil: "ADMIN" })));
        await page.goto(`http://127.0.0.1:${vitePort}/recuperar-senha`);
        await page.getByLabel(/^CPF/).fill(fixture.cpf);
        await page.getByLabel("E-mail cadastrado").fill(fixture.email);
        await page.getByRole("button", { name: "Enviar instruções" }).click();
        await page.getByRole("alert").filter({ hasText: "Se os dados corresponderem" }).waitFor();
        let mensagem;
        for (let i = 0; i < 80; i++) {
            const resposta = await fetch(`http://127.0.0.1:${mailboxPort}/mensagens`, { headers: { "X-Local-Mailbox-Key": chave } });
            mensagem = (await resposta.json()).find(m => m.destinatario === fixture.email);
            if (mensagem) break;
            await new Promise(r => setTimeout(r, 50));
        }
        assert.ok(mensagem, "Entrega simulada após commit não encontrada");
        await page.setViewportSize({ width: 390, height: 844 });
        await page.goto(mensagem.link);
        await page.getByRole("heading", { name: "Definir nova senha" }).waitFor();
        assert.equal(new URL(page.url()).hash, "");
        await page.getByLabel(/^Nova senha/).fill("Minha senha segura 123!");
        await page.getByLabel("Confirmar nova senha").fill("Minha senha segura 123!");
        let falhar = true;
        await page.route("**/auth/recuperacao/confirmar", async route => {
            if (falhar) { falhar = false; await route.fulfill({ status: 503, headers: { "access-control-allow-origin": `http://127.0.0.1:${vitePort}` }, body: "Falha sintética" }); }
            else await route.continue();
        });
        await page.getByRole("button", { name: "Redefinir senha", exact: true }).click();
        await page.getByRole("alert").filter({ hasText: "seus dados foram preservados" }).waitFor();
        assert.equal(await page.getByLabel(/^Nova senha/).inputValue(), "Minha senha segura 123!");
        await page.getByRole("button", { name: "Redefinir senha", exact: true }).click();
        await page.getByRole("alert").filter({ hasText: "Senha redefinida" }).waitFor();
        assert.ok(chamadas.every(r => !r.headers().authorization));
        assert.equal(await page.evaluate(() => document.documentElement.scrollWidth > innerWidth), false);
        assert.equal(await page.evaluate(() => Object.values(localStorage).some(v => v.includes("#token="))), false);
        await page.getByRole("link", { name: "Voltar ao login" }).click();
        await page.getByLabel("CPF", { exact: true }).fill(fixture.cpf);
        await page.getByLabel("Senha", { exact: true }).fill("Minha senha segura 123!");
        await page.getByRole("button", { name: "Acessar" }).click();
        await page.getByRole("heading", { name: "Sessão autenticada" }).waitFor();
        assert.deepEqual(erros, []);
    } finally {
        if (browser) await browser.close(); if (vite) await vite.close();
        backend.kill(); await new Promise(resolve => { if (backend.exitCode !== null) resolve(); else backend.once("exit", resolve); });closeSync(log);
    }
});
