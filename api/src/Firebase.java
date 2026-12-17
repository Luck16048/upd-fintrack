import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

// Wspólna inicjalizacja Firebase Admin SDK.
// Lokalnie (emulator): FIREBASE_PROJECT_ID + FIRESTORE_EMULATOR_HOST / FIREBASE_AUTH_EMULATOR_HOST.
// W chmurze: FIREBASE_SERVICE_ACCOUNT = zawartość pliku JSON konta usługi.
public class Firebase {

    public static void ensureFirebase() {
        if (!FirebaseApp.getApps().isEmpty()) return;
        synchronized (Firebase.class) {
            if (!FirebaseApp.getApps().isEmpty()) return;
            try {
                String projectId = System.getenv().getOrDefault("FIREBASE_PROJECT_ID", "demo-upd");
                String serviceAccount = System.getenv("FIREBASE_SERVICE_ACCOUNT");
                FirebaseOptions.Builder builder = FirebaseOptions.builder();
                if (serviceAccount != null && !serviceAccount.isBlank()) {
                    builder.setCredentials(GoogleCredentials.fromStream(
                            new ByteArrayInputStream(serviceAccount.getBytes(StandardCharsets.UTF_8))));
                } else {
                    builder.setProjectId(projectId);
                    builder.setCredentials(GoogleCredentials.create(
                            new AccessToken("owner", Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))));
                }
                FirebaseApp.initializeApp(builder.build());
            } catch (Exception err) {
                throw new IllegalStateException("Nie udało się zainicjować Firebase", err);
            }
        }
    }
}
