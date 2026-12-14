package example.marketplace;

public final class QueueWorkerTest {
    public static void main(String[] args) {
        String body = "{\"ok\":true,\"data\":{\"message_id\":\"m-7\"}}";
        if (!"m-7".equals(QueueWorker.extract(body, "message_id"))) throw new AssertionError("message id should be selected");
        if (!QueueWorker.extract("{\"ok\":true}", "message_id").isEmpty()) throw new AssertionError("missing id must stop acknowledgement");
        System.out.println("QueueWorkerTest passed");
    }
}
