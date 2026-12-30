
![Logo](https://i.imgur.com/3Clvm1D.png$0)


# EcoVolt360 | Portal do Cliente

Este respositório refere-se ao desenvolvimento do **Portal do Cliente** para o projeto EcoVolt360.








## Conteúdos

 - [Visão de Projeto](#visao-de-projeto)
 - [Escolha de fatia](#escolha-de-fatia)
 - [Tech Stack](#tech-stack)
 - [Instalação](#instalação)
 - [Equipe](#equipe)



 


## Visão de Projeto

- **O que resolve?** o Portal do Cliente resolve um grande problema da EcoVolt atualmente: a descentralização de canais de comunicação e suporte, que afeta a eficiência de equipes diretamente em contato com o cliente e causa frustração do consumidor. 

  Além disso, o desenvolvimento do portal soluciona a falta de conhecimento de dados que afetam a tomada de decisões da EcoVolt

- **Por que?** Este módulo resolve os problemas de canais e suporte porque centraliza a comunicação empresa-cliente e informações úteis em um só lugar de fácil acesso ao consumidor, tornando o processo desde o pré ao pós venda mais transparente e diminuindo a necessidade de contato ao suporte para informações que estão disponíveis de imediato.

  A coleta de dados no portal permite que a empresa faça decisões baseadas em valores reais e consolide dados em informações que orientam o negócio.

- **Como?** Implementando o módulo de Painel do Cliente com visualização da instalação, status do projeto e homologação, monitoramento do sistema (energia gerada, saúde da bateria) e abertura, acompanhamento e histórico de chamados.

  A utilização destas funcionalidades gerarão dados que podem ser coletados e analisados posteriormente.

## Escolha de fatia

- Durante a análise inicial, identificamos que etapas como o **funil comercial**, a **padronização de orçamentos** e o **agendamento das instalações** podem ser significativamente aprimoradas por meio da revisão e otimização dos processos internos da empresa, reduzindo retrabalho, conflitos de agenda e inconsistências operacionais.
- Portanto, optamos por priorizar a fatia referente ao Portal do Cliente, pois entendemos que ela oferece maior potencial de geração de valor e disponibiliza dados estratégicos que não podem ser obtidos apenas com a melhoria dos processos internos.

## Tech Stack

**Client:** React + TypeScript

**Server:** Java/Spring Boot


## Instalação

#### frontend
```bash
  cd frontend
  npm install
  npm run dev
```
    
## Equipe

Este projeto foi desenvolvido como case integrador pela equipe **Branch Master**, formada por membros do programa Zallpy Academy.

- [George Abreu de Siqueira](https://github.com/George-Abreu-git)
- [Guilherme Silveira](https://github.com/guisilvs)
- [Jullia Ross](https://github.com/JulliaRoss)
- [Maria Helena Machado Melo](https://github.com/notmasmas)
- [Luiz Rosa](https://github.com/EngEleLuiz)
- [Mariele Leiria](https://github.com/MarieleLeiria)


![Logo Branch Master](https://i.imgur.com/DsOq7mj.png)

## Inicialização

O projeto utiliza uma única instância do PostgreSQL com dois bancos
de dados independentes:

| Branch | Banco de dados | Arquivo de configuração |
|--------|----------------|-------------------------|
| develop | test | .env |
| master | ecovolt_master | .env.master |

Ambos os bancos utilizam o mesmo volume persistente do Docker.

### Executando a develop

Para iniciar a aplicação no ambiente de desenvolvimento, execute:

```bash
docker compose up -d --build
```

O backend utilizará as configurações do arquivo `.env` e se
conectará ao banco `test`.

### Executando a master

Crie uma cópia do arquivo `.env` com o nome `.env.master`
e altere a seguinte variável:

```env
DB_NAME=ecovolt_master
```

Para iniciar a aplicação, execute:

```bash
docker compose --env-file .env.master up -d --build
```

O backend utilizará o banco `ecovolt_master`.

### Inicialização dos bancos de dados

Na primeira inicialização do PostgreSQL, os dois bancos são
criados automaticamente:

- `test`: criado pela configuração padrão do PostgreSQL.
- `ecovolt_master`: criado pelo script `docker/postgres/init.sql`.

Caso o desenvolvedor já possua um volume inicializado e o banco
`ecovolt_master` ainda não exista, será necessário criá-lo
manualmente.

Acesse o PostgreSQL:

```bash
docker exec -it ecovolt-postgres psql -U test -d postgres
```

Execute:

```sql
CREATE DATABASE ecovolt_master;
```

### Gerenciamento das migrations

O Flyway executa as migrations disponíveis na branch atual
somente no banco selecionado pela configuração do ambiente.

Cada banco possui seu próprio histórico de migrations,
armazenado na tabela `flyway_schema_history`.

### Cuidados importantes

- Utilize o arquivo de configuração correspondente à branch
  que deseja executar.
- Nunca versione os arquivos `.env` e `.env.master`, pois
  eles podem conter credenciais.
- Evite executar `docker compose down -v`, pois esse comando
  remove o volume persistente e os dados dos dois bancos.
- A recriação do container, sem a exclusão do volume,
  preserva os bancos existentes.
- A utilização de `--env-file` configura o Docker Compose,
  mas não altera automaticamente as variáveis de ambiente
  ao executar o backend diretamente pela IDE.