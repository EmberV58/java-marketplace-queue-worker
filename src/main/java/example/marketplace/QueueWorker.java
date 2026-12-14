package example.marketplace;

/** Domain service: a course asset is handed to a buyer, then the message is acknowledged. */
public final class QueueWorker {
    private final InfraiClient infrai;

    public QueueWorker(InfraiClient infrai) { this.infrai = infrai; }

    public String handoff(MarketplaceJob job) throws Exception {
        String publishResponse = infrai.publish(job.payload(), "order-" + job.orderId());
        String consumed = infrai.consume(1, 30);
        String messageId = extract(consumed, "message_id");
        if (messageId.isEmpty()) throw new IllegalStateException("queue response had no message_id");
        infrai.ack(messageId, "ack-" + job.orderId());
        return "Buyer update queued for order " + job.orderId() + " (" + publishResponse.length() + " bytes)";
    }

    static String extract(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        start += marker.length();
        int end = json.indexOf('"', start);
        return end < 0 ? "" : json.substring(start, end);
    }
}
