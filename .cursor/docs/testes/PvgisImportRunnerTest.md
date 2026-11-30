# Documentação de Testes — PvgisImportRunner

## 1. Informações gerais

- **Classe:** PvgisImportRunner
- **Arquivo de implementação:** PvgisImportRunner.java
- **Arquivo de testes:** PvgisImportRunnerTest.java
- **Tipo (seam):** Regra pura
- **Framework de testes:** JUnit 5 (instância direta, `exitAfterRun=false`)
- **Dependências:** PvgisImportService real com provider em lambda e repositório em memória
- **Responsabilidade:** Disparar a importação sob demanda: projetos da lista que ainda não têm leituras, ou um projeto indicado por parâmetro.

---

## 2. Objetivo dos testes

Garantir quais projetos são importados (o recém-instalado nunca), que a importação desligada não faz nada e que o runner só existe no perfil `demo`.

---

## 3. Cenários de testes

#### Teste 01 — shouldImportOnlyTheConfiguredDemoProjects

- **Cenário:** Lista com os 3 projetos-demo.
- **Resultado esperado:** Os 3 têm leituras; o recém-instalado não.

#### Teste 02 — shouldDoNothingWhenImportIsDisabled

- **Cenário:** enabled=false.
- **Resultado esperado:** Nenhuma chamada ao PVGIS e nenhuma leitura.

#### Teste 03 — shouldSkipProjectsThatAlreadyHaveReadings

- **Cenário:** Roda duas vezes.
- **Resultado esperado:** Segunda rodada não chama o PVGIS nem duplica.

#### Teste 04 — shouldImportTheGivenProjectEvenWhenItAlreadyHasReadings

- **Cenário:** project-id de um projeto já importado.
- **Resultado esperado:** Projeto buscado de novo, total de leituras estável.

#### Teste 05 — shouldOnlyExistInDemoProfile

- **Cenário:** Anotação `@Profile`.
- **Resultado esperado:** Somente `demo`.

---

## 4. Cenários de exceção e casos de borda

Importação desligada e reexecução.

---

## 5. Dependências e mocks

| Dependência | Tipo | Comportamento simulado |
|---|---|---|
| PvgisImportService | Real | Provider e repositório simulados |
| ConfigurableApplicationContext | `null` | Só é usado com `exitAfterRun=true` |

---

## 6. Cobertura dos requisitos

| Regra de negócio | Teste relacionado | Coberto? |
|---|---|---|
| Recém-instalado sem leituras | Teste 01 | Sim |
| Sem endpoint, só por comando e perfil demo | Testes 02 e 05 | Sim |
| Reexecutar não duplica | Teste 03 | Sim |

---

## 7. Observações

- O encerramento do processo (`exit-after-run`) não é exercitado em teste automático.
- Para executar só esta classe, a partir de `backend/`:

```powershell
.\mvnw.cmd -Dtest=PvgisImportRunnerTest test
```
