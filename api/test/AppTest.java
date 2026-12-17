
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import java.util.Map;
import okhttp3.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Tests for the transactions API.
class AppTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    private static Javalin app() {
        return App.createApp(Store.createMemoryStore(), false);
    }

    @Test
    @DisplayName("GET /health zwraca status ok")
    void health() {
        JavalinTest.test(app(), (server, client) -> {
            Response res = client.get("/health");
            assertEquals(200, res.code());
            assertEquals("ok", json(res).get("status").asText());
        });
    }


    @Test
    @DisplayName("POST /api/transactions tworzy transakcję i GET ją zwraca")
    void postAndGet() {
        JavalinTest.test(app(), (server, client) -> {
            Response created = client.post("/api/transactions", Map.of(
                    "title", "Groceries",
                    "amount", 150.50,
                    "category", "Food",
                    "date", "2026-12-17"
            ));

            assertEquals(201, created.code());

            JsonNode createdJson = json(created);
            assertEquals("Groceries", createdJson.get("title").asText());
            assertEquals("2026-12-17", createdJson.get("date").asText());

            Response list = client.get("/api/transactions");
            assertEquals(200, list.code());
            assertEquals(1, json(list).size());
        });
    }



    @Test
    @DisplayName("POST /api/transactions z kwotą 0 zwraca 400")
    void postWithZeroAmount() {
        JavalinTest.test(app(), (server, client) -> {
            Response res = client.post("/api/transactions", Map.of(
                    "title", "Invalid",
                    "amount", 0,
                    "category", "Food",
                    "date", "2026-12-17"
            ));
            assertEquals(400, res.code());
        });
    }


    @Test
    @DisplayName("POST /api/transactions bez kategorii zwraca 400")
    void postWithoutCategory() {
        JavalinTest.test(app(), (server, client) -> {
            Response res = client.post("/api/transactions", Map.of(
                    "title", "Groceries",
                    "amount", 100,
                    "date", "2026-12-17"
            ));
            assertEquals(400, res.code());
        });
    }


    @Test
    @DisplayName("DELETE nieistniejącej transakcji zwraca 404")
    void deleteMissing() {
        JavalinTest.test(app(), (server, client) -> {
            Response res = client.delete("/api/transactions/nie-ma");
            assertEquals(404, res.code());
        });
    }

    @Test
    @DisplayName("upload bez skonfigurowanego magazynu zwraca 503")
    void uploadWithoutStorage() {
        Javalin app = App.createApp(Store.createMemoryStore(), false, null);
        JavalinTest.test(app, (server, client) -> {
            Response res = client.post("/api/uploads/sas", Map.of("fileName", "a.png"));
            assertEquals(503, res.code());
        });
    }

    @Test
    @DisplayName("z włączonym logowaniem żądanie bez tokenu zwraca 401")
    void authRequired() {
        Javalin app = App.createApp(Store.createMemoryStore(), true);
        JavalinTest.test(app, (server, client) -> {
            Response res = client.get("/api/transactions");
            assertEquals(401, res.code());
        });
    }

    private static JsonNode json(Response res) throws Exception {
        return JSON.readTree(res.body().string());
    }
}
