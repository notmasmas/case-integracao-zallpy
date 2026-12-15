# Documentação de Testes — JdbcSolarSystemRepository

## 1. Informações gerais

- **Classe:** JdbcSolarSystemRepository
- **Arquivo de implementação:** JdbcSolarSystemRepository.java
- **Arquivo de testes:** JdbcSolarSystemRepositoryIntegrationTest.java
- **Tipo (seam):** Persistência
- **Framework de testes:** JUnit 5, `@SpringBootTest`, PostgreSQL real
- **Dependências:** Banco migrado até a V22 (projetos de demonstração do SCRUM-182)
- **Responsabilidade:** Ler localização e dados do sistema fotovoltaico de um projeto, só quando estão completos.

---

## 2. Objetivo dos testes

Provar que os projetos de demonstração existem, estão vinculados ao cliente de teste e têm os valores do card.

---

## 3. Cenários de testes

#### Teste 01 — shouldHaveTheFourDemoProjectsLinkedToTheTestCustomer

- **Cenário:** Cliente `3333...`.
- **Resultado esperado:** 4 projetos `Demo%`.

#### Teste 02 — shouldFindTheSolarSystemOfEachDemoProject

- **Cenário:** Os 4 projetos.
- **Resultado esperado:** Valores de latitude, longitude, kWp, inclinação, azimute e perdas conforme o card.

#### Teste 03 — shouldReturnEmptyForProjectsWithoutSolarDataOrThatDoNotExist

- **Cenário:** Projeto da V9 e UUID aleatório.
- **Resultado esperado:** Vazio nos dois casos.

---

## 4. Cenários de exceção e casos de borda

Projeto antigo sem dados solares e projeto inexistente.

---

## 5. Dependências e mocks

| Dependência | Tipo | Comportamento simulado |
|---|---|---|
| SolarSystemRepository | Autowired real | Adaptador JDBC |
| PasswordVerifier / TokenIssuer | MockitoBean | Contexto Spring, não exercitados |

---

## 6. Cobertura dos requisitos

| Regra de negócio | Teste relacionado | Coberto? |
|---|---|---|
| Projetos-demo vinculados a um cliente de teste | Teste 01 | Sim |
| Parâmetros do PVGIS vêm do banco | Teste 02 | Sim |

---

## 7. Observações

- Falha se a V22 não foi aplicada: suba o backend uma vez antes.
- Para executar só esta classe, a partir de `backend/`:

```powershell
.\mvnw.cmd -Dtest=JdbcSolarSystemRepositoryIntegrationTest test
```
