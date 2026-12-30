import { expect, test, type Page } from "@playwright/test";
import { homePath, paths } from "../../src/routes/routes";
import { mockApi } from "./support/mockApi";

const credentials = { email: "cliente@teste.com", password: "Teste123" };

function loginForm(page: Page) {
  return {
    email: page.getByLabel("Email", { exact: true }),
    password: page.getByLabel("Senha", { exact: true }),
    submit: page.getByRole("button", { name: "Entrar" }),
    showPassword: page.getByRole("button", { name: "Mostrar senha" }),
    hidePassword: page.getByRole("button", { name: "Ocultar senha" }),
  };
}

test.describe("Login", () => {
  let api: Awaited<ReturnType<typeof mockApi>>;

  test.beforeEach(async ({ page }) => {
    api = await mockApi(page);
  });

  test.afterEach(() => {
    api.expectNoUnexpectedCalls();
  });

  test("campos vazios mostram aviso e não chamam a API", async ({ page }) => {
    await page.goto(paths.login);
    const form = loginForm(page);

    await form.submit.click();

    await expect(
      page.getByText("Por favor, preencha todos os campos obrigatórios.", { exact: true }),
    ).toBeVisible();
    expect(api.callsTo("POST", "/login")).toHaveLength(0);
  });

  test("mostrar e ocultar senha preserva o valor digitado", async ({ page }) => {
    await page.goto(paths.login);
    const form = loginForm(page);

    await form.password.fill(credentials.password);
    await expect(form.password).toHaveAttribute("type", "password");

    await form.showPassword.click();
    await expect(form.password).toHaveAttribute("type", "text");
    await expect(form.hidePassword).toBeVisible();
    await expect(form.password).toHaveValue(credentials.password);

    await form.hidePassword.click();
    await expect(form.password).toHaveAttribute("type", "password");
    await expect(form.showPassword).toBeVisible();
    await expect(form.password).toHaveValue(credentials.password);
  });

  test("credenciais recusadas mantêm o usuário no login", async ({ page }) => {
    api.on("POST", "/login", { status: 401 });
    await page.goto(paths.login);
    const form = loginForm(page);

    await form.email.fill(credentials.email);
    await form.password.fill("SenhaErrada1");
    await form.submit.click();

    await expect(page.getByText("E-mail ou senha inválidos.", { exact: true })).toBeVisible();
    await expect(page).toHaveURL(paths.login);
    await expect(form.submit).toBeEnabled();
  });

  test("cliente entra e vê o painel", async ({ page }) => {
    api.on("POST", "/login", {
      body: { role: "CUSTOMER", name: "Cliente Teste", accessToken: "token-teste" },
    });
    api.on("GET", "/session", { body: { role: "CUSTOMER" } });
    api.on("GET", "/tickets", { body: [] });
    api.on("POST", "/session/activity", { status: 204 });
    await page.goto(paths.login);
    const form = loginForm(page);

    await form.email.fill(credentials.email);
    await form.password.fill(credentials.password);
    await form.submit.click();

    await expect(page).toHaveURL(homePath("CUSTOMER"));
    await expect(page.getByRole("link", { name: "Painel do Cliente" })).toBeVisible();
    await expect(page.getByText("Nenhum chamado encontrado.", { exact: true })).toBeVisible();
    expect(api.callsTo("POST", "/login")[0].postDataJSON()).toEqual(credentials);
  });
});
