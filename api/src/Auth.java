import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.HttpResponseException;

// Uwierzytelnianie tokenem Firebase (nagłówek Authorization: Bearer ...).
// Rola użytkownika pochodzi z custom claim "role".
public class Auth {

    public static void authenticate(Context ctx) {
        String header = ctx.header("Authorization");
        if (header == null || !header.matches("Bearer .+")) {
            throw new HttpResponseException(401, "Brak tokenu");
        }
        try {
            Firebase.ensureFirebase();
            var decoded = com.google.firebase.auth.FirebaseAuth.getInstance().verifyIdToken(header.substring("Bearer ".length()));
            Object role = decoded.getClaims().get("role");
            ctx.attribute("user", new User(decoded.getUid(), decoded.getEmail(), role == null ? "user" : role.toString()));
        } catch (HttpResponseException err) {
            throw err;
        } catch (Exception err) {
            throw new HttpResponseException(401, "Nieprawidłowy lub wygasły token");
        }
    }

    // Tryb deweloperski (AUTH_ENABLED=false): każde żądanie traktowane jak administrator.
    public static void devUser(Context ctx) {
        ctx.attribute("user", new User("dev-user", "dev@localhost", "admin"));
    }

    public static Handler requireRole(String role) {
        return ctx -> {
            User user = ctx.attribute("user");
            if (user == null || !role.equals(user.role)) {
                throw new HttpResponseException(403, "Brak uprawnień");
            }
        };
    }

    public static class User {
        public final String uid;
        public final String email;
        public final String role;

        public User(String uid, String email, String role) {
            this.uid = uid;
            this.email = email;
            this.role = role;
        }
    }
}
