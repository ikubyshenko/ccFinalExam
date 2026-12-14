package finalexam.service;

import finalexam.domain.LoanApplication;
import finalexam.domain.LoanStatus;
import finalexam.repository.LoanApplicationRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Business-facing operations for loan applications. */
public final class LoanApplicationService {
    private final LoanApplicationRepository repository;

    public LoanApplicationService(LoanApplicationRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
    }

    public LoanApplication create(
            String applicantName,
            String applicantEmail,
            BigDecimal requestedAmount,
            BigDecimal annualIncome,
            String purpose
    ) {
        LoanApplication application = new LoanApplication(
                UUID.randomUUID(),
                applicantName,
                applicantEmail,
                requestedAmount,
                annualIncome,
                purpose,
                LoanStatus.SUBMITTED,
                Instant.now()
        );
        return repository.create(application);
    }

    public Optional<LoanApplication> findById(UUID id) {
        return repository.findById(Objects.requireNonNull(id, "id is required"));
    }

    public List<LoanApplication> findAll() {
        return List.copyOf(repository.findAll());
    }

    public Optional<LoanApplication> update(LoanApplication application) {
        return repository.update(Objects.requireNonNull(application, "application is required"));
    }

    public boolean deleteById(UUID id) {
        return repository.deleteById(Objects.requireNonNull(id, "id is required"));
    }
}
