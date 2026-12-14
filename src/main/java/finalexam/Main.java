package finalexam;

import finalexam.config.RepositoryFactory;
import finalexam.domain.LoanApplication;
import finalexam.domain.LoanStatus;
import finalexam.repository.LoanApplicationRepository;
import finalexam.repository.RepositoryException;
import finalexam.service.LoanApplicationService;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Scanner;
import java.util.UUID;

/** Small command-line client for exercising CRUD operations against the selected database. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        try (LoanApplicationRepository repository = RepositoryFactory.fromEnvironment()) {
            runMenu(new LoanApplicationService(repository));
        } catch (IllegalStateException | IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
        }
    }

    private static void runMenu(LoanApplicationService service) {
        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                String databaseType = System.getenv().getOrDefault("DB_TYPE", "postgres");
                System.out.println("\nLoan Applications — " + databaseType.toUpperCase());
                System.out.println("1. List applications");
                System.out.println("2. View application by ID");
                System.out.println("3. Create application");
                System.out.println("4. Update application");
                System.out.println("5. Delete application");
                System.out.println("0. Exit");
                System.out.print("Choose an action: ");

                String choice = scanner.nextLine().strip();
                try {
                    switch (choice) {
                        case "1" -> listApplications(service);
                        case "2" -> showApplication(scanner, service);
                        case "3" -> createApplication(scanner, service);
                        case "4" -> updateApplication(scanner, service);
                        case "5" -> deleteApplication(scanner, service);
                        case "0" -> { return; }
                        default -> System.out.println("Unknown option.");
                    }
                } catch (IllegalArgumentException | RepositoryException exception) {
                    System.out.println("Operation failed: " + exception.getMessage());
                }
            }
        }
    }

    private static void listApplications(LoanApplicationService service) {
        var applications = service.findAll();
        if (applications.isEmpty()) {
            System.out.println("No loan applications found.");
            return;
        }
        applications.forEach(Main::printApplication);
    }

    private static void showApplication(Scanner scanner, LoanApplicationService service) {
        UUID id = readId(scanner);
        service.findById(id).ifPresentOrElse(
                Main::printApplication,
                () -> System.out.println("Loan application not found.")
        );
    }

    private static void createApplication(Scanner scanner, LoanApplicationService service) {
        LoanApplication created = service.create(
                ask(scanner, "Applicant name"),
                ask(scanner, "Applicant email"),
                new BigDecimal(ask(scanner, "Requested amount")),
                new BigDecimal(ask(scanner, "Annual income")),
                ask(scanner, "Loan purpose")
        );
        System.out.println("Created:");
        printApplication(created);
    }

    private static void updateApplication(Scanner scanner, LoanApplicationService service) {
        UUID id = readId(scanner);
        Optional<LoanApplication> existing = service.findById(id);
        if (existing.isEmpty()) {
            System.out.println("Loan application not found.");
            return;
        }

        LoanApplication current = existing.get();
        String name = ask(scanner, "Applicant name", current.applicantName());
        String email = ask(scanner, "Applicant email", current.applicantEmail());
        BigDecimal amount = new BigDecimal(ask(scanner, "Requested amount", current.requestedAmount().toPlainString()));
        BigDecimal income = new BigDecimal(ask(scanner, "Annual income", current.annualIncome().toPlainString()));
        String purpose = ask(scanner, "Loan purpose", current.purpose());
        LoanStatus status = readStatus(scanner, current.status());

        LoanApplication changed = new LoanApplication(
                current.id(), name, email, amount, income, purpose, status, current.createdAt()
        );
        service.update(changed).ifPresentOrElse(
                application -> {
                    System.out.println("Updated:");
                    printApplication(application);
                },
                () -> System.out.println("Loan application was removed before the update completed.")
        );
    }

    private static void deleteApplication(Scanner scanner, LoanApplicationService service) {
        UUID id = readId(scanner);
        System.out.println(service.deleteById(id) ? "Deleted." : "Loan application not found.");
    }

    private static UUID readId(Scanner scanner) {
        return UUID.fromString(ask(scanner, "Application ID"));
    }

    private static LoanStatus readStatus(Scanner scanner, LoanStatus current) {
        String value = ask(scanner, "Status [SUBMITTED, UNDER_REVIEW, APPROVED, REJECTED]", current.name());
        return LoanStatus.valueOf(value.toUpperCase());
    }

    private static String ask(Scanner scanner, String label) {
        System.out.print(label + ": ");
        return scanner.nextLine().strip();
    }

    private static String ask(Scanner scanner, String label, String defaultValue) {
        System.out.print(label + " [" + defaultValue + "]: ");
        String input = scanner.nextLine().strip();
        return input.isEmpty() ? defaultValue : input;
    }

    private static void printApplication(LoanApplication application) {
        System.out.printf(
                "ID: %s%nApplicant: %s (%s)%nRequested: %s | Annual income: %s%nPurpose: %s%nStatus: %s | Created: %s%n%n",
                application.id(),
                application.applicantName(),
                application.applicantEmail(),
                application.requestedAmount().toPlainString(),
                application.annualIncome().toPlainString(),
                application.purpose(),
                application.status(),
                application.createdAt()
        );
    }
}
