# Documentação de Testes — PvgisSeriesProvider

## 1. Informações gerais

- **Classe:** PvgisSeriesProvider
- **Arquivo de implementação:** PvgisSeriesProvider.java
- **Arquivo de testes:** PvgisSeriesProviderTest.java
- **Tipo (seam):** Regra pura
- **Framework de testes:** JUnit 5, Jackson (`ObjectMapper`) e `HttpServer` local
- **Dependências:** Servidor HTTP simulado e o arquivo `src/test/resources/pvgis/seriescalc-sample.json`
- **Responsabilidade:** Montar a chamada ao `seriescalc` (ERA5, ano de referência) com os dados do projeto e ler `outputs.hourly` da resposta.

---

## 2. Objetivo dos testes

Garantir os parâmetros enviados ao PVGIS e a leitura da série, com erro claro para resposta sem série ou fora do formato.

---

## 3. Cenários de testes

#### Teste 01 — shouldCallSeriescalcWithTheProjectParametersAndReturnTheHourlySeries

- **Cenário:** Fixture de 48 horas.
- **Resultado esperado:** 48 horas; `time` e `P` lidos; query com lat, lon, peakpower, loss, angle, aspect, pvcalculation=1, PVGIS-ERA5, startyear=endyear=2023, json.

#### Teste 02 — shouldFailWithClearMessageWhenTheResponseHasNoHourlySeries

- **Cenário:** `{"outputs":{}}`.
- **Resultado esperado:** `PvgisException` "sem série horária válida".

#### Teste 03 — shouldFailWithClearMessageWhenTheResponseIsNotJson

- **Cenário:** Corpo HTML.
- **Resultado esperado:** `PvgisException` "formato inesperado".

---

## 4. Cenários de exceção e casos de borda

Resposta sem `hourly` e resposta que não é JSON.

---

## 5. Dependências e mocks

| Dependência | Tipo | Comportamento simulado |
|---|---|---|
| HttpServer | Servidor local | Devolve o corpo definido no teste e guarda a query recebida |

---

## 6. Cobertura dos requisitos

| Regra de negócio | Teste relacionado | Coberto? |
|---|---|---|
| Parâmetros vêm do projeto e da configuração | Teste 01 | Sim |
| Erro claro em resposta inválida | Testes 02 e 03 | Sim |

---

## 7. Observações

- A fixture é uma **amostra sintética** no formato do seriescalc (2 dias de 2023), não uma captura real. Confirme o formato real no passo manual descrito no README.
- Para executar só esta classe, a partir de `backend/`:

```powershell
.\mvnw.cmd -Dtest=PvgisSeriesProviderTest test
```
