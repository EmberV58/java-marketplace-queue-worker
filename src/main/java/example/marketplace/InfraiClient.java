package example.marketplace;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Small Spring-style infrastructure adapter: configuration stays at the edge. */
public final class InfraiClient {
    private final HttpClient http = HttpClient.newHttpClient();
    private final String baseUrl;
    private final String apiKey;
    private final String queue;

    public InfraiClient(String baseUrl, String apiKey, String queue) {
        this.baseUrl = baseUrl;
        this.apiKey = apiKey;
        this.queue = queue;
    }

    // The call-site vocabulary mirrors the API capability: queue.publish.
    public String publish(Map<String, String> payload, String requestId) throws IOException, InterruptedException {
        String jsonPayload = payload.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> quote(entry.getKey()) + ":" + quote(entry.getValue()))
                .collect(java.util.stream.Collectors.joining(",", "{", "}"));
        return post("/v1/queue/publish", "{\"queue\":" + quote(queue) + ",\"payload\":" + jsonPayload + "}", requestId);
    }

    public String consume(int maxMessages, int visibilityTimeout) throws IOException, InterruptedException {
        return post("/v1/queue/consume", "{\"queue\":" + quote(queue) + ",\"max_messages\":" + maxMessages + ",\"visibility_timeout\":" + visibilityTimeout + "}", null);
    }

    public String ack(String messageId, String requestId) throws IOException, InterruptedException {
        return post("/v1/queue/ack", "{\"queue\":" + quote(queue) + ",\"message_id\":" + quote(messageId) + "}", requestId);
    }

    private String post(String path, String json, String requestId) throws IOException, InterruptedException {
        int attempt = 0;
        while (true) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json));
            if (requestId != null) builder.header("Idempotency-Key", java.util.UUID.nameUUIDFromBytes(
                    (requestId + "\n" + path + "\n" + json).getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String body = response.body();
            if (body.contains("\"ok\":false")) throw new IOException("Infrai request rejected: " + body);
            if (response.statusCode() == 429 && attempt < 4) {
                long delay = retryAfter(response.headers().firstValue("Retry-After").orElse(null), attempt);
                Thread.sleep(delay);
                attempt++;
                continue;
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai transport failure: " + response.statusCode());
            return body;
        }
    }

    private static long retryAfter(String value, int attempt) {
        try { return Long.parseLong(value) * 1000L; }
        catch (Exception ignored) { return (long) Math.pow(2, attempt) * 250L; }
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
