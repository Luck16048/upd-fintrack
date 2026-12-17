import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Query;
import com.google.firebase.cloud.FirestoreClient;
import java.time.Instant;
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

// Warstwa danych. STORE=memory (domyślnie) albo STORE=firestore.
public abstract class Store {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
            .withZone(ZoneOffset.UTC);

    public final String kind;

    protected Store(String kind) {
        this.kind = kind;
    }

    public abstract List<Item> list(Auth.User user);

    public abstract Item get(String id);

    public abstract Item create(String title, String description, String fileName, String ownerId);

    public abstract void remove(String id);

    public static Store createStore() {
        return "firestore".equals(System.getenv("STORE")) ? createFirestoreStore() : createMemoryStore();
    }

    public static Store createMemoryStore() {
        return new MemoryStore();
    }

    public static Store createFirestoreStore() {
        String name = System.getenv("FIRESTORE_COLLECTION");
        return new FirestoreStore(name == null || name.isBlank() ? "items" : name);
    }

    static String now() {
        return ISO.format(Instant.now());
    }

    static boolean visible(Auth.User user, Item item) {
        return "admin".equals(user.role) || item.ownerId.equals(user.uid);
    }

    public static class Item {
        public String id;
        public String title;
        public String description;
        public String fileName;
        public String ownerId;
        public String createdAt;

        public Item(String id, String title, String description, String fileName, String ownerId, String createdAt) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.fileName = fileName;
            this.ownerId = ownerId;
            this.createdAt = createdAt;
        }
    }

    private static final class MemoryStore extends Store {
        private final Map<String, Item> items = new ConcurrentHashMap<>();

        MemoryStore() {
            super("memory");
        }

        public List<Item> list(Auth.User user) {
            return items.values().stream()
                    .filter(item -> visible(user, item))
                    .sorted(Comparator.comparing((Item item) -> item.createdAt).reversed())
                    .toList();
        }

        public Item get(String id) {
            return items.get(id);
        }

        public Item create(String title, String description, String fileName, String ownerId) {
            Item item = new Item(UUID.randomUUID().toString(), title, description, fileName, ownerId, now());
            items.put(item.id, item);
            return item;
        }

        public void remove(String id) {
            items.remove(id);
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

        public List<Item> list(Auth.User user) {
            Query query = "admin".equals(user.role) ? collection() : collection().whereEqualTo("ownerId", user.uid);
            List<Item> found = new ArrayList<>();
            for (var doc : await(query.limit(200).get()).getDocuments()) {
                found.add(toItem(doc.getId(), doc.getData()));
            }
            found.sort(Comparator.comparing((Item item) -> item.createdAt).reversed());
            return found;
        }

        public Item get(String id) {
            var doc = await(collection().document(id).get());
            if (!doc.exists() || doc.getData() == null) return null;
            return toItem(doc.getId(), doc.getData());
        }

        public Item create(String title, String description, String fileName, String ownerId) {
            String createdAt = now();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("title", title);
            data.put("description", description);
            if (fileName != null) data.put("fileName", fileName);
            data.put("ownerId", ownerId);
            data.put("createdAt", createdAt);
            String id = await(collection().add(data)).getId();
            return new Item(id, title, description, fileName, ownerId, createdAt);
        }

        public void remove(String id) {
            await(collection().document(id).delete());
        }

        private static Item toItem(String id, Map<String, Object> data) {
            return new Item(
                    id,
                    text(data.get("title")),
                    text(data.get("description")),
                    data.get("fileName") == null ? null : text(data.get("fileName")),
                    text(data.get("ownerId")),
                    text(data.get("createdAt")));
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
                Throwable cause = err.getCause() == null ? err : err.getCause();
                if (cause instanceof RuntimeException runtime) throw runtime;
                throw new IllegalStateException(cause);
            }
        }
    }
}
