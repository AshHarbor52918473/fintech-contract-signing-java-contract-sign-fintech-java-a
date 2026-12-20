import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class InfraiClient {
    private final HttpClient http;
    private final String apiKey;
    private final String baseUrl;

    public InfraiClient() {
        this(System.getenv("INFRAI_API_KEY"), System.getenv().getOrDefault("INFRAI_BASE_URL", "https://api.infrai.cc/v1"));
    }

    InfraiClient(String apiKey, String baseUrl) {
        if (apiKey == null || apiKey.isBlank()) throw new IllegalArgumentException("INFRAI_API_KEY is required");
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
    }

    public String createBucket(String bucket) throws IOException, InterruptedException {
        return request("POST", "/storage/bucket/create", "{\"name\":\"" + json(bucket) + "\"}", null);
    }

    public byte[] sign(byte[] pdf, byte[] cert, byte[] key, String requestId) throws IOException, InterruptedException {
        String body = "{\"pdf\":\"" + b64(pdf) + "\",\"cert_pem\":\"" + json(new String(cert, StandardCharsets.UTF_8)) + "\",\"key_pem\":\"" + json(new String(key, StandardCharsets.UTF_8)) + "\",\"reason\":\"Fintech contract approval\",\"location\":\"Server\",\"retention_days\":30}";
        String envelope = request("POST", "/pdf/sign", body, requestId);
        for (String field : new String[] {"signed_pdf_base64", "pdf_base64", "data_base64", "signed_pdf", "pdf"}) {
            Matcher matcher = Pattern.compile("\\\"" + field + "\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(envelope);
            if (matcher.find()) {
                try { return Base64.getDecoder().decode(matcher.group(1)); }
                catch (IllegalArgumentException e) { throw new IOException("Infrai returned an invalid signed PDF", e); }
            }
        }
        throw new IOException("Infrai sign response did not contain signed PDF data: " + envelope);
    }

    public String put(String bucket, String objectKey, byte[] signedPdf, String requestId) throws IOException, InterruptedException {
        String body = "{\"data_base64\":\"" + b64(signedPdf) + "\"}";
        return request("PUT", "/storage/object/put/" + path(bucket) + "/" + path(objectKey), body, requestId);
    }

    public String presignGet(String bucket, String objectKey) throws IOException, InterruptedException {
        return request("POST", "/storage/object/presign/" + path(bucket) + "/" + path(objectKey), "{\"op\":\"get\",\"expires_seconds\":900,\"response_disposition\":\"attachment\"}", null);
    }

    private String request(String method, String path, String body, String idempotencyKey) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + apiKey).header("Content-Type", "application/json").method(method, HttpRequest.BodyPublishers.ofString(body));
            if (idempotencyKey != null) builder.header("Idempotency-Key", idempotencyKey);
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (response.statusCode() == 429 && attempt++ < 4) {
                long delay = 250L * (1L << (attempt - 1));
                String retryAfter = response.headers().firstValue("Retry-After").orElse(null);
                if (retryAfter != null) try { delay = Long.parseLong(retryAfter) * 1000L; } catch (NumberFormatException ignored) { }
                Thread.sleep(delay);
                continue;
            }
            if (!envelope.contains("\"ok\":true")) throw new IOException("Infrai rejected the request: " + envelope);
            if (response.statusCode() >= 500) throw new IOException("Remote transport failure: " + response.statusCode());
            return envelope;
        }
    }

    private static String b64(byte[] value) { return Base64.getEncoder().encodeToString(value); }
    private static String json(String value) {
        StringBuilder escaped = new StringBuilder();
        for (char c : value.toCharArray()) {
            switch (c) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                default -> {
                    if (c < 0x20) escaped.append(String.format("\\u%04x", (int) c));
                    else escaped.append(c);
                }
            }
        }
        return escaped.toString();
    }
    private static String path(String value) { return value.replace("/", "%2F"); }
}
