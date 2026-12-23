
# ControlAgent

**ControlAgent** é um projeto de AI Engineering voltado à construção de um ambiente de desenvolvimento de software assistido e orquestrado por agentes de inteligência artificial.

A aplicação conecta Large Language Models (LLMs) a contexto persistente, ferramentas de negócio e capacidades controladas de execução, aproximando a inteligência artificial de um fluxo real de engenharia de software.

A proposta vai além de um chatbot: agentes especializados colaboram para compreender necessidades, estruturar projetos, decompor demandas em tarefas e apoiar a implementação técnica.

> **Status:** Projeto em desenvolvimento. Este documento diferencia os componentes implementados das capacidades que fazem parte da evolução planejada.

---

## 1. Visão de AI Engineering

O foco técnico do ControlAgent está em integrar modelos de linguagem a sistemas tradicionais de software de maneira estruturada, controlada e rastreável.

Os principais desafios de engenharia abordados pelo projeto são:

- **Agent Orchestration:** separação de responsabilidades entre agentes especializados.
- **Context Engineering:** fornecimento de informações relevantes sobre projetos e tarefas, evitando depender exclusivamente do histórico conversacional.
- **Persistent Memory:** continuidade entre interações por meio de sessões e memória persistida.
- **Tool Calling:** integração entre LLMs e operações reais da aplicação por meio de ferramentas.
- **State Management:** gerenciamento explícito do estado de projetos, tarefas e execuções.
- **Controlled Execution:** integração com workspace, terminal, Git e repositórios por meio de ferramentas do backend.
- **Traceability:** acompanhamento do ciclo de vida das tarefas e registro dos resultados.

O LLM interpreta solicitações e decide quando utilizar ferramentas. Entretanto, as regras de negócio, a persistência e a execução continuam sob responsabilidade da aplicação Java.

## 2. Como funciona

O fluxo de trabalho proposto pelo ControlAgent é:

1. O usuário descreve uma ideia, problema ou necessidade em linguagem natural.
2. O PO-Chris conduz o processo de discovery, identifica lacunas e ajuda a definir o escopo.
3. O sistema localiza ou cria o projeto e associa o contexto à sessão de conversa.
4. O PO consulta as informações estruturadas e o backlog existente.
5. A necessidade é decomposta em tarefas menores, com descrições e objetivos definidos.
6. O DevBackend recebe uma demanda acompanhada do contexto necessário para sua execução.
7. O agente utiliza ferramentas específicas para atuar no ambiente de desenvolvimento.
8. O resultado é registrado para revisão ou sinalizado como bloqueado, conforme o fluxo implementado.

O banco de dados funciona como fonte de verdade para as informações do projeto. A memória conversacional complementa esse contexto, mas não substitui o estado estruturado do domínio.

## 3. Agentes especializados

### 3.1. PO-Chris — Product Owner Agent

O PO-Chris é responsável por transformar necessidades de negócio em trabalho de desenvolvimento organizado.

Suas responsabilidades incluem:

- Compreender objetivos, usuários e problemas de negócio.
- Identificar requisitos ambíguos ou contraditórios.
- Avaliar escopo, riscos e viabilidade.
- Localizar ou definir o projeto associado à sessão.
- Consultar tarefas existentes antes de propor novas atividades.
- Criar e atualizar informações do projeto.
- Decompor funcionalidades em tarefas menores e verificáveis.
- Produzir descrições técnicas suficientemente claras para orientar outros agentes.

O agente utiliza ferramentas disponibilizadas pela aplicação para executar operações de domínio, mantendo a interação com o usuário em linguagem natural.

### 3.2. DevBackend — Backend Development Agent

O DevBackend é especializado na execução de demandas técnicas relacionadas ao desenvolvimento backend.

Ele possui uma interface própria de agente e ferramentas específicas, separadas das responsabilidades de planejamento do PO-Chris.

Entre as operações contempladas estão:

- Consultar tarefas e iniciar execuções.
- Listar e ler arquivos do workspace.
- Criar e modificar arquivos.
- Executar comandos em terminal controlado.
- Preparar configurações e ambientes de banco de dados.
- Realizar operações relacionadas a Git e GitHub.
- Registrar conclusão para revisão ou bloqueios.

