package finalexam.repository.postgres;

import finalexam.domain.LoanApplication;
import finalexam.domain.LoanStatus;
import finalexam.repository.LoanApplicationRepository;
import finalexam.repository.RepositoryException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** PostgreSQL JDBC implementation of the loan application repository. */
public final class PostgresLoanApplicationRepository implements LoanApplicationRepository {
    private static final String COLUMNS = "id, applicant_name, applicant_email, requested_amount, "
            + "annual_income, purpose, status, created_at";

    private final String url;
    private final String username;
    private final String password;

    public PostgresLoanApplicationRepository(String url, String username, String password) {
        this.url = requireText(url, "url");
        this.username = requireText(username, "username");
        this.password = password == null ? "" : password;
    }

    @Override
    public LoanApplication create(LoanApplication application) {
        String sql = """
                INSERT INTO loan_applications (
                    id, applicant_name, applicant_email, requested_amount,
                    annual_income, purpose, status, created_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING %s
                """.formatted(COLUMNS);
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindApplication(statement, application, false);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new RepositoryException(
                            "PostgreSQL did not return the created loan application.",
                            new SQLException("INSERT returned no row")
                    );
                }
                return map(resultSet);
            }
        } catch (SQLException exception) {
            throw storageFailure("create loan application", exception);
        }
    }

    @Override
    public Optional<LoanApplication> findById(UUID id) {
        String sql = "SELECT " + COLUMNS + " FROM loan_applications WHERE id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw storageFailure("find loan application", exception);
        }
    }

    @Override
    public List<LoanApplication> findAll() {
        String sql = "SELECT " + COLUMNS + " FROM loan_applications ORDER BY created_at DESC, id";
        List<LoanApplication> applications = new ArrayList<>();
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                applications.add(map(resultSet));
            }
            return List.copyOf(applications);
        } catch (SQLException exception) {
            throw storageFailure("list loan applications", exception);
        }
    }

    @Override
    public Optional<LoanApplication> update(LoanApplication application) {
        String sql = """
                UPDATE loan_applications
                SET applicant_name = ?, applicant_email = ?, requested_amount = ?,
                    annual_income = ?, purpose = ?, status = ?, created_at = ?
                WHERE id = ?
                RETURNING %s
                """.formatted(COLUMNS);
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindApplication(statement, application, true);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(map(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw storageFailure("update loan application", exception);
        }
    }

    @Override
    public boolean deleteById(UUID id) {
        String sql = "DELETE FROM loan_applications WHERE id = ?";
        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw storageFailure("delete loan application", exception);
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(url, username, password);
    }

    private static void bindApplication(
            PreparedStatement statement,
            LoanApplication application,
            boolean isUpdate
    ) throws SQLException {
        int index = 1;
        if (!isUpdate) {
            statement.setObject(index++, application.id());
        }
        statement.setString(index++, application.applicantName());
        statement.setString(index++, application.applicantEmail());
        statement.setBigDecimal(index++, application.requestedAmount());
        statement.setBigDecimal(index++, application.annualIncome());
        statement.setString(index++, application.purpose());
        statement.setString(index++, application.status().name());
        statement.setObject(index++, application.createdAt().atOffset(ZoneOffset.UTC));
        if (isUpdate) {
            statement.setObject(index, application.id());
        }
    }

    private static LoanApplication map(ResultSet resultSet) throws SQLException {
        OffsetDateTime createdAt = resultSet.getObject("created_at", OffsetDateTime.class);
        return new LoanApplication(
                resultSet.getObject("id", UUID.class),
                resultSet.getString("applicant_name"),
                resultSet.getString("applicant_email"),
                resultSet.getBigDecimal("requested_amount"),
                resultSet.getBigDecimal("annual_income"),
                resultSet.getString("purpose"),
                LoanStatus.valueOf(resultSet.getString("status")),
                createdAt.toInstant()
        );
    }

    private static RepositoryException storageFailure(String operation, SQLException cause) {
        return new RepositoryException("Could not " + operation + ". Check the PostgreSQL connection and schema.", cause);
    }

    private static String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
        return value.strip();
    }
}
