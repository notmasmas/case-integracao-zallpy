# Documentação de Testes — JdbcEnergyReadingRepository

## 1. Informações gerais

- **Classe:** JdbcEnergyReadingRepository
- **Arquivo de implementação:** JdbcEnergyReadingRepository.java
- **Arquivo de testes:** JdbcEnergyReadingRepositoryIntegrationTest.java
- **Tipo (seam):** Persistência
- **Framework de testes:** JUnit 5, `@SpringBootTest`, PostgreSQL real
- **Dependências:** Banco migrado até a V21 (ao menos), `JdbcTemplate`
- **Responsabilidade:** Gravar leituras horárias com `ON CONFLICT DO NOTHING`, em uma transação por chamada, e informar se o projeto já tem leituras.

---

## 2. Objetivo dos testes

Provar no banco a chave única, a idempotência e o tudo ou nada.

---

## 3. Cenários de testes

#### Teste 01 — shouldSaveReadingsAndReturnHowManyAreNew

- **Cenário:** 3 leituras novas.
- **Resultado esperado:** Retorna 3; existsByProjectId verdadeiro.

#### Teste 02 — shouldNotDuplicateReadingsThatAlreadyExist

- **Cenário:** Repete as mesmas e depois 1 nova.
- **Resultado esperado:** 0 e depois 1; total 3.

#### Teste 03 — shouldSaveNothingWhenAnyReadingIsInvalid

- **Cenário:** Última leitura com potência negativa.
- **Resultado esperado:** `DataAccessException` e nenhuma leitura do projeto.

#### Teste 04 — shouldRejectTwoReadingsForTheSameProjectAndInstant

- **Cenário:** INSERT simples duplicado.
- **Resultado esperado:** `DuplicateKeyException`.

#### Teste 05 — shouldHaveNoReadingsForProjectsThatWereNeverImported

- **Cenário:** Projeto novo e o recém-instalado do seed.
- **Resultado esperado:** Sem leituras.

---

## 4. Cenários de exceção e casos de borda

Leitura inválida no meio do lote e duplicidade.

---

## 5. Dependências e mocks

| Dependência | Tipo | Comportamento simulado |
|---|---|---|
| EnergyReadingRepository | Autowired real | Adaptador JDBC |
| JdbcTemplate | Autowired real | Cria e limpa o projeto de teste |

---

## 6. Cobertura dos requisitos

| Regra de negócio | Teste relacionado | Coberto? |
|---|---|---|
| Chave única por projeto e instante | Teste 04 | Sim |
| Reexecutar não duplica | Teste 02 | Sim |
| Sem leituras parciais | Teste 03 | Sim |
| Recém-instalado sem leituras | Teste 05 | Sim |

---

## 7. Observações

- Cada teste cria o próprio projeto e limpa os dados no fim.
- A classe não usa `@Transactional`: depois de uma violação de constraint o PostgreSQL aborta a transação, e o teste ainda consulta o banco no mesmo método.
- Para executar só esta classe, a partir de `backend/`:

```powershell
.\mvnw.cmd -Dtest=JdbcEnergyReadingRepositoryIntegrationTest test
```
