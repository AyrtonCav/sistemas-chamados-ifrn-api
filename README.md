# API REST — Sistema de Chamados IFRN

API para registrar e tratar chamados de suporte. Usa Java 21, Spring Boot, PostgreSQL, Flyway, DTOs com MapStruct e autenticação com Spring Security, BCrypt e JWT.

## Como executar

Com Docker Desktop ou Docker Engine com Compose v2 em execução, abra o terminal na pasta que contém o [`docker-compose.yml`](docker-compose.yml).

```powershell
docker compose up -d --build
docker compose ps
```

O Compose inicia o PostgreSQL, aguarda o banco ficar saudável e inicia a API. O Flyway aplica as migrations durante a inicialização. A API é publicada em **`http://127.0.0.1:8080`**.

```powershell
curl.exe -i http://127.0.0.1:8080/setores
```

No Windows, um **`401 Unauthorized`** nesse teste confirma que a API está respondendo. A rota exige autenticação. Use `docker compose down` para parar os serviços. Os volumes `postgres_data` e `api_credentials` preservam os dados e as credenciais geradas entre reinicializações.

### Administrador inicial

O e-mail inicial padrão é **`admin@chamados.local`**. Se `APP_ADMIN_PASSWORD` estiver vazio, a inicialização gera uma senha e a guarda no volume de credenciais. Consulte o valor pelo terminal local.

```powershell
docker compose exec api cat /run/chamados/admin-password
```

Se você configurou `APP_ADMIN_PASSWORD` antes de criar a conta, use a senha definida naquela ocasião. O cadastro inicial preserva o hash de uma conta já existente. Para autenticar um técnico de exemplo da V2, atribua uma senha à conta como administrador ou cadastre um técnico novo.

### Variáveis opcionais

O Compose funciona sem `.env`. Para personalizar a execução local, use [`.env.example`](.env.example) como referência.

| Variável | Uso |
|---|---|
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Credenciais do PostgreSQL local. O Compose fornece valores de desenvolvimento por padrão. |
| `APP_ADMIN_EMAIL`, `APP_ADMIN_MATRICULA` | Identificação do seed. Padrões: `admin@chamados.local` e `999999999`. |
| `APP_ADMIN_PASSWORD` | Senha inicial escolhida por você. Se estiver vazia, o Compose gera e guarda a senha no volume `api_credentials`. |
| `APP_JWT_SECRET` | Chave de assinatura HS256 em Base64, com pelo menos 32 bytes após decodificar. Se estiver vazia, a inicialização gera e guarda uma chave aleatória no volume `api_credentials`. |
| `APP_JWT_EXPIRATION_SECONDS` | Prazo do token em segundos. Padrão: `1800`. |

Para executar o JAR diretamente, defina `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e `APP_JWT_SECRET`. Defina também `APP_ADMIN_PASSWORD` para criar o administrador no banco escolhido.

## Login e demonstração

Faça `POST /auth/login` com `Content-Type: application/json` e os campos `email` e `senha`. A API responde com `token`, `tipo` (`Bearer`) e `expiraEmSegundos`. Nas rotas protegidas, envie o cabeçalho `Authorization: Bearer <token>`.

A coleção [`chamados-v2.postman_collection.json`](chamados-v2.postman_collection.json) inclui 12 requisições. Importe o JSON no Postman ou use **Import → File** no Insomnia, que aceita o formato Postman v2.1. Ajuste `baseUrl` para `http://127.0.0.1:8080` e preencha `adminSenha` nas variáveis da coleção no Postman ou em **Base Environment** no Insomnia. Use `adminEmail` para indicar o e-mail configurado, caso seja diferente do padrão. Para enviar requisições manualmente, consulte [`requisicoes.http`](requisicoes.http).

| Etapas | O que demonstrar | Resultado esperado |
|---|---|---|
| 01–03 | Login do administrador, cadastro do técnico do setor de TI e registro do solicitante | `200`, `201`, `201` |
| 04–06 | Login do solicitante, abertura do chamado e login do técnico | `200`, `201` com `ABERTO`, `200` |
| 07–10 | Técnico assume, registra interação e resolve. Solicitante consulta o histórico. | `EM_ATENDIMENTO`, interação criada, `RESOLVIDO` e histórico com a interação |
| 11–12 | Chamar `GET /chamados` sem token e `GET /setores` com token de solicitante | `401 Unauthorized` e `403 Forbidden` |

