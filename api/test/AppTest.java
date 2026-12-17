import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.Javalin;
import io.javalin.testtools.JavalinTest;
import java.util.Map;
import okhttp3.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Odpowiednik test/app.test.js.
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
    @DisplayName("POST /api/items tworzy element i GET go zwraca")
    void postAndGet() {
        JavalinTest.test(app(), (server, client) -> {
            Response created = client.post("/api/items", Map.of("title", "Sala 101"));
            assertEquals(201, created.code());
            assertEquals("Sala 101", json(created).get("title").asText());

            Response list = client.get("/api/items");
            assertEquals(200, list.code());
            assertEquals(1, json(list).size());
        });
    }

    @Test
    @DisplayName("POST /api/items bez tytułu zwraca 400")
    void postWithoutTitle() {
        JavalinTest.test(app(), (server, client) -> {
            Response res = client.post("/api/items", Map.of("description", "brak tytułu"));
            assertEquals(400, res.code());
        });
    }

    @Test
    @DisplayName("DELETE nieistniejącego elementu zwraca 404")
    void deleteMissing() {
        JavalinTest.test(app(), (server, client) -> {
            Response res = client.delete("/api/items/nie-ma");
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
            Response res = client.get("/api/items");
            assertEquals(401, res.code());
        });
    }

    private static JsonNode json(Response res) throws Exception {
        return JSON.readTree(res.body().string());
    }
}
