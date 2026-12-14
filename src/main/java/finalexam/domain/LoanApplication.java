package finalexam.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A loan request submitted by a customer. */
public record LoanApplication(
        UUID id,
        String applicantName,
        String applicantEmail,
        BigDecimal requestedAmount,
        BigDecimal annualIncome,
        String purpose,
        LoanStatus status,
        Instant createdAt
) {
    public LoanApplication {
        Objects.requireNonNull(id, "id is required");
        applicantName = requireText(applicantName, "applicantName");
        applicantEmail = requireText(applicantEmail, "applicantEmail");
        if (!applicantEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("applicantEmail must be a valid email address");
        }
        Objects.requireNonNull(requestedAmount, "requestedAmount is required");
        if (requestedAmount.signum() <= 0) {
            throw new IllegalArgumentException("requestedAmount must be greater than zero");
        }
        Objects.requireNonNull(annualIncome, "annualIncome is required");
        if (annualIncome.signum() < 0) {
            throw new IllegalArgumentException("annualIncome cannot be negative");
        }
        purpose = requireText(purpose, "purpose");
        Objects.requireNonNull(status, "status is required");
        Objects.requireNonNull(createdAt, "createdAt is required");
    }

    private static String requireText(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " is required");
        String normalized = value.strip();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be blank");
        }
        return normalized;
    }
}
