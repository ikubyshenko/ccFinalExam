package finalexam.repository.mongodb;

import com.mongodb.MongoException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import finalexam.domain.LoanApplication;
import finalexam.domain.LoanStatus;
import finalexam.repository.LoanApplicationRepository;
import finalexam.repository.RepositoryException;
import org.bson.Document;
import org.bson.types.Decimal128;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;
import static com.mongodb.client.model.Sorts.descending;

/** MongoDB implementation of the loan application repository. */
public final class MongoLoanApplicationRepository implements LoanApplicationRepository {
    private final MongoClient client;
    private final MongoCollection<Document> collection;

    public MongoLoanApplicationRepository(String uri, String database, String collectionName) {
        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("uri is required");
        }
        if (database == null || database.isBlank()) {
            throw new IllegalArgumentException("database is required");
        }
        if (collectionName == null || collectionName.isBlank()) {
            throw new IllegalArgumentException("collectionName is required");
        }
        this.client = MongoClients.create(uri.strip());
        this.collection = client.getDatabase(database.strip()).getCollection(collectionName.strip());
    }

    @Override
    public LoanApplication create(LoanApplication application) {
        try {
            collection.insertOne(toDocument(application));
            return application;
        } catch (MongoException exception) {
            throw storageFailure("create loan application", exception);
        }
    }

    @Override
    public Optional<LoanApplication> findById(UUID id) {
        try {
            Document document = collection.find(eq("_id", id.toString())).first();
            return Optional.ofNullable(document).map(MongoLoanApplicationRepository::fromDocument);
        } catch (MongoException exception) {
            throw storageFailure("find loan application", exception);
        }
    }

    @Override
    public List<LoanApplication> findAll() {
        try {
            List<LoanApplication> applications = new ArrayList<>();
            for (Document document : collection.find().sort(descending("createdAt"))) {
                applications.add(fromDocument(document));
            }
            return List.copyOf(applications);
        } catch (MongoException exception) {
            throw storageFailure("list loan applications", exception);
        }
    }

    @Override
    public Optional<LoanApplication> update(LoanApplication application) {
        try {
            var result = collection.replaceOne(eq("_id", application.id().toString()), toDocument(application));
            return result.getMatchedCount() == 0 ? Optional.empty() : Optional.of(application);
        } catch (MongoException exception) {
            throw storageFailure("update loan application", exception);
        }
    }

    @Override
    public boolean deleteById(UUID id) {
        try {
            return collection.deleteOne(eq("_id", id.toString())).getDeletedCount() == 1;
        } catch (MongoException exception) {
            throw storageFailure("delete loan application", exception);
        }
    }

    @Override
    public void close() {
        client.close();
    }

    private static Document toDocument(LoanApplication application) {
        return new Document("_id", application.id().toString())
                .append("id", application.id().toString())
                .append("applicantName", application.applicantName())
                .append("applicantEmail", application.applicantEmail())
                .append("requestedAmount", new Decimal128(application.requestedAmount()))
                .append("annualIncome", new Decimal128(application.annualIncome()))
                .append("purpose", application.purpose())
                .append("status", application.status().name())
                .append("createdAt", Date.from(application.createdAt()));
    }

    private static LoanApplication fromDocument(Document document) {
        return new LoanApplication(
                UUID.fromString(document.getString("id")),
                document.getString("applicantName"),
                document.getString("applicantEmail"),
                document.get("requestedAmount", Decimal128.class).bigDecimalValue(),
                document.get("annualIncome", Decimal128.class).bigDecimalValue(),
                document.getString("purpose"),
                LoanStatus.valueOf(document.getString("status")),
                document.getDate("createdAt").toInstant()
        );
    }

    private static RepositoryException storageFailure(String operation, MongoException cause) {
        return new RepositoryException("Could not " + operation + ". Check the MongoDB connection and collection.", cause);
    }
}
