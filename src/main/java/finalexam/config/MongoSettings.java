package finalexam.config;

/** MongoDB connection settings read from the process environment or project .env file. */
public record MongoSettings(String uri, String database, String collection) {
    public static MongoSettings fromEnvironment() {
        return new MongoSettings(
                Environment.getOrDefault("MONGODB_URI", "mongodb://localhost:27017"),
                Environment.getOrDefault("MONGODB_DATABASE", "loan_applications"),
                Environment.getOrDefault("MONGODB_COLLECTION", "loan_applications")
        );
    }
}