No primeiro ensaio, execute **01 a 12** em ordem. A etapa 01 gera novos e-mails e matrículas, então inicie por ela se quiser recriar as contas. Para repetir a demonstração com as contas do ensaio, siga da **04 à 12**. A etapa 05 cria um chamado com novo ID e guarda esse valor para as requisições seguintes.

O roteiro usa a categoria de rede (`categoriaId=2`) do setor de TI (`setorId=1`), inseridos pela migration V2. Se escolher outra categoria, informe também o ID do setor correspondente para que o técnico consiga assumir o chamado.

### Diagnóstico rápido

| Sintoma | O que conferir |
|---|---|
| O cliente informa falha de conexão | Confira `baseUrl`, execute `docker compose ps` e consulte `docker compose logs --tail=50 api`. O teste com `curl.exe` na seção de execução confirma o acesso à porta. |
| O log menciona `APP_JWT_SECRET` e 32 bytes | Para usar a chave gerada pelo projeto, deixe a variável vazia no `.env` e na sessão do terminal. Um valor personalizado precisa estar em Base64 e resultar em pelo menos 32 bytes após decodificação. Depois da correção, execute `docker compose up -d --force-recreate api`. |
| `POST /auth/login` responde `401` | Confira o e-mail e a senha do administrador inicial. Se a conta já existia, use a senha cadastrada originalmente. |
| Uma rota protegida responde `401` | Envie um token válido no cabeçalho Bearer. Se tiver expirado, repita o login do perfil correspondente. |
| Uma rota protegida responde `403` | Confira o perfil e as regras do recurso. Por exemplo, `GET /setores` exige `ADMIN`. |

## Endpoints e permissões

| Método e rota | Acesso |
|---|---|
| `POST /auth/registrar`, `POST /auth/login` | Público. O registro sempre cria SOLICITANTE. |
| `POST /setores`, `GET /setores`, `GET /setores/{id}`, `PUT /setores/{id}`, `PATCH /setores/{id}`, `DELETE /setores/{id}` | ADMIN. O PATCH mantém os campos ausentes ou nulos. |
| `GET /setores/{id}/categorias` | ADMIN. |
| `POST /categorias`, `GET /categorias`, `GET /categorias/{id}`, `PUT /categorias/{id}`, `DELETE /categorias/{id}` | ADMIN. |
| `POST /usuarios`, `PUT /usuarios/{id}`, `PATCH /usuarios/{id}/desativar` | ADMIN. Escrita exclusiva para técnicos. O cadastro exige `senha` e `setor: {"id": 1}`; a edição aceita senha omitida para preservá-la. |
| `GET /usuarios`, `GET /usuarios/{id}` | ADMIN. |
| `GET /usuarios/{id}/chamados` | ADMIN ou próprio usuário. Para técnico, a listagem também é limitada ao setor atual. |
| `GET /chamados`, `GET /chamados/{id}` | ADMIN vê todos; SOLICITANTE, os próprios; TECNICO, os do setor atual. |
| `POST /chamados`, `PATCH /chamados/{id}/cancelar` | SOLICITANTE. O cancelamento exige chamado próprio e aberto. |
| `PATCH /chamados/{id}/assumir`, `PATCH /chamados/{id}/resolver` | TECNICO do setor. A resolução exige o técnico atribuído e o campo `solucao`. |
| `POST /chamados/{id}/interacoes` | Solicitante do chamado ou técnico atribuído do setor atual. Envie apenas `texto`. |

A autoria é obtida do usuário autenticado. O cadastro de chamado recebe `titulo`, `descricao`, `local`, `categoria: {"id": 2}` e, opcionalmente, `prioridade`. Assumir e cancelar dispensam corpo. Os erros **401** e **403** são devolvidos em JSON com `timestamp`, `status`, `error`, `message` e `path`.

## Onde mostrar o código na entrevista

