# Ataques Cibernéticos: CSV → PostgreSQL → API REST → Web

Uma única aplicação Spring Boot que entrega os dois projetos da disciplina:

- **Projeto 1, CSV para Banco de Dados:** importa o dataset [Cyber Security Attacks (Kaggle)](https://www.kaggle.com/datasets/teamincribo/cyber-security-attacks?select=cybersecurity_attacks.csv) (40.000 registros, 25 colunas), valida os registros e os grava no PostgreSQL sem duplicar.
- **Projeto 2, API REST e Aplicação Web:** API para consultar, filtrar e gerenciar esses dados, com autenticação, relatórios assíncronos, mensagens em pt-BR e en e uma página web que consome a API.

Tecnologias: Java 25, Maven, Spring Boot 4, Spring Data JPA/Hibernate, PostgreSQL, Apache Commons CSV,
Spring Security, Bean Validation, CompletableFuture, springdoc-openapi, HTML/CSS/JavaScript, JUnit 5.

## Sumário

- [Como rodar](#como-rodar)
- [Demonstração rápida](#demonstração-rápida)
- [Projeto 1: importação do CSV](#projeto-1-importação-do-csv)
- [Projeto 2: API REST e página web](#projeto-2-api-rest-e-página-web)
- [Testes](#testes)
- [Estrutura do código](#estrutura-do-código)

## Como rodar

**Pré-requisitos**
- JDK 25 ou superior. Confira com `java -version`; se o `java` do PATH for mais antigo, aponte o `JAVA_HOME` para o JDK 25+.
- PostgreSQL rodando em `localhost:5432`.
- Arquivo `cybersecurity_attacks.csv` em `data/`. Baixe do Kaggle; ele não é versionado.
- Arquivo `.env` com os segredos locais (senha do banco, usuários da API e chave do JWT). Ele não é versionado; o modelo é o `.env.example`. Sem ele a aplicação não sobe e diz qual variável falta.

```bash
createdb -h localhost -U postgres cyberattacks
mkdir -p data && mv ~/Downloads/cybersecurity_attacks.csv data/

cp .env.example .env    # preencha as senhas e o JWT_SEGREDO (openssl rand -hex 32)

./mvnw spring-boot:run
# ou: ./mvnw package -DskipTests && java -jar target/projetoapijava-0.0.1-SNAPSHOT.jar
```

Ao subir, a aplicação cria ou atualiza a tabela `ataque_cibernetico` e importa o CSV. Depois, abra:

| Endereço | O quê |
|---|---|
| http://localhost:8080/ | Página web (entre com um dos usuários definidos no `.env`) |
| http://localhost:8080/swagger-ui.html | Documentação interativa (OpenAPI). Faça login em `POST /api/auth/login`, copie o `token` e cole em **Authorize** |
| http://localhost:8080/v3/api-docs | Especificação OpenAPI em JSON (cópia versionada em `docs/openapi.json`) |

**Configuração**

Os valores podem ficar no `.env` ou em variáveis de ambiente (que têm prioridade). Os marcados como *obrigatório* não têm valor padrão no código.

| Variável | Padrão | Uso |
|---|---|---|
| `DB_URL` / `DB_USER` | `jdbc:postgresql://localhost:5432/cyberattacks` / `postgres` | Banco |
| `DB_PASSWORD` | vazio | Senha do banco (preencha se o PostgreSQL pedir senha) |
| `CSV_PATH` | `data/cybersecurity_attacks.csv` | Arquivo importado |
| `IMPORTAR_CSV` | `true` | Importar ao iniciar |
| `RELATORIOS_DIR` | `relatorios` | Relatórios de erros da importação |
| `RELATORIOS_API_DIR` | `relatorios/api` | Relatórios gerados pela API |
| `ADMIN_USUARIO` / `ADMIN_SENHA` | *obrigatório* | Usuário administrador |
| `ANALISTA_USUARIO` / `ANALISTA_SENHA` | *obrigatório* | Usuário somente leitura |
| `JWT_SEGREDO` | *obrigatório* | Chave HMAC-SHA256 dos tokens (mín. 32 bytes) |
| `JWT_EXPIRACAO` | `2h` | Validade do token |

> Os logs ficam no console e em `logs/aplicacao.log`.
> Se você rodou uma versão anterior do projeto, sem a coluna `hash_registro`, recrie a tabela:
> `DROP TABLE ataque_cibernetico; DROP SEQUENCE ataque_cibernetico_seq;`

## Demonstração rápida

```bash
set -a; source .env; set +a                                          # usuários e senhas do .env
B=http://localhost:8080
login() { curl -s -H 'Content-Type: application/json' -d "{\"usuario\":\"$1\",\"senha\":\"$2\"}" $B/api/auth/login | python3 -c 'import sys,json;print(json.load(sys.stdin)["token"])'; }
ANALISTA=$(login "$ANALISTA_USUARIO" "$ANALISTA_SENHA")                 # 06: login → token JWT
ADMIN=$(login "$ADMIN_USUARIO" "$ADMIN_SENHA")

curl $B/api/status                                                   # 01: público
curl -H "Authorization: Bearer $ANALISTA" $B/api/ataques/1           # 02: registro real em JSON
curl -H "Authorization: Bearer $ANALISTA" "$B/api/ataques?tipoAtaque=DDOS&nivelSeveridade=ALTO&dataInicio=2023-01-01T00:00:00&pontuacaoMin=90&size=5&sort=pontuacaoAnomalia,desc"   # 04/05
curl -H "Authorization: Bearer $ANALISTA" $B/api/estatisticas/tipos-ataque   # 05
curl -i $B/api/ataques                                               # 06: 401 (sem token)
curl -i -H "Authorization: Bearer $ANALISTA" -X DELETE $B/api/ataques/1      # 06: 403
curl -H "Authorization: Bearer $ADMIN" -X DELETE $B/api/ataques/1    # 03: exclusão lógica → 204
curl -H "Authorization: Bearer $ADMIN" -X POST $B/api/ataques/1/restaurar    # 03: restaura
curl -H "Authorization: Bearer $ADMIN" -H "Accept-Language: en" $B/api/ataques/999999   # 07 + 09: 404 em inglês
curl -H "Authorization: Bearer $ANALISTA" -H "Content-Type: application/json" \
     -d '{"tipo":"ESTATISTICAS","filtro":{"nivelSeveridade":["ALTO"]}}' $B/api/relatorios   # 08: 202
curl -H "Authorization: Bearer $ADMIN" -X POST $B/api/importacao     # integração: reimporta sem duplicar
```

Saídas reais, com o dataset completo no PostgreSQL 16:

```
GET /api/ataques?tipoAtaque=DDOS&nivelSeveridade=ALTO&protocolo=TCP&dataInicio=2023-01-01T00:00:00&pontuacaoMin=90&size=2
→ {"pagina":0,"tamanho":2,"totalElementos":32,"totalPaginas":16, ...}      (o mesmo filtro em SQL retorna 32)

GET /api/estatisticas/tipos-ataque
→ [{"tipoAtaque":"DDOS","total":13428,"percentual":33.57,"pontuacaoMedia":50.24,"severidadeAlta":4523,"bloqueados":4533,...},
   {"tipoAtaque":"INTRUSAO","total":13265,...}, {"tipoAtaque":"MALWARE","total":13307,...}]

GET /api/ataques/999999   (Accept-Language: en)
→ 404 {"title":"Not found","detail":"Cyber attack 999999 not found.","codigo":"ataque.nao-encontrado",...}

POST /api/relatorios {"tipo":"CSV"}  → 202 PROCESSANDO; ~1 s depois: CONCLUIDO, 40000 registros (thread relatorio-3)
```

---

## Projeto 1: importação do CSV

| Etapa | O que foi feito | Onde |
|-------|-----------------|------|
| 01 | Projeto Java 25 + Maven + Spring Boot | `pom.xml` |
| 02 | Classe `AtaqueCibernetico` com as 25 colunas e enums dos campos categóricos | `model/`, `model/enums/` |
| 03 | Leitura com Apache Commons CSV e contagem de registros (não de linhas: há payloads com quebra de linha) | `csv/LeitorCsvAtaques` |
| 04 | Conversão `CSVRecord` → objeto via construtor, com atributos encapsulados | `csv/ConversorAtaqueCibernetico` |
| 05 | Interface `Validador`, classe abstrata `ValidadorAbstrato`, exceção abstrata `ImportacaoException` | `validacao/`, `exception/` |
| 06 | Mapeamento JPA/Hibernate para PostgreSQL | `AtaqueCibernetico` (`@Entity`), `application.yaml` |
| 07 | Persistência em lotes de 1000 com Spring Data JPA | `repository/`, `service/ImportacaoCsvService` |
| 08 | Rejeição sem interromper a importação, regravação um a um se um lote falhar, relatório CSV e logs | `service/RelatorioErrosImportacao`, `exception/PersistenciaException` |
| 09 | Hash SHA-256 por registro, restrição UNIQUE e descarte de duplicados | `AtaqueCibernetico.calcularHash()` |
| 10 | Testes e documentação | `src/test/`, este README |

**Execuções reais:**

| Execução | Lidos | Importados | Duplicados | Rejeitados |
|---|---|---|---|---|
| 1ª, dataset completo | 40.000 | 40.000 | 0 | 0 |
| 2ª, mesmo arquivo | 40.000 | 0 | 40.000 | 0 |
| `src/test/resources/csv/amostra_com_erros.csv` | 6 | 0 | 3 | 3, com relatório gerado |

**Falhas e relatório de erros**

| Situação | Comportamento |
|---|---|
| Valor que não converte (número, data, enum) | `ConversaoException`: o registro é rejeitado e a importação continua |
| Regra violada (IP, porta, pontuação, obrigatórios) | `ValidacaoException`: o registro é rejeitado e a importação continua |
| Erro ao gravar um lote | O lote é regravado um a um e só o registro problemático é rejeitado (`PersistenciaException`) |
| Arquivo ausente ou CSV corrompido | `CsvLeituraException`: o que já foi lido é gravado e o resultado indica `concluida = false` |

O relatório fica em `relatorios/erros-importacao-<data-hora>.csv`, com as colunas `registro,tipo,coluna,valor,mensagem`.

**Idempotência:** `hash_registro` é o SHA-256 das 25 colunas e tem restrição `UNIQUE`. A importação descarta os
registros cujo hash já existe, então reexecutar nunca duplica dados. O hash identifica o conteúdo de **origem**:
ele não muda quando o registro é editado pela API, e registros excluídos logicamente continuam com o hash ocupado.
Assim, reimportar o CSV não recria um registro que foi editado nem um que foi excluído.
O teste `AtaqueCiberneticoTest.hashEEstavelEntreVersoes` trava a fórmula: se ela mudar, a próxima importação duplicaria o banco.

**Conferência no banco (SQL)**

Depois da importação, confira direto no PostgreSQL com `psql -h localhost -U postgres -d cyberattacks`:

```sql
-- 07: todos os registros foram gravados (esperado: 40000)
SELECT COUNT(*) AS total,
       COUNT(*) FILTER (WHERE excluido_em IS NULL)     AS ativos,
       COUNT(*) FILTER (WHERE excluido_em IS NOT NULL) AS excluidos
FROM ataque_cibernetico;

-- 09: nenhum registro duplicado (esperado: 0 linhas e duplicados = 0)
SELECT hash_registro, COUNT(*) FROM ataque_cibernetico
GROUP BY hash_registro HAVING COUNT(*) > 1;

SELECT COUNT(*) - COUNT(DISTINCT hash_registro) AS duplicados FROM ataque_cibernetico;

-- 09: a restrição UNIQUE que garante a idempotência (esperado: uk_ataque_cibernetico_hash, tipo u)
SELECT conname, contype FROM pg_constraint
WHERE conrelid = 'ataque_cibernetico'::regclass AND contype = 'u';

-- Mesmos números de GET /api/estatisticas/tipos-ataque
SELECT tipo_ataque, COUNT(*) AS total,
       ROUND(100.0 * COUNT(*) / SUM(COUNT(*)) OVER (), 2) AS percentual,
       ROUND(AVG(pontuacao_anomalia)::numeric, 2)        AS pontuacao_media
FROM ataque_cibernetico
WHERE excluido_em IS NULL
GROUP BY tipo_ataque ORDER BY total DESC;

-- Mesmo resultado do filtro combinado da demonstração (esperado: 32)
SELECT COUNT(*) FROM ataque_cibernetico
WHERE excluido_em IS NULL AND tipo_ataque = 'DDOS' AND nivel_severidade = 'ALTO'
  AND protocolo = 'TCP' AND data_hora >= '2023-01-01' AND pontuacao_anomalia >= 90;
```

Resultado com o dataset completo (PostgreSQL 16):

```
 total | ativos | excluidos         duplicados          conname
-------+--------+-----------       ------------        ----------------------------
 40000 |  40000 |         0                  0         uk_ataque_cibernetico_hash

 tipo_ataque | total | percentual | pontuacao_media
-------------+-------+------------+-----------------
 DDOS        | 13428 |      33.57 |           50.24
 MALWARE     | 13307 |      33.27 |           50.13
 INTRUSAO    | 13265 |      33.16 |           49.98
```

Rodando a importação de novo (`POST /api/importacao` ou reiniciando a aplicação), as consultas acima continuam iguais.

---

## Projeto 2: API REST e página web

### Endpoints

| Método e caminho | Perfil | Descrição |
|---|---|---|
| `GET /api/status` | público | A API está no ar |
| `GET /api/i18n?lang=en` | público | Textos da página web no idioma pedido |
| `POST /api/auth/login` | público | Confere usuário e senha e devolve o token JWT |
| `GET /api/eu` | autenticado | Usuário e perfis |
| `GET /api/ataques` | ANALISTA | Lista paginada com filtros combinados |
| `GET /api/ataques/{id}` | ANALISTA | Um ataque |
| `POST /api/ataques` | ADMIN | Cria (201 + `Location`) |
| `PUT /api/ataques/{id}` | ADMIN | Atualiza todos os campos |
| `DELETE /api/ataques/{id}` | ADMIN | **Exclusão lógica** (204) |
| `POST /api/ataques/{id}/restaurar` | ADMIN | Desfaz a exclusão lógica |
| `GET /api/estatisticas/tipos-ataque` | ANALISTA | Total, %, pontuação média e máxima, severidade e bloqueados por tipo |
| `GET /api/estatisticas/por-mes` | ANALISTA | Ataques por mês (`yyyy-MM`), quantos são de severidade alta e o último registro do mês |
| `GET /api/estatisticas?agruparPor=PROTOCOLO` | ANALISTA | Contagem por `TIPO_ATAQUE`, `NIVEL_SEVERIDADE`, `PROTOCOLO`, `ACAO_TOMADA`, `TIPO_TRAFEGO`, `ORIGEM_LOG` ou `SEGMENTO_REDE` |
| `POST /api/relatorios` | ANALISTA | Solicita um relatório `CSV` ou `ESTATISTICAS` (202 + `Location`) |
| `GET /api/relatorios`, `GET /api/relatorios/{id}` | ANALISTA | Status: `PENDENTE`, `PROCESSANDO`, `CONCLUIDO` ou `ERRO` |
| `GET /api/relatorios/{id}/arquivo` | ANALISTA | Download (409 enquanto o relatório não estiver pronto) |
| `POST /api/importacao` | ADMIN | Roda a importação do Projeto 1 (idempotente) |

O perfil ADMIN também tem as permissões de ANALISTA.

### Etapas

| Etapa | Como foi feito | Onde |
|---|---|---|
| 01 Requisição HTTP | `GET /api/status` | `api/controller/StatusController` |
| 02 Registro real em JSON | DTO `AtaqueResponse` (o JSON não expõe a entidade) | `AtaqueController`, `api/dto/` |
| 03 CRUD + exclusão lógica | `excluido_em` preenchido no DELETE; consultas filtram `excluido_em IS NULL`; `?situacao=EXCLUIDOS\|TODOS` | `api/AtaqueService`, `AtaqueCibernetico.excluir()` |
| 04 Filtros combinados | `Specification` dinâmica: AND entre campos e OR dentro do mesmo campo (`?tipoAtaque=DDOS&tipoAtaque=MALWARE`); datas, faixa de pontuação, prefixo de IP e texto livre | `api/AtaqueSpecifications`, `api/dto/FiltroAtaque` |
| 05 Paginação e estatísticas | `Pageable` (`page`, `size` até 100, `sort` em campos permitidos); `GROUP BY` com `COUNT`/`AVG`/`MAX`/`SUM(CASE…)` via Criteria API, respeitando os mesmos filtros | `estatistica/EstatisticaService` |
| 06 Autenticação e autorização | Spring Security + JWT: `POST /api/auth/login` confere a senha (BCrypt) e devolve um token HS256 com os perfis; as demais rotas exigem `Authorization: Bearer`, sem sessão no servidor. Perfis ADMIN e ANALISTA por rota | `seguranca/SecurityConfig`, `seguranca/JwtService`, `api/controller/AuthController` |
| 07 Erros HTTP | ProblemDetail (RFC 9457) com `codigo` e, para validação, a lista `erros` por campo: 400, 401, 403, 404, 405, 409, 415, 500 | `api/erro/ApiExceptionHandler`, `seguranca/ProblemaSegurancaHandler` |
| 08 Relatórios assíncronos | Pool de threads `relatorio-*`; CSV via `CompletableFuture.supplyAsync`; estatísticas com 9 consultas em paralelo unidas por `CompletableFuture.allOf` | `relatorio/RelatorioService`, `config/AsyncConfig` |
| 09 i18n + página web | `messages.properties` (pt-BR) e `messages_en.properties`, escolhidos por `Accept-Language` ou `?lang=`; a página em HTML/CSS/JS puro lê os textos de `/api/i18n` (`ResourceBundle`) | `config/IdiomaConfig`, `static/` |
| 10 Integração, testes e documentação | `POST /api/importacao`; o CSV exportado pela API é reimportável pelo Projeto 1; OpenAPI; 73 testes | `docs/openapi.json`, `src/test/` |

### Autenticação: por que JWT e não HTTP Basic

A etapa 06 pede autenticação e autorização básicas, ou seja, saber **quem** chama a API e **o que** cada perfil pode fazer.
Isso está coberto com Spring Security: usuários com senha em BCrypt, dois perfis (ADMIN e ANALISTA) e regras por rota.

O transporte das credenciais é por token JWT, não por HTTP Basic. O HTTP Basic está desligado de propósito, e o teste
`StatusESegurancaTest.httpBasicNaoEMaisAceito` confirma que ele é recusado. Os motivos:

- **A senha trafega uma vez só.** Com HTTP Basic, usuário e senha vão em Base64 (não criptografados) em **toda** requisição.
  Com JWT, a senha vai só em `POST /api/auth/login`; as demais requisições levam um token assinado (HMAC-SHA256) que expira (`JWT_EXPIRACAO`, padrão 2 h).
- **A página web não precisa guardar a senha.** Com HTTP Basic, o JavaScript teria de manter a senha em memória para mandá-la a cada chamada,
  ou depender da janela de login do navegador, que não tem "sair". Com JWT, a página guarda só o token, apenas nesta aba (`sessionStorage`), e o descarta ao sair.
- **Sem sessão no servidor.** O token já carrega o usuário e os perfis, então a API continua sem estado (`SessionCreationPolicy.STATELESS`) e sem CSRF a tratar.
- **Mesmo fluxo no Swagger:** login em `POST /api/auth/login`, depois **Authorize** com o token.

| Situação | Resposta | Teste |
|---|---|---|
| Sem token, token adulterado ou expirado | 401 | `StatusESegurancaTest` |
| Credenciais erradas no login | 401 | `StatusESegurancaTest` |
| ANALISTA tentando alterar dados ou importar | 403 | `StatusESegurancaTest.analistaPodeLerMasNaoAlterar` |
| Cabeçalho `Authorization: Basic ...` | 401 | `StatusESegurancaTest.httpBasicNaoEMaisAceito` |

### Formato dos erros

```json
{
  "type": "about:blank",
  "title": "Requisição inválida",
  "status": 400,
  "detail": "Um ou mais campos são inválidos.",
  "instance": "/api/ataques",
  "codigo": "erro.validacao",
  "timestamp": "2026-11-17T20:26:25.490048-03:00",
  "erros": [
    { "campo": "ipOrigem", "mensagem": "deve ser um endereço IPv4 válido" },
    { "campo": "portaOrigem", "mensagem": "deve ser menor ou igual a 65535" }
  ]
}
```

### Página web

A página fica em `/`, é estática (`src/main/resources/static`) e não usa nenhuma biblioteca externa (os gráficos são SVG feitos à mão). Tema escuro neutro; o azul aparece só nos dados. Ela oferece:
- login com os usuários do `.env`;
- barra de filtros combinados que vale para todas as abas e se aplica sozinha ao mudar;
- aba **Visão geral** (painel):
  - indicadores: total, severidade alta, bloqueados e pontuação média;
  - ataques por mês (linha), com valores ao passar o mouse; o último mês, incompleto no dataset, aparece tracejado;
  - severidade por tipo de ataque: cada barra é 100% de um tipo, dividida em Baixa/Média/Alta (azul do mais escuro ao mais claro, com legenda);
  - distribuição por ação tomada, protocolo, tipo de tráfego e segmento de rede;
  - botão "Ver tabela" nos gráficos, com os mesmos números em tabela;
- aba **Ataques**:
  - tabela paginada e ordenável (clique no cabeçalho);
  - detalhes do registro;
  - criação, edição, exclusão e restauração para o ADMIN;
- aba **Relatórios**: solicitação e download, com atualização automática do status;
- troca de idioma (pt-BR/en): os textos da tela vêm de `/api/i18n` e os erros da API chegam traduzidos;
- layout que se adapta ao celular.

> Os pedidos de relatório ficam em memória e são perdidos ao reiniciar a aplicação. Os arquivos continuam em `relatorios/api/`.

---

## Testes

```bash
./mvnw test
```

São 73 testes. Eles usam H2 em memória e não precisam do PostgreSQL.

| Classe | O que verifica |
|---|---|
| `LeitorCsvAtaquesTest`, `ConversorAtaqueCiberneticoTest`, `AtaqueCiberneticoValidadorTest` | Leitura, conversão e validação do CSV |
| `AtaqueCiberneticoTest` | Hash de idempotência, com valor fixo |
| `ImportacaoCsvServiceTest`, `ProcessoCompletoTest` | Importação, rejeições, relatório de erros, falhas e reimportação sem duplicar |
| `DatasetCompletoTest` | Os 40.000 registros reais (só roda com o CSV em `data/`) |
| `api/StatusESegurancaTest` | 01 e 06: status público, login JWT, token adulterado/expirado → 401, 403, perfis, erro traduzido |
| `api/AtaqueCrudTest` | 02, 03 e 07: JSON real, CRUD, exclusão lógica e restauração, 400/404/405/409/415 em pt e en |
| `api/FiltroPaginacaoEstatisticaTest` | 04 e 05: filtros isolados e combinados, paginação, ordenação, limites, estatísticas |
| `api/RelatorioAssincronoTest` | 08: 202 + `Location`, status, CSV reimportável, estatísticas em paralelo |
| `api/IntegracaoTest` | 09 e 10: i18n (mesmas chaves em pt e en), página, OpenAPI, importação pela API |

## Estrutura do código

```
src/main/java/com/coxitas/projetoapijava/
├── model/             entidade AtaqueCibernetico + enums           (P1)
├── csv/               leitura e conversão do CSV                    (P1)
├── validacao/         Validador → ValidadorAbstrato → implementação (P1)
├── exception/         exceções da importação                        (P1)
├── service/           importação, relatório de erros                (P1)
├── repository/        Spring Data JPA (+ Specifications)            (P1/P2)
├── api/               controllers, DTOs, filtros, erros HTTP        (P2)
├── estatistica/       GROUP BY com Criteria API                     (P2)
├── relatorio/         relatórios assíncronos                        (P2)
├── seguranca/         Spring Security + JWT                         (P2)
└── config/            importação inicial, threads, idioma, OpenAPI, web
src/main/resources/
├── messages*.properties   i18n (pt-BR padrão, en)
└── static/                página web (index.html, css/, js/)
```