As operações são mediadas pelo backend, permitindo estabelecer contratos e controles sobre as ações disponibilizadas ao agente.

## 4. Arquitetura

O ControlAgent utiliza uma arquitetura em camadas, mantendo a integração com os modelos de linguagem separada das regras de negócio e da persistência.

| Componente | Responsabilidade |
|---|---|
| Controllers | Exposição dos endpoints HTTP e encaminhamento das solicitações. |
| Agent Services | Definição das interfaces, instruções e entradas dos agentes. |
| Tool Services | Disponibilização de operações de negócio e execução para os LLMs. |
| Configuration | Configuração dos agentes, modelos, ferramentas e memória. |
| Models | Representação das entidades de domínio. |
| Repositories | Persistência e consulta utilizando Spring Data JPA. |

### 4.1. Context Engineering

Um dos principais conceitos explorados no projeto é a separação entre contexto conversacional e contexto de domínio.

**Contexto de domínio:**

Informações estruturadas sobre o projeto, incluindo descrição, repositório, branch, status e backlog de tarefas.

**Contexto conversacional:**

Histórico de mensagens associado a uma sessão, permitindo que o agente mantenha continuidade durante as interações.

Essa separação permite fornecer ao modelo informações relevantes e atualizadas sem depender exclusivamente de um histórico extenso de mensagens.

O objetivo é reduzir a fragmentação de contexto, melhorar a precisão das decisões do agente e evitar que informações importantes precisem ser repetidas pelo usuário.

### 4.2. Persistent Memory

O projeto utiliza uma implementação própria de persistência de memória baseada na interface `ChatMemoryStore` do LangChain4j.

A implementação `PostgreChatMemory` permite:

- Persistir mensagens das conversas.
- Recuperar o histórico associado a uma sessão.
- Manter continuidade entre chamadas ao modelo.
- Associar informações conversacionais ao contexto do projeto.

As mensagens são serializadas em JSON e armazenadas no PostgreSQL.

### 4.3. Tool Calling

O ControlAgent utiliza o mecanismo de ferramentas do LangChain4j para conectar os modelos de linguagem às operações reais da aplicação.

Métodos Java são disponibilizados aos agentes por meio de anotações como:

- `@Tool`
- `@P`
- `@ToolMemoryId`

O modelo pode solicitar a execução de uma ferramenta, mas a operação efetiva ocorre no backend.

Isso permite que o agente interaja com projetos, tarefas, arquivos e ambientes de desenvolvimento sem concentrar as regras de negócio diretamente no prompt.

### 4.4. Agent Orchestration

A arquitetura separa os agentes de acordo com suas responsabilidades.

O PO-Chris trabalha na compreensão do problema e na organização do backlog.

O DevBackend atua na execução das demandas técnicas.

Essa divisão permite evoluir o sistema com novos agentes especializados sem concentrar todas as responsabilidades em um único agente generalista.

## 5. Modelo de domínio

Entre as principais entidades do projeto estão:

| Entidade | Responsabilidade |
|---|---|
| Projects | Informações e configurações dos projetos. |
| Tasks | Atividades e demandas de desenvolvimento. |
| ChatMemories | Persistência do histórico conversacional. |
| ConversationSession | Gerenciamento das sessões dos agentes. |
| AgentExecution | Estrutura relacionada ao acompanhamento das execuções. |
| Execution | Registro de execuções. |
| ExecutionProcess | Representação dos processos de execução. |

Os estados de trabalho definidos incluem:

`BACKLOG`, `READY`, `IN_PROGRESS`, `TESTING`, `READY_FOR_REVIEW`, `DONE` e `BLOCKED`.

## 6. Stack tecnológica

