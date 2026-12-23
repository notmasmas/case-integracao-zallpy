
![Logo](https://i.imgur.com/3Clvm1D.png$0)


# EcoVolt360 | Portal do Cliente

Este repositório refere-se ao desenvolvimento do **Portal do Cliente** para o projeto EcoVolt360.








## Conteúdos

 - [Visão de Projeto](#visao-de-projeto)
 - [Escolha de fatia](#escolha-de-fatia)
 - [Tech Stack](#tech-stack)
 - [Instalação](#instalação)
 - [Leituras simuladas de geração (PVGIS)](#leituras-simuladas-de-geração-pvgis)
 - [Iniciar uma tarefa](#iniciar-uma-tarefa)
 - [Equipe](#equipe)



 


## Visão de Projeto

- **O que resolve?** o Portal do Cliente resolve um grande problema da EcoVolt atualmente: a descentralização de canais de comunicação e suporte, que afeta a eficiência de equipes diretamente em contato com o cliente e causa frustração do consumidor. 

  Além disso, o desenvolvimento do portal soluciona a falta de conhecimento de dados que afetam a tomada de decisões da EcoVolt

- **Por quê?** Este módulo resolve os problemas de canais e suporte porque centraliza a comunicação empresa-cliente e informações úteis em um só lugar de fácil acesso ao consumidor, tornando o processo desde o pré ao pós-venda mais transparente e diminuindo a necessidade de contato ao suporte para informações que estão disponíveis de imediato.

  A coleta de dados no portal permite que a empresa faça decisões baseadas em valores reais e consolide dados em informações que orientam o negócio.

- **Como?** Implementando o módulo de Painel do Cliente com visualização da instalação, status do projeto e homologação, monitoramento do sistema (energia gerada, saúde da bateria) e abertura, acompanhamento e histórico de chamados.

  A utilização destas funcionalidades gerarão dados que podem ser coletados e analisados posteriormente.

## Escolha de fatia

- Durante a análise inicial, identificamos que etapas como o **funil comercial**, a **padronização de orçamentos** e o **agendamento das instalações** podem ser significativamente aprimoradas por meio da revisão e otimização dos processos internos da empresa, reduzindo retrabalho, conflitos de agenda e inconsistências operacionais.
- Portanto, optamos por priorizar a fatia referente ao Portal do Cliente, pois entendemos que ela oferece maior potencial de geração de valor e disponibiliza dados estratégicos que não podem ser obtidos apenas com a melhoria dos processos internos.

## Tech Stack

**Client:** React + TypeScript

**Servidor:** Java/Spring Boot


## Instalação e execução

#### Frontend
```bash
  cd frontend
  npm install
  npm run dev
```

#### Banco de dados
```bash
  docker compose up
```

#### Backend
```bash
  cd backend
  ./mvnw spring-boot:run
```

## Leituras simuladas de geração (PVGIS)

Enquanto não há integração com os inversores, a geração dos projetos de demonstração é simulada pelo [PVGIS](https://joint-research-centre.ec.europa.eu/photovoltaic-geographical-information-system-pvgis_en), serviço gratuito da Comissão Europeia, sem cadastro e sem chave. Ao reutilizar os dados, cite a fonte: **PVGIS, Comissão Europeia (JRC)**. A importação grava a série horária no PostgreSQL (`energy_readings`) e a API de indicadores lê só do banco.

A importação roda sob demanda, por linha de comando, e **não tem endpoint HTTP**. Ela só existe no perfil `demo` e só roda com `app.pvgis-import.enabled=true`.

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo -Dspring-boot.run.arguments=--app.pvgis-import.enabled=true
```

No Windows (PowerShell), use `.\mvnw.cmd` e aspas em cada `-D`. No IntelliJ, copie a configuração do `Ecovolt360Application`, marque o perfil `demo` e passe `--app.pvgis-import.enabled=true` nos argumentos do programa.

- **Pré-requisitos:** banco migrado (V20 a V22, aplicadas ao subir o backend) e saída de rede para `re.jrc.ec.europa.eu`.
- **O que importa:** os projetos de `app.pvgis-import.project-ids` (os 3 projetos de demonstração) que ainda não têm leituras. O "Projeto recém-instalado" fica fora de propósito, para testar o estado "sem dados".
- **Reexecutar não duplica:** projetos já importados são ignorados. Para completar um projeto (por exemplo, incluir um ano novo em `PVGIS_TARGET_YEARS`), passe `--app.pvgis-import.project-id=<uuid>`: ele é importado de novo e só as leituras que faltam são gravadas.
- **Falhas:** se o PVGIS recusar ou ficar indisponível, o erro aparece no log, nenhuma leitura parcial do projeto é gravada e o processo termina com código 1. Uma falha não impede os demais projetos.
- **Ano de referência:** o PVGIS devolve uma série histórica (2023). Ela é deslocada para os anos de `PVGIS_TARGET_YEARS` (padrão 2026 e 2027), mantendo mês, dia e hora em UTC. O 29/fev só é gravado em ano bissexto.

| Variável (opcional) | Padrão | Para quê |
|---|---|---|
| `PVGIS_BASE_URL` | `https://re.jrc.ec.europa.eu/api/v5_3/seriescalc` | Endpoint e versão do PVGIS |
| `PVGIS_REFERENCE_YEAR` | `2023` | Ano buscado no PVGIS |
| `PVGIS_TARGET_YEARS` | `2026,2027` | Anos gravados no banco |
| `PVGIS_MAX_ATTEMPTS` | `4` | Tentativas por chamada |
| `PVGIS_INITIAL_BACKOFF` | `2s` | Primeira espera; dobra a cada tentativa |
| `PVGIS_CONNECT_TIMEOUT` / `PVGIS_READ_TIMEOUT` | `5s` / `60s` | Tempos limite |
| `PVGIS_IMPORT_ENABLED` | `false` | Liga a importação |
| `PVGIS_IMPORT_PROJECT_IDS` | os 3 projetos-demo | Projetos importados por padrão |
| `PVGIS_IMPORT_EXIT_AFTER_RUN` | `true` | Encerra o processo ao terminar |

Conferência de sanidade da primeira importação (esperado: nenhuma geração entre 22h e 4h de São Paulo e algo próximo de 1.300 a 1.500 kWh por kWp ao ano no Sul do Brasil):

```sql
SELECT count(*) AS leituras_noturnas_com_geracao FROM energy_readings
WHERE power_kw > 0 AND extract(hour FROM read_at AT TIME ZONE 'America/Sao_Paulo') IN (22, 23, 0, 1, 2, 3, 4);

SELECT p.name, extract(year FROM r.read_at AT TIME ZONE 'UTC')::int AS ano, count(*) AS leituras,
       round(sum(r.energy_kwh)) AS kwh_ano, round(sum(r.energy_kwh) / p.installed_power_kwp) AS kwh_por_kwp
FROM energy_readings r JOIN projects p ON p.id = r.project_id
GROUP BY p.name, p.installed_power_kwp, 2 ORDER BY p.name, ano;
```

## Iniciar uma tarefa

No Cursor, ao começar um card, a skill de TDD do repositório (`.cursor/skills/tdd`) entra no contexto. Ela lê os critérios de aceite no Jira, mapeia o teste na borda já usada pelo backend e para no vermelho, antes da implementação.

`Iniciar PROJ-123 com TDD. Gere os testes pelos critérios de aceite e pare no vermelho.`

Troque `PROJ-123` pela chave do card. O pedido seguinte, "ficar verde", implementa só o suficiente para esse teste passar.

## Equipe

Este projeto foi desenvolvido como case integrador pela equipe **Branch Master**, formada por membros do programa Zallpy Academy.

- [George Abreu de Siqueira](https://github.com/George-Abreu-git)
- [Jullia Ross](https://github.com/JulliaRoss)
- [Maria Helena Machado Melo](https://github.com/notmasmas)
- [Mariele Leiria](https://github.com/MarieleLeiria)
- [Luiz Rosa](https://github.com/EngEleLuiz)


![Logo Branch Master](https://i.imgur.com/DsOq7mj.png)

