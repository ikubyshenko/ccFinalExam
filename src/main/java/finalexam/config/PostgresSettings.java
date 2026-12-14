package finalexam.config;

/** PostgreSQL connection settings read from the process environment or project .env file. */
public record PostgresSettings(String url, String username, String password) {
    public static PostgresSettings fromEnvironment() {
        String url = Environment.getOrDefault(
                "POSTGRES_URL",
                "jdbc:postgresql://localhost:5432/loan_applications"
        );
        String username = Environment.getOrDefault("POSTGRES_USER", "loan_app");
        String password = Environment.get("POSTGRES_PASSWORD");
        if (password == null) {
            throw new IllegalStateException("Set POSTGRES_PASSWORD in the project .env file or process environment before starting the application.");
        }
        return new PostgresSettings(url, username, password);
    }
}