- **Camadas e injeção de dependência.** O `create` do [`SetorController`](src/main/java/br/edu/ifrn/chamados/controller/SetorController.java) recebe a requisição e chama o [`SetorService`](src/main/java/br/edu/ifrn/chamados/service/SetorService.java). Os construtores mostram o Spring fornecendo as dependências, incluindo o repositório e o mapper no service.
- **DTOs e MapStruct.** [`SetorRequest`](src/main/java/br/edu/ifrn/chamados/dto/SetorRequest.java) define os campos de entrada, e [`SetorResponse`](src/main/java/br/edu/ifrn/chamados/dto/SetorResponse.java) define os de saída. O service usa [`SetorMapper`](src/main/java/br/edu/ifrn/chamados/mapper/SetorMapper.java) em `toEntity`, salva a entidade e usa `toResponse`. O mapper também implementa atualização parcial com `@MappingTarget`. O [`ChamadoMapper`](src/main/java/br/edu/ifrn/chamados/mapper/ChamadoMapper.java) converte campos relacionados e delega o mapeamento das interações ao `InteracaoMapper`. Para ver o Java gerado, rode `./mvnw compile` ou `.\mvnw.cmd compile` no Windows e abra `target/generated-sources/annotations/br/edu/ifrn/chamados/mapper/`.
- **Autenticação e JWT.** O [`AuthController`](src/main/java/br/edu/ifrn/chamados/controller/AuthController.java) chama o [`AuthService`](src/main/java/br/edu/ifrn/chamados/service/AuthService.java), que usa o `AuthenticationManager` para verificar as credenciais. Em seguida, o [`JwtService`](src/main/java/br/edu/ifrn/chamados/service/JwtService.java) usa o `JwtEncoder` para assinar o token. O [`JwtConfig`](src/main/java/br/edu/ifrn/chamados/config/JwtConfig.java) configura o encoder e o decoder. Nas rotas protegidas, o decoder verifica assinatura, emissor e validade, enquanto o [`JwtUsuarioConverter`](src/main/java/br/edu/ifrn/chamados/security/JwtUsuarioConverter.java) carrega a conta e confere se está ativa e se ID e perfil correspondem ao token.
- **Autorização.** O [`SecurityConfig`](src/main/java/br/edu/ifrn/chamados/config/SecurityConfig.java) define os perfis permitidos por rota. O [`ChamadoService`](src/main/java/br/edu/ifrn/chamados/service/ChamadoService.java) também verifica a propriedade do chamado, o setor e a atribuição ao técnico, conforme a operação. O [`UsuarioService`](src/main/java/br/edu/ifrn/chamados/service/UsuarioService.java) usa `@PreAuthorize` nas operações administrativas sobre técnicos.

## Estudos obrigatórios: Flyway e evolução de schema

### Histórico de migrations

O Flyway registra a execução das migrations na tabela `flyway_schema_history`, criada no schema padrão da conexão, salvo configuração diferente. Ela funciona como trilha de auditoria das alterações do banco: guarda, entre outros dados, a versão, a descrição, o tipo, o script, a data de instalação, o tempo de execução, o checksum e o resultado de cada migration. A partir desse histórico, o Flyway identifica migrations pendentes e aplica as versionadas em ordem, uma única vez (Redgate Software, 2025a; Redgate Software, 2024).

### Checksum e imutabilidade

Ao executar uma migration SQL, o Flyway armazena seu checksum. Em validações posteriores, ele compara esse valor com o checksum do arquivo presente no projeto. Se uma migration versionada que já foi aplicada for alterada, a validação falha por incompatibilidade de checksum. Essa proteção impede que diferentes ambientes tenham a mesma versão registrada, mas estruturas ou dados produzidos por scripts distintos. Portanto, uma migration aplicada não deve ser editada; a correção deve ser entregue em uma nova migration versionada. O comando `repair` só deve ser usado conscientemente, após investigar e formalizar a alteração intencional (Redgate Software, 2025a; Redgate Software, 2026).

### Por que não usar `ddl-auto=update` em produção

`ddl-auto=update` delega ao Hibernate a tentativa de alterar o schema a partir do modelo de entidades durante a inicialização. Ele não substitui migrations revisáveis, não fornece um histórico auditável de mudanças de DDL/DML e pode produzir alterações implícitas sem revisão ou plano explícito de rollback. Em produção, essas características aumentam o risco de divergência entre ambientes, alterações destrutivas ou incompletas e quebra de restrições e dados existentes. Nesta aplicação, `spring.jpa.hibernate.ddl-auto=validate` apenas verifica a compatibilidade entre entidades e schema; o Flyway é o único mecanismo responsável por criar e evoluir a estrutura (Spring, 2026; Redgate Software, 2024).

### Referências

Redgate Software. (2024). *Versioned migrations*. Flyway documentation. https://documentation.red-gate.com/fd/versioned-migrations-273973333.html

Redgate Software. (2025a). *Flyway schema history table*. Flyway documentation. https://documentation.red-gate.com/flyway/flyway-concepts/migrations/flyway-schema-history-table

Redgate Software. (2026). *Validate*. Flyway documentation. https://documentation.red-gate.com/flyway/reference/commands/validate

Spring. (2026). *Database initialization*. Spring Boot reference documentation. https://docs.spring.io/spring-boot/4.2/how-to/data-initialization.html
