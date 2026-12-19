# API REST — Sistema de Chamados IFRN

API para registrar e tratar chamados de suporte. Usa Java 21, Spring Boot, PostgreSQL, Flyway, DTOs com MapStruct e autenticação com Spring Security, BCrypt e JWT.

## Como executar

Na raiz do projeto, com Docker e Docker Compose v2:

```powershell
docker compose up --build
```

A API atende em `http://localhost:8080`. O Compose aguarda o PostgreSQL ficar saudável, e o Flyway aplica as migrations na inicialização. Use `docker compose down` para parar. Os volumes preservam os dados e as credenciais locais entre reinicializações.

### Administrador inicial

O e-mail padrão é **`admin@chamados.local`**. Na primeira subida local, a senha é gerada e a conta é cadastrada com BCrypt. Em outro terminal, obtenha a senha do ambiente local:

```powershell
docker compose exec api cat /run/chamados/admin-password
```

Se você definiu `APP_ADMIN_PASSWORD` antes da primeira subida, use o valor configurado. O seed é idempotente: encontra a conta já criada e preserva seu hash. Os usuários de exemplo da V2 sem hash continuam no banco. Para usar um técnico de exemplo, o administrador pode editar a conta e atribuir uma senha ou cadastrar um técnico novo.

O Compose aceita as seguintes variáveis opcionais, no ambiente ou em um `.env` local:

| Variável | Uso |
|---|---|
| `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Credenciais do PostgreSQL local. O Compose fornece valores de desenvolvimento por padrão. |
| `APP_ADMIN_EMAIL`, `APP_ADMIN_MATRICULA` | Identificação do seed. Padrões: `admin@chamados.local` e `999999999`. |
| `APP_ADMIN_PASSWORD` | Senha inicial escolhida por você. Se estiver vazia, o Compose gera e guarda a senha no volume `api_credentials`. |
| `APP_JWT_SECRET` | Chave de assinatura HS256 em Base64, com pelo menos 32 bytes após decodificar. Se estiver vazia, a inicialização gera e guarda uma chave aleatória no volume `api_credentials`. |
| `APP_JWT_EXPIRATION_SECONDS` | Prazo do token em segundos. Padrão: `1800`. |

Para executar o JAR diretamente, defina `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e `APP_JWT_SECRET`. Defina também `APP_ADMIN_PASSWORD` para criar o administrador no banco escolhido.

## Login e demonstração

Faça `POST /auth/login` com `Content-Type: application/json` e os campos `email` e `senha`. A API responde com `token`, `tipo: Bearer` e `expiraEmSegundos`. Em uma rota protegida, use o cabeçalho `Authorization: Bearer <token>`.

Importe [chamados-v2.postman_collection.json](chamados-v2.postman_collection.json) no Postman. Preencha a variável local `adminSenha` com a senha do seed e execute as requisições na ordem. O roteiro faz login como administrador, cria um técnico, registra e autentica um solicitante, abre um chamado, assume, interage, resolve e verifica as respostas **401** e **403**. Os e-mails e matrículas da demonstração são gerados no começo da execução. O arquivo [requisicoes.http](requisicoes.http) traz exemplos para uso manual.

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

- **Autenticação:** `AuthController` recebe a solicitação; `AuthService` usa o `AuthenticationManager` para verificar a senha; `JwtService` emite o JWT.
- **Validação e autorização:** `SecurityConfig` configura o filtro Bearer do Spring Security e os perfis por URL. `JwtConfig` valida HS256, emissor e expiração. `JwtUsuarioConverter` consulta o usuário atual para aplicar o bloqueio de técnicos desativados. `ChamadoService` verifica dono, setor e atribuição. `UsuarioService` usa `@PreAuthorize` nas operações administrativas sobre técnicos.
- **MapStruct:** `ChamadoMapper` achata os dados relacionados, `InteracaoMapper` mapeia o histórico e `SetorMapper.patch` atualiza a entidade existente com `@MappingTarget`. Use `./mvnw compile` (ou `.\mvnw.cmd compile` no Windows) e abra `target/generated-sources/annotations/br/edu/ifrn/chamados/mapper/` para mostrar o Java gerado.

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
