# Decisões da suíte de testes

Registro do que foi ajustado na base dos testes de integração e do que ficou de fora de propósito. A pirâmide (domínio puro, Mockito, `standaloneSetup`, `@WebMvcTest`, Testcontainers) permanece como estava.

## 1. Mocks de autenticação só onde o teste os usa

`PasswordVerifier` e `TokenIssuer` estavam em `AbstractIntegrationTest`. Toda classe de integração herdava os dois `@MockitoBean`, inclusive repositório de energia, FAQ e indicadores, que não fazem login.

`@MockitoBean` troca o bean real e entra na chave do contexto Spring. Um mock diferente entre classes recria o contexto. Também escondia, no teste, que o contexto sobe com as implementações reais.

Decisão: a base só sobe o banco.

- `AbstractIntegrationTest` — container, `@ServiceConnection`, segredo JWT de teste.
- `AbstractAuthIntegrationTest` — os dois `@MockitoBean`. Hoje só `LoginServiceIntegrationTest` estende essa classe, porque é o único teste de integração que configura `matches` e `issue`.

`Ecovolt360ApplicationTests` continua com os próprios `@MockitoBean` e com Flyway desligado. Ele não entra nessa hierarquia: é o smoke do contexto contra um Postgres já existente.

## 2. `JdbcEnergyReadingRepositoryIntegrationTest` sem `@Transactional`

A classe cria o projeto no `@BeforeEach` e apaga no `@AfterEach`. Não é um esquecimento.

`saveIgnoringDuplicates` já abre a própria transação (`INSERT ... ON CONFLICT DO NOTHING`). Dois testes provocam erro de constraint e, no mesmo método, voltam a consultar o banco:

- lote inválido não pode deixar leitura nenhuma;
- a chave `(project_id, read_at)` rejeita a segunda inserção.

No PostgreSQL, uma violação de constraint aborta a transação corrente. Se o método de teste estivesse dentro de um `@Transactional` da classe, a consulta seguinte rodaria numa transação já abortada e falharia por causa do teste, não da regra. O cleanup do `@AfterEach` também precisa enxergar o que foi commitado.

Não colocar `@Transactional` nessa classe para "ficar igual às outras".

## 3. UUIDs do seed ficam fixos, com a migration anotada

Vários testes de integração leem linhas criadas pelo Flyway (`V9`, `V11`, `V12`, `V13`, `V14`, `V22`): Ana Souza, Tiago Suporte, chamados `f000`, FAQs, projetos demo. O id está no código do teste.

A alternativa era resolver o id no `@BeforeAll` com `SELECT` por e-mail. Isso só troca o ponto de quebra (o e-mail no lugar do UUID) e espalha SQL de setup em testes que hoje são uma chamada ao serviço. O seed é dado de demonstração estável; o risco real é alguém alterar a migration e o teste falhar com `null` sem dizer qual arquivo mudou.

Decisão: manter os UUIDs e documentar, no javadoc da classe, qual migration os inseriu. Vale para login, cliente, FAQ, mensagens, chamados, indicadores, projetos e sistema solar.

Testes que inserem a própria linha (`JpaUserRepositoryIntegrationTest`, leituras de energia) não ganharam esse comentário.

## 4. Estado de chamado no `TicketServiceTest`

Os cenários de avaliação e de status repetiam `setId`, `setStatus` e `setEvaluated` em sequência. Os helpers `ticketForCustomer` e `ticketWithSupport` continuam criando o chamado aberto. O estado seguinte passou para métodos que devolvem o mesmo objeto:

- `withId`
- `withStatus`
- `markEvaluated` — só a flag, como nos testes de rejeição
- `withEvaluation` — flag, nota e comentário, como no retorno depois de avaliar

`markEvaluated` e `withEvaluation` não foram unificados. O teste que recusa uma segunda avaliação não preenchia nota; preencher mudaria o estado que o serviço enxerga.

## 5. `@DisplayName` não foi adotado

Os métodos já seguem `should...` e descrevem o comportamento. Colocar `@DisplayName` nas 55 classes mudaria o relatório do Surefire sem mudar o que o teste garante. Testes parametrizados ficam um pouco mais legíveis com a anotação; isso não compensou varrer a suíte.

## 6. Postgres `18`, não `latest`

`postgres:latest` no Testcontainers e no `docker-compose.yml` acompanha o major que o Docker Hub apontar no dia do pull. Uma major nova pode mudar função SQL ou o layout do volume sem nenhuma alteração de código.

A tag foi fixada em `postgres:18` nos dois lugares. O compose já montava o volume em `/var/lib/postgresql`, que é o layout dessa linha de imagens, então a tag explícita descreve o banco que o projeto já usava.

Se `docker compose up` reclamar que os arquivos do banco são incompatíveis, o volume `postgres_data` foi criado por outro major. Ajustar a tag de volta não recupera esse volume; é preciso um volume novo.

O container de teste continua único para a suíte: `stop()` é vazio e o Ryuk remove a instância quando a JVM termina. Duas classes com `@MockitoBean` diferente (a base e a de auth) formam dois contextos Spring e reutilizam o mesmo container estático. O Flyway da segunda subida encontra o schema já aplicado.
