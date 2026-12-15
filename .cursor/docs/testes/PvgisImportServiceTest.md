# Documentação de Testes — PvgisImportService

## 1. Informações gerais

- **Classe:** PvgisImportService
- **Arquivo de implementação:** PvgisImportService.java
- **Arquivo de testes:** PvgisImportServiceTest.java
- **Tipo (seam):** Regra pura
- **Framework de testes:** JUnit 5 (sem Mockito: ports implementados por lambdas e pelo `InMemoryEnergyReadings` de `EnergyFixtures`)
- **Dependências:** GenerationSeriesProvider, SolarSystemRepository, EnergyReadingRepository
- **Responsabilidade:** Importar a série horária do PVGIS de um projeto: converter W em kW e kWh, deslocar o ano de referência para os anos de destino e gravar sem duplicar e sem deixar leitura parcial.

---

## 2. Objetivo dos testes

Proteger as regras do card SCRUM-182: conversão de energia, mês/dia/hora mantidos no ano de destino, idempotência, falha do PVGIS sem gravação e continuidade entre projetos.

---

## 3. Cenários de testes

#### Teste 01 — shouldImportHourlyReadingsForEveryTargetYear

- **Cenário:** Série de 3 horas e anos 2026/2027.
- **Resultado esperado:** 6 leituras gravadas.

#### Teste 02 — shouldConvertWattsToKilowattsAndKilowattHours

- **Cenário:** P = 2.500 W em 12h.
- **Resultado esperado:** power_kw = 2,5 e energy_kwh = 2,5.

#### Teste 03 — shouldKeepZeroGenerationAtNight

- **Cenário:** P = 0 à 00h.
- **Resultado esperado:** Leitura com 0 kW e 0 kWh.

#### Teste 04 — shouldKeepMonthDayAndHourWhenMovingToTargetYears

- **Cenário:** Anos 2026 e 2027; horários `:0010` e `:2310`.
- **Resultado esperado:** Início da hora, UTC, mesmo mês/dia/hora; 31/dez continua no ano de destino.

#### Teste 05 — shouldSkipFebruary29WhenTargetYearIsNotLeap

- **Cenário:** Série com 29/fev, anos 2026 e 2028.
- **Resultado esperado:** Só 2028 recebe a leitura.

#### Teste 06 — shouldNotDuplicateReadingsWhenImportingAgain

- **Cenário:** Importa, repete e repete forçando.
- **Resultado esperado:** 0 leituras novas; só 1 chamada ao PVGIS na repetição normal; total estável.

#### Teste 07 — shouldAddOnlyTheMissingYearWhenTargetYearsGrow

- **Cenário:** Importa 2026 e depois 2026+2027.
- **Resultado esperado:** Só as 3 leituras de 2027 são novas.

#### Teste 08 — shouldSaveNothingWhenPvgisFails

- **Cenário:** Provider lança PvgisException.
- **Resultado esperado:** Exceção com mensagem clara e nenhuma leitura.

#### Teste 09 — shouldRejectProjectThatDoesNotExistOrHasNoSolarData

- **Cenário:** UUID desconhecido.
- **Resultado esperado:** IllegalArgumentException; PVGIS não é chamado.

#### Teste 10 — shouldKeepImportingOtherProjectsWhenOneFails

- **Cenário:** Projeto de 8 kWp falha, os outros não.
- **Resultado esperado:** Mapa de falhas só com o projeto que falhou; os demais gravados.

---

## 4. Cenários de exceção e casos de borda

29/fev, projeto inexistente, falha do PVGIS e falha parcial entre projetos.

---

## 5. Dependências e mocks

| Dependência | Tipo | Comportamento simulado |
|---|---|---|
| GenerationSeriesProvider | Lambda | Devolve a série fixa ou lança `PvgisException` |
| SolarSystemRepository | `EnergyFixtures.demoProjects()` | Quatro projetos-demo (5, 8, 10 e 5 kWp) |
| EnergyReadingRepository | `InMemoryEnergyReadings` | Mesma regra do banco: chave (projeto, hora), duplicadas ignoradas |

---

## 6. Cobertura dos requisitos

| Regra de negócio | Teste relacionado | Coberto? |
|---|---|---|
| Energia = potência ÷ 1.000 por 1 hora | Teste 02 | Sim |
| Geração zero à noite preservada | Teste 03 | Sim |
| Mês/dia/hora mantidos nos anos de destino | Testes 04 e 05 | Sim |
| Reexecutar não duplica | Testes 06 e 07 | Sim |
| Falha não deixa leitura parcial | Teste 08 | Sim |
| Persistência real (SQL) | JdbcEnergyReadingRepositoryIntegrationTest | Outra classe |

---

## 7. Observações

- Teste unitário, sem rede e sem banco.
- Para executar só esta classe, a partir de `backend/`:

```powershell
.\mvnw.cmd -Dtest=PvgisImportServiceTest test
```
