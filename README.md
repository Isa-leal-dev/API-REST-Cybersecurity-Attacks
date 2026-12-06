# Ataques Cibernéticos: CSV → PostgreSQL → API REST → Web

Os dois projetos da disciplina, entregues como uma única aplicação Spring Boot (Java 25, Maven) na pasta [`projetoapijava/`](projetoapijava/):

| Projeto | Entrega |
|---|---|
| **1. CSV para Banco de Dados** | Importa o dataset [Cyber Security Attacks (Kaggle)](https://www.kaggle.com/datasets/teamincribo/cyber-security-attacks?select=cybersecurity_attacks.csv) (40.000 registros, 25 colunas), valida os registros, grava no PostgreSQL, gera relatório de erros e não duplica dados ao reimportar. |
| **2. API REST e Aplicação Web** | API para consultar, filtrar e gerenciar esses dados: CRUD com exclusão lógica, filtros combinados, paginação, estatísticas, Spring Security com JWT, erros HTTP padronizados, relatórios assíncronos, mensagens em pt-BR e en, OpenAPI e uma página web que consome a API. |

## Início rápido

Pré-requisitos: JDK 25 ou superior, PostgreSQL em `localhost:5432` e o arquivo `cybersecurity_attacks.csv` baixado do Kaggle.

```bash
cd projetoapijava
createdb -h localhost -U postgres cyberattacks
mkdir -p data && mv ~/Downloads/cybersecurity_attacks.csv data/
cp .env.example .env      # preencha as senhas e o JWT_SEGREDO (openssl rand -hex 32)
./mvnw spring-boot:run
```

Depois abra:
- http://localhost:8080/ para a página web;
- http://localhost:8080/swagger-ui.html para a documentação OpenAPI.

Para rodar os testes (73, com H2 em memória, sem precisar do PostgreSQL):

```bash
cd projetoapijava && ./mvnw test
```

## Documentação

Tudo está em [`projetoapijava/README.md`](projetoapijava/README.md):
- [como rodar e configurar](projetoapijava/README.md#como-rodar);
- [demonstração com `curl`](projetoapijava/README.md#demonstração-rápida);
- [etapas do Projeto 1](projetoapijava/README.md#projeto-1-importação-do-csv), com as consultas SQL de conferência;
- [etapas do Projeto 2](projetoapijava/README.md#projeto-2-api-rest-e-página-web), com os endpoints e a autenticação;
- [testes](projetoapijava/README.md#testes) e [estrutura do código](projetoapijava/README.md#estrutura-do-código).

A especificação OpenAPI também está versionada em [`projetoapijava/docs/openapi.json`](projetoapijava/docs/openapi.json).

---

## 👩‍💻 Autores

Desenvolvido por Fernanda Naomi, Isabela Leal, Gabriela Reis e Henrique Morato.
