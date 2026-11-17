# Projeto 1 — CSV para Banco de Dados

Importa o dataset [Cyber Security Attacks (Kaggle)](https://www.kaggle.com/datasets/teamincribo/cyber-security-attacks?select=cybersecurity_attacks.csv)
(40.000 registros, 25 colunas) para o PostgreSQL usando Java 25, Spring Boot, Apache Commons CSV e Spring Data JPA.

## Pré-requisitos

- JDK 25+ e Maven (ou use o `./mvnw` incluído)
- PostgreSQL rodando em `localhost:5432`
- Arquivo `cybersecurity_attacks.csv` em `data/` (baixe do Kaggle; ele não é versionado)

```bash
createdb -h localhost -U postgres cyberattacks
mkdir -p data && mv ~/Downloads/cybersecurity_attacks.csv data/
```

## Executar

```bash
./mvnw spring-boot:run
```

Na primeira execução a tabela `ataque_cibernetico` é criada (Hibernate `ddl-auto: update`) e o CSV é importado.
Se a tabela já tiver dados, a importação é ignorada.

Variáveis de ambiente (opcionais):

| Variável       | Padrão                                              |
|----------------|-----------------------------------------------------|
| `DB_URL`       | `jdbc:postgresql://localhost:5432/cyberattacks?...` |
| `DB_USER`      | `postgres`                                          |
| `DB_PASSWORD`  | `postgres`                                          |
| `CSV_PATH`     | `data/cybersecurity_attacks.csv`                    |
| `IMPORTAR_CSV` | `true`                                              |

## Testes

```bash
./mvnw test
```

Os testes usam H2 em memória (não precisam do PostgreSQL). O `DatasetCompletoTest` só roda se o CSV
completo estiver em `data/` e confirma os 40.000 registros válidos.

## Conferência por SQL (etapa 07)

```sql
SELECT COUNT(*) FROM ataque_cibernetico;                                   -- 40000
SELECT tipo_ataque, COUNT(*) FROM ataque_cibernetico GROUP BY tipo_ataque;
SELECT nivel_severidade, COUNT(*) FROM ataque_cibernetico GROUP BY nivel_severidade;
SELECT * FROM ataque_cibernetico ORDER BY id LIMIT 5;
```

## Etapas × código

| Etapa | O que foi feito | Onde |
|-------|-----------------|------|
| 01 | Projeto Java 25 + Maven + Spring Boot | `pom.xml` |
| 02 | Classe `AtaqueCibernetico` com as 25 colunas + enums dos campos categóricos | `model/`, `model/enums/` |
| 03 | Leitura com Apache Commons CSV e contagem de registros (não de linhas: há payloads com quebra de linha) | `csv/LeitorCsvAtaques` |
| 04 | Conversão `CSVRecord` → objeto via construtor; atributos privados com getters/setters | `csv/ConversorAtaqueCibernetico` |
| 05 | Interface `Validador`, classe abstrata `ValidadorAbstrato`, exceção abstrata `ImportacaoException` e subclasses | `validacao/`, `exception/` |
| 06 | Mapeamento JPA/Hibernate para PostgreSQL | `AtaqueCibernetico` (`@Entity`), `application.yaml` |
| 07 | Persistência em lotes com Spring Data JPA | `repository/`, `service/ImportacaoCsvService`, `config/ImportacaoInicialRunner` |
