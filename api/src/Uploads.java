import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.sas.BlobSasPermission;
import com.azure.storage.blob.sas.BlobServiceSasSignatureValues;
import io.javalin.Javalin;
import io.javalin.http.Context;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

// Upload plików do Azure Blob Storage.
// Backend nie przyjmuje pliku — wydaje krótkotrwały link SAS, a przeglądarka wysyła plik prosto do magazynu.
public class Uploads {

    private static final List<String> ALLOWED = List.of(".jpg", ".jpeg", ".png", ".pdf");

    public static void createUploadRouter(Javalin app, String connectionString, String containerName, String publicBlobBase) {
        app.post("/api/uploads/sas", ctx -> sas(ctx, connectionString, containerName, publicBlobBase));
    }

    private static void sas(Context ctx, String connectionString, String containerName, String publicBlobBase) {
        if (connectionString == null || connectionString.isBlank()) {
            ctx.status(503).json(Map.of("error", "Magazyn plików nie jest skonfigurowany"));
            return;
        }
        Map<String, Object> body = App.readBody(ctx);
        Object fileNameRaw = body.get("fileName");
        String ext = extension(fileNameRaw == null ? "" : String.valueOf(fileNameRaw));
        if (!ALLOWED.contains(ext)) {
            ctx.status(400).json(Map.of("error", "Dozwolone pliki: " + String.join(", ", ALLOWED)));
            return;
        }
        Auth.User user = ctx.attribute("user");
        String blobName = user.uid + "/" + UUID.randomUUID() + ext;
        BlobContainerClient container = new BlobServiceClientBuilder()
                .connectionString(connectionString)
                .buildClient()
                .getBlobContainerClient(containerName == null || containerName.isBlank() ? "uploads" : containerName);
        container.createIfNotExists();
        BlobClient blob = container.getBlobClient(blobName);
        BlobSasPermission permission = new BlobSasPermission().setCreatePermission(true).setWritePermission(true);
        BlobServiceSasSignatureValues values = new BlobServiceSasSignatureValues(OffsetDateTime.now().plusMinutes(10), permission);
        Object contentType = body.get("contentType");
        if (contentType != null && !String.valueOf(contentType).isBlank()) {
            values.setContentType(String.valueOf(contentType));
        }
        String sas = blob.generateSas(values);
        String uploadUrl = blob.getBlobUrl();
        uploadUrl = uploadUrl + (uploadUrl.contains("?") ? "&" : "?") + sas;
        ctx.json(Map.of("uploadUrl", rewriteHost(uploadUrl, publicBlobBase), "blobName", blobName));
    }

    static String extension(String fileName) {
        int slash = Math.max(fileName.lastIndexOf('/'), fileName.lastIndexOf('\\'));
        String base = fileName.substring(slash + 1);
        int dot = base.lastIndexOf('.');
        if (dot <= 0) return "";
        return base.substring(dot).toLowerCase(Locale.ROOT);
    }

    static String rewriteHost(String uploadUrl, String publicBlobBase) {
        if (publicBlobBase == null || publicBlobBase.isBlank()) return uploadUrl;
        try {
            URI url = URI.create(uploadUrl);
            URI base = URI.create(publicBlobBase);
            return new URI(base.getScheme(), url.getUserInfo(), base.getHost(), base.getPort(),
                    url.getPath(), url.getQuery(), url.getFragment()).toString();
        } catch (Exception err) {
            throw new IllegalArgumentException("Nieprawidłowy adres magazynu", err);
        }
    }
}
