# Testes E2E com Playwright

Os testes abrem o frontend em um Chromium real e simulam todas as respostas da API. O backend pode ficar desligado: eles verificam o comportamento da interface, não a autenticação no servidor.

## Como rodar

Na pasta `frontend/`:

```bash
npx playwright install chromium          # só na primeira vez
npm run test:e2e                         # todos os testes, sem abrir janela
npm run test:e2e:ui                      # modo UI: lista, timeline e Pick locator
npx playwright test -g "credenciais"     # só os testes cujo nome contém o texto
npx playwright test tests/e2e/login.spec.ts:58   # só o teste daquela linha
npx playwright test -g "credenciais" --debug     # passo a passo no Inspector
npx playwright show-report               # relatório HTML da última execução
```

O Playwright sobe o Vite sozinho na porta 5199, com `VITE_API_URL` apontando para `http://127.0.0.1:5198`, onde não há servidor (veja `playwright.config.ts`). Não é preciso rodar `npm run dev` antes.

## Como encontrar um elemento

Escolha o localizador pelo que o usuário enxerga, não pelo HTML:

1. Rode `npm run test:e2e:ui`, abra um teste e clique em **Pick locator** (ícone de alvo). Passe o mouse sobre o elemento na tela: o Playwright sugere o localizador.
2. Compare com o JSX. Em `LoginPageForm.tsx`, o `Field.Label` "Senha" do Chakra é ligado ao `Input` por `htmlFor`/`id`, por isso `getByLabel("Senha")` funciona.
3. Confira que o localizador encontra **um único** elemento. Se encontrar vários, refine pelo papel ou pelo nome, nunca por índice.

Ordem de preferência:

| Elemento | Localizador | Ação |
| --- | --- | --- |
| Campo com rótulo | `page.getByLabel("Senha", { exact: true })` | `fill()` |
| Botão, link, diálogo | `page.getByRole("button", { name: "Entrar" })` | `click()` |
| Mensagem na tela | `page.getByText("E-mail ou senha inválidos.", { exact: true })` | `expect(...).toBeVisible()` |

- Um campo de senha não tem o papel `textbox`, por isso `getByRole("textbox", { name: "Senha" })` não o encontra. Use `getByLabel`.
- O botão de olho só tem ícone; o nome acessível vem do `aria-label` ("Mostrar senha" / "Ocultar senha") e muda ao clicar.
- O título "Login" é um `<p>`, não um heading: `getByRole("heading")` não o encontra.
- Evite classes do Chakra (`.css-1abc`), classes BEM, XPath, `nth()` e `waitForTimeout`. Os `expect` do Playwright já esperam o elemento aparecer.

## Como a API é simulada

`support/mockApi.ts` intercepta tudo que vai para a origem da API:

```ts
const api = await mockApi(page);          // no beforeEach
api.on("POST", "/login", { status: 401 }); // antes de page.goto
api.callsTo("POST", "/login");            // requisições feitas
api.expectNoUnexpectedCalls();            // no afterEach
```

Uma chamada sem `on()` correspondente recebe 501 e reprova o teste, com o método e o caminho na mensagem. Assim nenhum teste depende do backend por acidente.

## Cenários do login (`login.spec.ts`)

1. **Campos vazios:** aviso "Por favor, preencha todos os campos obrigatórios." e nenhum `POST /login`.
2. **Mostrar e ocultar senha:** o `type` alterna entre `password` e `text`, o nome do botão muda e o valor digitado se mantém.
3. **Credenciais recusadas:** com 401, aparece "E-mail ou senha inválidos." e a URL continua em `/login`. O título "Login inválido" também aparece no cenário 1, por isso o teste verifica a descrição.
4. **Sucesso como cliente:** simula `POST /login`, `GET /session`, `GET /tickets` e `POST /session/activity`, e confirma `/cliente`, o link "Painel do Cliente" e "Nenhum chamado encontrado.".

## Quando um teste falha

- A saída mostra o localizador e o que foi encontrado. Rode só esse teste com `--debug` para pausar em cada passo.
- O trace é guardado em `test-results/` para testes que falham. Abra com `npx playwright show-trace test-results/<pasta>/trace.zip` e veja o DOM, a rede e o console de cada passo.
- "chamadas à API sem simulação" lista o que faltou registrar com `api.on()`.

## Prompt recomendado para novas telas

> Atue como meu tutor de Playwright com TypeScript no @frontend. Leia @frontend/AGENTS.md e @frontend/tests/e2e/README.md e analise [tela] para testar [comportamento]. Antes de escrever código, mostre como identificar no navegador o papel, o nome acessível ou o rótulo de cada elemento. Explique a escolha do localizador e proponha um exercício para eu tentar. Aguarde minha resposta. Depois, escreva um teste independente com dados fictícios, API simulada com `mockApi` e verificações do resultado visível. Use as rotas do projeto, evite seletores por estilo e esperas fixas. Mostre como executar só esse teste e investigar uma falha no Inspector.

## Exercícios

1. **Cadastro em duas etapas** (`/cadastro`): adapte o prompt para testar que o "→" não avança com o passo 1 inválido e que as mensagens de `validationMessages` aparecem no blur. Simule a consulta ao ViaCEP com `page.route` na URL externa.
2. **Diálogo de chamados** (`/cliente/chamados`): abra um chamado e use `getByRole("dialog")` para verificar que ele fecha com Esc. Para entrar já logado, grave a sessão com `page.addInitScript` em `sessionStorage` (chave `ecovolt.session`) e simule `GET /session`.
