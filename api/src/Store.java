
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.firebase.cloud.FirestoreClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
//Dodaję komentarz
public abstract class Store {

    private static final DateTimeFormatter ISO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                    .withZone(ZoneOffset.UTC);

    public final String kind;

    protected Store(String kind) {
        this.kind = kind;
    }

    public abstract List<Transaction> list(Auth.User user);

    public abstract Transaction get(String id);

    public abstract Transaction create(
            String title,
            BigDecimal amount,
            String category,
            LocalDate date,
            String ownerId
    );

    public abstract void remove(String id);

    public static Store createStore() {
        return "firestore".equals(System.getenv("STORE"))
                ? createFirestoreStore()
                : createMemoryStore();
    }

    public static Store createMemoryStore() {
        return new MemoryStore();
    }

    public static Store createFirestoreStore() {
        String name = System.getenv("FIRESTORE_COLLECTION");
        return new FirestoreStore(
                name == null || name.isBlank() ? "transactions" : name
        );
    }

    static String now() {
        return ISO.format(Instant.now());
    }

    static boolean visible(Auth.User user, Transaction transaction) {
        return "admin".equals(user.role)
                || transaction.ownerId.equals(user.uid);
    }

    public static class Transaction {
        public String id;
        public String title;
        public BigDecimal amount;
        public String category;
        public LocalDate date;
        public String ownerId;
        public String createdAt;

        public Transaction(
                String id,
                String title,
                BigDecimal amount,
                String category,
                LocalDate date,
                String ownerId,
                String createdAt
        ) {
            this.id = id;
            this.title = title;
            this.amount = amount;
            this.category = category;
            this.date = date;
            this.ownerId = ownerId;
            this.createdAt = createdAt;
        }
    }

    private static final class MemoryStore extends Store {

        private final Map<String, Transaction> transactions =
                new ConcurrentHashMap<>();

        MemoryStore() {
            super("memory");
        }

        public List<Transaction> list(Auth.User user) {
            return transactions.values().stream()
                    .filter(transaction -> visible(user, transaction))
                    .sorted(Comparator.comparing(
                            (Transaction transaction) -> transaction.createdAt
                    ).reversed())
                    .toList();
        }

        public Transaction get(String id) {
            return transactions.get(id);
        }

        public Transaction create(
                String title,
                BigDecimal amount,
                String category,
                LocalDate date,
                String ownerId
        ) {
            Transaction transaction = new Transaction(
                    UUID.randomUUID().toString(),
                    title,
                    amount,
                    category,
                    date,
                    ownerId,
                    now()
            );

            transactions.put(transaction.id, transaction);
            return transaction;
        }

        public void remove(String id) {
            transactions.remove(id);
        }
    }

    private static final class FirestoreStore extends Store {

        private final String collectionName;
        private Firestore db;

        FirestoreStore(String collectionName) {
            super("firestore");
            this.collectionName = collectionName;
        }

        private com.google.cloud.firestore.CollectionReference collection() {
            if (db == null) {
                Firebase.ensureFirebase();
                db = FirestoreClient.getFirestore();
            }
            return db.collection(collectionName);
        }

        public List<Transaction> list(Auth.User user) {
            Query query = "admin".equals(user.role)
                    ? collection()
                    : collection().whereEqualTo("ownerId", user.uid);

            List<Transaction> found = new ArrayList<>();

            for (var doc : await(query.limit(200).get()).getDocuments()) {
                found.add(toTransaction(doc.getId(), doc.getData()));
            }

            found.sort(Comparator.comparing(
                    (Transaction transaction) -> transaction.createdAt
            ).reversed());

            return found;
        }

        public Transaction get(String id) {
            var doc = await(collection().document(id).get());

            if (!doc.exists() || doc.getData() == null) {
                return null;
            }

            return toTransaction(doc.getId(), doc.getData());
        }

        public Transaction create(
                String title,
                BigDecimal amount,
                String category,
                LocalDate date,
                String ownerId
        ) {
            String createdAt = now();

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("title", title);
            data.put("amount", amount.toPlainString());
            data.put("category", category);
            data.put("date", date.toString());
            data.put("ownerId", ownerId);
            data.put("createdAt", createdAt);

            String id = await(collection().add(data)).getId();

            return new Transaction(
                    id,
                    title,
                    amount,
                    category,
                    date,
                    ownerId,
                    createdAt
            );
        }

        public void remove(String id) {
            await(collection().document(id).delete());
        }

        private static Transaction toTransaction(
                String id,
                Map<String, Object> data
        ) {
            return new Transaction(
                    id,
                    text(data.get("title")),
                    new BigDecimal(text(data.get("amount"))),
                    text(data.get("category")),
                    LocalDate.parse(text(data.get("date"))),
                    text(data.get("ownerId")),
                    text(data.get("createdAt"))
            );
        }

        private static String text(Object value) {
            return value == null ? "" : value.toString();
        }

        private static <T> T await(ApiFuture<T> future) {
            try {
                return future.get();
            } catch (InterruptedException err) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(err);
            } catch (ExecutionException err) {
                Throwable cause = err.getCause() == null
                        ? err
                        : err.getCause();

                if (cause instanceof RuntimeException runtime) {
                    throw runtime;
                }

                throw new IllegalStateException(cause);
            }
        }
    }
}