| Tecnologia | Aplicação |
|---|---|
| Java 17 | Linguagem principal. |
| Spring Boot 4 | Framework da aplicação. |
| Spring Web | Desenvolvimento da API REST. |
| Spring Data JPA | Persistência e acesso aos dados. |
| Hibernate | ORM. |
| PostgreSQL | Banco de dados relacional. |
| LangChain4j | Integração com LLMs, agentes, memória e ferramentas. |
| Google Gemini | Provedor de modelo de linguagem configurado. |
| Springdoc OpenAPI | Documentação da API. |
| Maven | Gerenciamento de dependências e build. |
| Git / GitHub | Versionamento e integração com repositórios. |

As versões específicas das dependências estão disponíveis no `pom.xml`.

## 7. API

Os principais endpoints disponíveis no controller incluem:

| Método | Endpoint | Descrição |
|---|---|---|
| POST | `/api/v1/startConversation` | Inicia ou reutiliza uma sessão e envia uma mensagem ao agente de coordenação. |
| POST | `/api/v1/api/dev-backend/{slug}/executar` | Encaminha uma demanda ao DevBackend para um projeto identificado pelo slug. |

As respostas incluem o identificador da sessão no cabeçalho HTTP `X-Session-Id`.

## 8. Configuração e execução

### Pré-requisitos

- JDK 17.
- Maven ou Maven Wrapper.
- PostgreSQL.
- Chave de API do Google Gemini.

### Variáveis de ambiente

| Variável | Descrição |
|---|---|
| `GEMINI_API_KEY` | Chave de acesso à API Gemini. |
| `GEMINI_MODEL` | Identificador do modelo utilizado. |

Configure também as propriedades de conexão com o PostgreSQL de acordo com o ambiente de execução.

**Importante:** não armazene chaves, senhas ou tokens diretamente no repositório.

### Executando o projeto

Linux/macOS:

```bash
./mvnw clean verify
./mvnw spring-boot:run
```

Windows:

```bat
mvnw.cmd clean verify
mvnw.cmd spring-boot:run
```

A aplicação precisa ter acesso ao banco de dados e às variáveis exigidas pelo provedor de LLM.

## 9. Princípios de engenharia

O desenvolvimento do ControlAgent segue alguns princípios fundamentais:

1. **LLM não é banco de dados:** o estado confiável do sistema deve permanecer em estruturas persistentes.
2. **Contexto deve ser intencional:** informações relevantes devem ser recuperadas e fornecidas ao modelo conforme a necessidade.
3. **Agentes possuem responsabilidades delimitadas:** planejamento e implementação são atividades distintas.
4. **Ferramentas possuem contratos:** operações externas ao modelo devem ser executadas por serviços controlados pela aplicação.
5. **Execução deve ser verificável:** tarefas precisam de critérios de aceite, estados e resultados.
6. **Falhas precisam ser observáveis:** erros e bloqueios devem ser registrados, sem simular sucesso.
7. **Autonomia exige governança:** operações em arquivos, terminal, banco e repositórios precisam de isolamento e validações.

## 10. Roadmap técnico

A evolução do ControlAgent está direcionada a:

- Consolidar o ciclo de vida das sessões por agente e projeto.
- Aprimorar a contextualização das tarefas, dependências e critérios de aceite.
- Fortalecer o isolamento e a segurança do workspace e do terminal.
- Ampliar testes automatizados e evidências de validação.
- Melhorar observabilidade, logs e histórico de execução.
- Evoluir a coordenação entre agentes especializados.
- Integrar novos agentes conforme as responsabilidades forem definidas.
- Aprimorar a autonomia dos agentes mantendo controle sobre as operações executadas.

Os itens acima representam objetivos de evolução e não devem ser interpretados como funcionalidades já finalizadas.

## 11. Objetivo do projeto

O ControlAgent é um laboratório prático de **AI Engineering aplicado ao desenvolvimento de software**.

O projeto explora como integrar LLMs a aplicações Java/Spring Boot utilizando engenharia de contexto, memória persistente, tool calling e agentes especializados.

A ambição é evoluir de interações isoladas com modelos de linguagem para um ambiente de engenharia assistida, no qual planejamento, execução e validação sejam coordenados por software tradicional e agentes de inteligência artificial trabalhando dentro de limites explícitos.

---

**Desenvolvido com foco em AI Engineering, Agentic Systems e integração de LLMs com aplicações Java.**
