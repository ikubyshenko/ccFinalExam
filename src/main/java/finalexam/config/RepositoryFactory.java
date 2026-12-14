package finalexam.config;

import finalexam.repository.LoanApplicationRepository;
import finalexam.repository.postgres.PostgresLoanApplicationRepository;
import finalexam.repository.mongodb.MongoLoanApplicationRepository;

import java.util.Locale;

/** Selects a storage adapter from DB_TYPE without changing the service layer. */
public final class RepositoryFactory {
    private RepositoryFactory() {
    }

    public static LoanApplicationRepository fromEnvironment() {
        String databaseType = Environment.getOrDefault("DB_TYPE", "postgres").strip().toLowerCase(Locale.ROOT);
        return switch (databaseType) {
            case "postgres" -> {
                PostgresSettings settings = PostgresSettings.fromEnvironment();
                yield new PostgresLoanApplicationRepository(
                        settings.url(), settings.username(), settings.password()
                );
            }
            case "mongodb" -> {
                MongoSettings settings = MongoSettings.fromEnvironment();
                yield new MongoLoanApplicationRepository(
                        settings.uri(), settings.database(), settings.collection()
                );
            }
            default -> throw new IllegalArgumentException(
                    "Unsupported DB_TYPE '" + databaseType + "'. Use 'postgres' or 'mongodb'."
            );
        };
    }
}
