# Projeto 1 — CSV para Banco de Dados

Aplicação Java que importa o dataset [Cyber Security Attacks (Kaggle)](https://www.kaggle.com/datasets/teamincribo/cyber-security-attacks?select=cybersecurity_attacks.csv)
(40.000 registros, 25 colunas), valida os registros e os armazena no PostgreSQL.

Tecnologias: Java 25, Maven, Spring Boot 4, Apache Commons CSV, Spring Data JPA/Hibernate, PostgreSQL, JUnit 5.

## Pré-requisitos

- **JDK 25 ou superior.** Confira com `java -version`. Se o `java` do PATH for mais antigo, aponte o `JAVA_HOME` para o JDK 25+.
- PostgreSQL rodando em `localhost:5432`.
- Arquivo `cybersecurity_attacks.csv` em `data/`. Baixe do Kaggle; ele não é versionado.

```bash
createdb -h localhost -U postgres cyberattacks
mkdir -p data && mv ~/Downloads/cybersecurity_attacks.csv data/
```

## Executar

```bash
./mvnw spring-boot:run
# ou
./mvnw package -DskipTests && java -jar target/projetoapijava-0.0.1-SNAPSHOT.jar
```

Ao subir, a aplicação cria a tabela `ataque_cibernetico` (Hibernate `ddl-auto: update`) e importa o CSV.

Variáveis de ambiente (opcionais):

| Variável         | Padrão                                              |
|------------------|-----------------------------------------------------|
| `DB_URL`         | `jdbc:postgresql://localhost:5432/cyberattacks?...` |
| `DB_USER`        | `postgres`                                          |
| `DB_PASSWORD`    | `postgres`                                          |
| `CSV_PATH`       | `data/cybersecurity_attacks.csv`                    |
| `IMPORTAR_CSV`   | `true`                                              |
| `RELATORIOS_DIR` | `relatorios`                                        |

> Se você rodou uma versão anterior do projeto, a tabela antiga não tem a coluna `hash_registro`.
> Recrie-a com `DROP TABLE ataque_cibernetico; DROP SEQUENCE ataque_cibernetico_seq;` antes de executar.

## Execução documentada

Saída real, com o dataset completo e o PostgreSQL 16:

**1ª execução:** importa tudo.
```
Importação de data/cybersecurity_attacks.csv concluída: 40000 lidos, 40000 importados, 0 duplicados (ignorados), 0 rejeitados em 2298 ms
```

**2ª execução, mesmo arquivo:** nada é duplicado.
```
Importação de data/cybersecurity_attacks.csv concluída: 40000 lidos, 0 importados, 40000 duplicados (ignorados), 0 rejeitados em 1181 ms
```

**Arquivo com registros inválidos** (`CSV_PATH=src/test/resources/csv/amostra_com_erros.csv`):
```
WARN Registro rejeitado (ConversaoException): Registro 2: valor 'abc' inválido na coluna 'Source Port' (For input string: "abc")
WARN Registro rejeitado (ConversaoException): Registro 4: valor 'Phishing' inválido na coluna 'Attack Type' (...)
WARN Registro rejeitado (ValidacaoException): Registro 6: Destination IP Address não é um IPv4 válido (valor: 999.1.1.1); Anomaly Scores deve estar entre 0 e 100 (valor: 150.5)
INFO Importação de ... concluída: 6 lidos, 0 importados, 3 duplicados (ignorados), 3 rejeitados em 69 ms
WARN Relatório de erros gerado em .../relatorios/erros-importacao-20261117-195600-041.csv
```

### Conferência por SQL

```sql
SELECT COUNT(*) AS total, COUNT(DISTINCT hash_registro) AS distintos FROM ataque_cibernetico;  -- 40000 | 40000
SELECT tipo_ataque, COUNT(*) FROM ataque_cibernetico GROUP BY tipo_ataque;
SELECT nivel_severidade, COUNT(*) FROM ataque_cibernetico GROUP BY nivel_severidade;
SELECT * FROM ataque_cibernetico ORDER BY id LIMIT 5;
```

## Tratamento de falhas e relatório de erros (etapa 08)

| Situação | Comportamento |
|---|---|
| Valor que não converte (número, data, enum) | `ConversaoException`; o registro é rejeitado e a importação continua |
| Regra de negócio violada (IP, porta, pontuação, obrigatórios) | `ValidacaoException`; o registro é rejeitado e a importação continua |
| Erro ao gravar um lote no banco | O lote é regravado um a um; só o registro com problema é rejeitado (`PersistenciaException`) |
| Arquivo ausente, cabeçalho errado ou CSV corrompido | `CsvLeituraException`; a leitura para, mas o que já foi lido é gravado e o resultado indica `concluida = false` |

Saídas:
- **Relatório de erros:** `relatorios/erros-importacao-<data-hora>.csv`, com as colunas `registro,tipo,coluna,valor,mensagem`. Só é gerado quando há erros.
- **Log:** console e `logs/importacao.log`. Cada rejeição gera um `WARN`, falhas graves geram um `ERROR` e o resumo sai em `INFO`.

## Idempotência (etapa 09)

Cada registro recebe um `hash_registro` (SHA-256 das 25 colunas), calculado em `AtaqueCibernetico.calcularHash()`.

- Antes de gravar cada lote, a importação consulta quais hashes já existem e descarta esses registros. Eles são contados como *duplicados* e não como erro.
- Registros repetidos dentro do próprio arquivo também são descartados.
- A restrição `UNIQUE (hash_registro)` (`uk_ataque_cibernetico_hash`) garante no banco que não haverá duplicidade, mesmo com inserções feitas direto por SQL ou com duas importações em paralelo.

Com isso, a importação pode ser reexecutada a qualquer momento. Depois de uma falha no meio do arquivo, basta rodar de novo: só os registros que faltaram serão gravados.

## Testes (etapa 10)

```bash
./mvnw test
```

Os testes usam H2 em memória e não precisam do PostgreSQL.

| Classe | O que verifica |
|---|---|
| `LeitorCsvAtaquesTest` | Contagem de registros (e não de linhas), leitura das 25 colunas, arquivo ausente, cabeçalho inválido |
| `ConversorAtaqueCiberneticoTest` | Conversão campo a campo e erros de conversão |
| `AtaqueCiberneticoValidadorTest` | Regras de validação |
| `AtaqueCiberneticoTest` | Hash de idempotência |
| `ImportacaoCsvServiceTest` | Persistência, rejeições, relatório de erros, falha no banco, CSV corrompido, reimportação sem duplicar |
| `ProcessoCompletoTest` | Sobe a aplicação inteira, importa na inicialização e reexecuta sem duplicar |
| `DatasetCompletoTest` | Os 40.000 registros do dataset real são válidos (só roda se o CSV estiver em `data/`) |

## Etapas × código

| Etapa | O que foi feito | Onde |
|-------|-----------------|------|
| 01 | Projeto Java 25 + Maven + Spring Boot | `pom.xml` |
| 02 | Classe `AtaqueCibernetico` com as 25 colunas e enums dos campos categóricos | `model/`, `model/enums/` |
| 03 | Leitura com Apache Commons CSV e contagem de registros | `csv/LeitorCsvAtaques` |
| 04 | Conversão `CSVRecord` → objeto via construtor, com atributos encapsulados | `csv/ConversorAtaqueCibernetico` |
| 05 | Interface `Validador`, classe abstrata `ValidadorAbstrato`, exceção abstrata `ImportacaoException` | `validacao/`, `exception/` |
| 06 | Mapeamento JPA/Hibernate para PostgreSQL | `AtaqueCibernetico` (`@Entity`), `application.yaml` |
| 07 | Persistência em lotes com Spring Data JPA | `repository/`, `service/ImportacaoCsvService` |
| 08 | Rejeição sem interromper, fallback por registro, relatório CSV e logs | `service/RelatorioErrosImportacao`, `exception/PersistenciaException` |
| 09 | Hash SHA-256 por registro, restrição UNIQUE e descarte de duplicados | `AtaqueCibernetico.calcularHash()`, `AtaqueCiberneticoRepository` |
| 10 | Testes unitários, de integração e ponta a ponta; esta documentação | `src/test/`, `README.md` |
