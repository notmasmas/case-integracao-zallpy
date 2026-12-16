# Documentação de Testes — EnergyConfiguration

## 1. Informações gerais

- **Classe:** EnergyConfiguration
- **Arquivo de implementação:** EnergyConfiguration.java e PvgisProperties.java
- **Arquivo de testes:** EnergyConfigurationIntegrationTest.java
- **Tipo (seam):** Persistência
- **Framework de testes:** JUnit 5, `@SpringBootTest`
- **Dependências:** PostgreSQL para subir o contexto, como nos demais testes de contexto
- **Responsabilidade:** Ligar a integração com o PVGIS e ler as propriedades `app.pvgis.*`.

---

## 2. Objetivo dos testes

Garantir que os parâmetros vêm de configuração e que o runner de importação não existe fora do perfil `demo`.

---

## 3. Cenários de testes

#### Teste 01 — shouldLoadThePvgisSettingsFromTheConfiguration

- **Cenário:** Propriedades padrão.
- **Resultado esperado:** URL v5_3, ano 2023, anos 2026/2027, 4 tentativas, esperas e tempos limite.

#### Teste 02 — shouldNotRegisterTheImportRunnerOutsideTheDemoProfile

- **Cenário:** Perfil padrão.
- **Resultado esperado:** Nenhum bean `PvgisImportRunner`.

---

## 4. Cenários de exceção e casos de borda

Contexto sem o perfil demo.

---

## 5. Dependências e mocks

| Dependência | Tipo | Comportamento simulado |
|---|---|---|
| PvgisProperties / PvgisImportService | Autowired real | Beans do contexto, sem substituição de ports de auth |

---

## 6. Cobertura dos requisitos

| Regra de negócio | Teste relacionado | Coberto? |
|---|---|---|
| Parâmetros vêm de configuração | Teste 01 | Sim |
| Sem importação fora do perfil demo | Teste 02 | Sim |

---

## 7. Observações

- Se você definir variáveis `PVGIS_*` no ambiente, o teste 01 reflete esses valores.
- Para executar só esta classe, a partir de `backend/`:

```powershell
.\mvnw.cmd -Dtest=EnergyConfigurationIntegrationTest test
```
