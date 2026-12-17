import io.javalin.Javalin;

// Odpowiednik server.js: tworzy aplikację i nasłuchuje na PORT (domyślnie 8080).
public class Server {

    public static void main(String[] args) {
        int port = port();
        Javalin app = App.createApp();
        app.start(port);
        System.out.println("{\"level\":\"info\",\"msg\":\"API started\",\"port\":" + port + "}");
    }

    private static int port() {
        String raw = System.getenv("PORT");
        if (raw == null || raw.isBlank()) return 8080;
        return Integer.parseInt(raw);
    }
}
