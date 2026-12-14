# Deployment Diagram

```mermaid
flowchart LR
    subgraph local[Local development machine]
        operator[Bank employee]
        browser[Browser<br/>HTML + CSS + JavaScript]
        node[Node.js server<br/>REST API + static files<br/>localhost:3000]
        java[Java CLI<br/>Main + LoanApplicationService]
        factory[RepositoryFactory<br/>DB_TYPE selector]
        pgRepo[PostgresLoanApplicationRepository]
        mongoRepo[MongoLoanApplicationRepository]
        postgres[(PostgreSQL service<br/>localhost:5432)]
        pgdata[(PostgreSQL data directory)]
        mongodb[(MongoDB service<br/>localhost:27017)]
        mongodata[(MongoDB data directory)]
    end

    operator --> browser
    browser <-->|HTTP| node
    node -->|SQL via pg pool| postgres
    java --> factory
    factory -->|DB_TYPE=postgres| pgRepo
    factory -->|DB_TYPE=mongodb| mongoRepo
    pgRepo -->|JDBC| postgres
    mongoRepo -->|MongoDB Java Driver| mongodb
    postgres --- pgdata
    mongodb --- mongodata
```

The browser, Java CLI, Node.js server and both database services run on the same local development machine. PostgreSQL and MongoDB store their files in data directories selected during their local installation. The Node.js web service always uses PostgreSQL; the Java CLI chooses either database through `DB_TYPE`.
