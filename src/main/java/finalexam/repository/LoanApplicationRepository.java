package finalexam.repository;

import finalexam.domain.LoanApplication;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Storage contract shared by the PostgreSQL and MongoDB adapters. */
public interface LoanApplicationRepository extends AutoCloseable {
    LoanApplication create(LoanApplication application);

    Optional<LoanApplication> findById(UUID id);

    List<LoanApplication> findAll();

    Optional<LoanApplication> update(LoanApplication application);

    boolean deleteById(UUID id);

    /** Closes resources held by adapters that maintain a client connection. */
    @Override
    default void close() {
        // JDBC adapter opens and closes a connection for each operation.
    }
}
