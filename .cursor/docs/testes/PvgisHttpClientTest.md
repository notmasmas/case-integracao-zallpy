# Documentação de Testes — PvgisHttpClient

## 1. Informações gerais

- **Classe:** PvgisHttpClient
- **Arquivo de implementação:** PvgisHttpClient.java
- **Arquivo de testes:** PvgisHttpClientTest.java
- **Tipo (seam):** Regra pura
- **Framework de testes:** JUnit 5 e `com.sun.net.httpserver.HttpServer` (servidor HTTP local, sem internet)
- **Dependências:** Servidor HTTP simulado; a espera entre tentativas é capturada, sem dormir de verdade
- **Responsabilidade:** Chamar o PVGIS com tempo limite e nova tentativa em limite de uso (429), indisponibilidade (5xx, inclui 529) e falha de rede.

---

## 2. Objetivo dos testes

Garantir o comportamento de retry do card: espera crescente, poucas tentativas e mensagem clara na falha definitiva, sem repetir erros do cliente.

---

## 3. Cenários de testes

#### Teste 01 — shouldReturnTheBodyWhenTheFirstAttemptSucceeds

- **Cenário:** Servidor responde 200.
- **Resultado esperado:** Corpo devolvido, 1 requisição, nenhuma espera.

#### Teste 02 — shouldRetryAfterRateLimitAndThenSucceed

- **Cenário:** 429 e depois 200.
- **Resultado esperado:** 2 requisições, espera de 100 ms, corpo devolvido.

#### Teste 03 — shouldWaitLongerBetweenAttemptsWhenServiceIsOverloaded

- **Cenário:** 529, 529 e 200.
- **Resultado esperado:** 3 requisições, esperas de 100 ms e 200 ms.

#### Teste 04 — shouldFailWithClearMessageAfterAllAttempts

- **Cenário:** 503 sempre, 3 tentativas.
- **Resultado esperado:** `PvgisException` "PVGIS indisponível após 3 tentativa(s)" com o HTTP 503.

#### Teste 05 — shouldNotRetryWhenPvgisRejectsTheRequest

- **Cenário:** 400.
- **Resultado esperado:** Falha na hora, 1 requisição, mensagem com o HTTP 400.

#### Teste 06 — shouldRetryAndFailWhenTheServiceIsUnreachable

- **Cenário:** Porta fechada, 2 tentativas.
- **Resultado esperado:** Falha após 2 tentativas, 1 espera.

#### Teste 07 — shouldGiveUpWhenTheResponseTakesLongerThanTheTimeout

- **Cenário:** Resposta em 600 ms com limite de 150 ms.
- **Resultado esperado:** Tempo limite tratado como falha e repetido; falha após 2 tentativas.

---

## 4. Cenários de exceção e casos de borda

Erro 4xx sem retry, servidor inacessível e tempo limite.

---

## 5. Dependências e mocks

| Dependência | Tipo | Comportamento simulado |
|---|---|---|
| HttpServer | Servidor local em porta livre | Respostas roteirizadas por fila de status |
| Espera (`LongConsumer`) | Lista em memória | Registra a espera pedida sem bloquear o teste |

---

## 6. Cobertura dos requisitos

| Regra de negócio | Teste relacionado | Coberto? |
|---|---|---|
| Nova tentativa em 429 e 529 | Testes 02 e 03 | Sim |
| Espera crescente | Teste 03 | Sim |
| Falha definitiva com mensagem clara | Testes 04, 06 e 07 | Sim |
| Tempo limite | Teste 07 | Sim |

---

## 7. Observações

- O teste de tempo limite leva cerca de 1 s.
- Para executar só esta classe, a partir de `backend/`:

```powershell
.\mvnw.cmd -Dtest=PvgisHttpClientTest test
```
