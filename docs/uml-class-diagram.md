# UML Class Diagram

```mermaid
classDiagram
    class LoanApplication {
        +UUID id
        +String applicantName
        +String applicantEmail
        +BigDecimal requestedAmount
        +BigDecimal annualIncome
        +String purpose
        +LoanStatus status
        +Instant createdAt
    }

    class LoanStatus {
        <<enumeration>>
        SUBMITTED
        UNDER_REVIEW
        APPROVED
        REJECTED
    }

    class LoanApplicationRepository {
        <<interface>>
        +create(application) LoanApplication
        +findById(id) Optional~LoanApplication~
        +findAll() List~LoanApplication~
        +update(application) Optional~LoanApplication~
        +deleteById(id) boolean
        +close() void
    }

    class LoanApplicationService {
        -LoanApplicationRepository repository
        +create(name, email, amount, income, purpose) LoanApplication
        +findById(id) Optional~LoanApplication~
        +findAll() List~LoanApplication~
        +update(application) Optional~LoanApplication~
        +deleteById(id) boolean
    }

    class PostgresLoanApplicationRepository {
        -String url
        -String username
        -String password
    }

    class MongoLoanApplicationRepository {
        -MongoClient client
        -MongoCollection collection
    }

    class RepositoryFactory {
        +fromEnvironment() LoanApplicationRepository
    }

    class PostgresSettings
    class MongoSettings
    class Main

    LoanApplication --> LoanStatus : has status
    LoanApplicationService --> LoanApplicationRepository : depends on
    PostgresLoanApplicationRepository ..|> LoanApplicationRepository
    MongoLoanApplicationRepository ..|> LoanApplicationRepository
    RepositoryFactory ..> PostgresSettings : DB_TYPE=postgres
    RepositoryFactory ..> MongoSettings : DB_TYPE=mongodb
    RepositoryFactory ..> PostgresLoanApplicationRepository : creates
    RepositoryFactory ..> MongoLoanApplicationRepository : creates
    Main ..> RepositoryFactory : selects adapter
    Main ..> LoanApplicationService : starts
```

The two database adapters implement the same repository interface. The service calls that interface and does not depend on PostgreSQL or MongoDB classes.
