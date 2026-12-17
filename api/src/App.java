import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.HttpResponseException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

// Odpowiednik app.js: trasy, walidacja, log żądania, 404 i 500.
public class App {

    public static Javalin createApp() {
        boolean authEnabled = "true".equals(System.getenv("AUTH_ENABLED"));
        return createApp(Store.createStore(), authEnabled);
    }

    public static Javalin createApp(Store store, boolean authEnabled) {
        return createApp(store, authEnabled, System.getenv("STORAGE_CONNECTION_STRING"));
    }

    public static Javalin createApp(Store store, boolean authEnabled, String storageConnectionString) {
        long startedAt = System.currentTimeMillis();
        Handler auth = authEnabled ? Auth::authenticate : Auth::devUser;

        Javalin app = Javalin.create(config -> {
            config.http.maxRequestSize = 100 * 1024;
            String origins = System.getenv("CORS_ORIGIN");
            config.bundledPlugins.enableCors(cors -> cors.addRule(rule -> {
                if (origins == null || origins.isBlank() || "*".equals(origins.trim())) {
                    rule.anyHost();
                } else {
                    for (String origin : origins.split(",")) {
                        String trimmed = origin.trim();
                        if (!trimmed.isEmpty()) rule.allowHost(trimmed);
                    }
                }
            }));
        });

        // Jedna linia JSON na żądanie (jak console.log w app.js).
        app.before(ctx -> ctx.attribute("start", System.nanoTime()));
        app.after(App::logRequest);

        app.before(ctx -> {
            if (!ctx.method().name().equals("OPTIONS") && ctx.path().startsWith("/api/")) {
                auth.handle(ctx);
            }
        });

        app.get("/health", ctx -> {
            String version = System.getenv("APP_VERSION");
            if (version == null || version.isBlank()) version = "dev";
            long uptimeSeconds = Math.round((System.currentTimeMillis() - startedAt) / 1000.0);
            ctx.json(Map.of(
                    "status", "ok",
                    "version", version,
                    "store", store.kind,
                    "auth", authEnabled,
                    "uptimeSeconds", uptimeSeconds));
        });

        app.get("/api/items", ctx -> {
            Auth.User user = ctx.attribute("user");
            ctx.json(store.list(user));
        });

        app.post("/api/items", ctx -> {
            Map<String, Object> body = readBody(ctx);
            Object titleRaw = body.get("title");
            if (!(titleRaw instanceof String title) || title.trim().isEmpty()) {
                ctx.status(400).json(Map.of("error", "Pole \"title\" jest wymagane"));
                return;
            }
            if (title.length() > 200) {
                ctx.status(400).json(Map.of("error", "Pole \"title\" może mieć najwyżej 200 znaków"));
                return;
            }
            String description;
            if (!body.containsKey("description")) {
                description = "";
            } else {
                description = String.valueOf(body.get("description"));
            }
            if (description.length() > 2000) description = description.substring(0, 2000);
            String fileName = null;
            if (body.containsKey("fileName") && body.get("fileName") != null) {
                fileName = String.valueOf(body.get("fileName"));
            }
            Auth.User user = ctx.attribute("user");
            Store.Item item = store.create(title.trim(), description, fileName, user.uid);
            ctx.status(201).json(item);
        });

        app.delete("/api/items/{id}", ctx -> {
            Store.Item item = store.get(ctx.pathParam("id"));
            if (item == null) {
                ctx.status(404).json(Map.of("error", "Nie znaleziono"));
                return;
            }
            Auth.User user = ctx.attribute("user");
            if (!item.ownerId.equals(user.uid) && !"admin".equals(user.role)) {
                ctx.status(403).json(Map.of("error", "Brak uprawnień"));
                return;
            }
            store.remove(item.id);
            ctx.status(204);
        });

        Uploads.createUploadRouter(app, storageConnectionString,
                envOr("UPLOAD_CONTAINER", "uploads"),
                System.getenv("PUBLIC_BLOB_BASE"));

        app.error(404, ctx -> {
            if (ctx.result() == null) ctx.json(Map.of("error", "Nie znaleziono"));
        });

        app.exception(HttpResponseException.class, (err, ctx) ->
                ctx.status(err.getStatus()).json(Map.of("error", err.getMessage())));

        app.exception(Exception.class, (err, ctx) -> {
            String stack = Arrays.stream(err.getStackTrace()).map(StackTraceElement::toString).collect(Collectors.joining("\n"));
            System.err.println("{\"level\":\"error\",\"msg\":" + js(err.getMessage()) + ",\"stack\":" + js(stack) + "}");
            ctx.status(500).json(Map.of("error", "Błąd serwera"));
        });

        return app;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> readBody(Context ctx) {
        if (ctx.body() == null || ctx.body().isBlank()) return new HashMap<>();
        return ctx.bodyAsClass(Map.class);
    }

    private static void logRequest(Context ctx) {
        Long start = ctx.attribute("start");
        long ms = start == null ? 0 : Math.round((System.nanoTime() - start) / 1_000_000.0);
        System.out.println("{\"level\":\"info\",\"method\":\"" + ctx.method().name()
                + "\",\"path\":\"" + ctx.path()
                + "\",\"status\":" + ctx.status().getCode()
                + ",\"ms\":" + ms + "}");
    }

    private static String envOr(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String js(String value) {
        if (value == null) return "null";
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "\\r").replace("\n", "\\n") + "\"";
    }
}
