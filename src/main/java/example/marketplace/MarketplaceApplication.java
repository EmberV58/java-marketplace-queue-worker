package example.marketplace;

/** Runnable example entry point; configuration is layered from environment at the boundary. */
public final class MarketplaceApplication {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("Set INFRAI_API_KEY first");
        String base = System.getenv().getOrDefault("INFRAI_BASE_URL", "https://api.infrai.cc");
        String queue = System.getenv().getOrDefault("INFRAI_QUEUE", "marketplace");
        String buyerEmail = System.getenv().getOrDefault("BUYER_EMAIL", "buyer@example.edu");
        String orderId = System.getenv().getOrDefault("ORDER_ID", "course-1042");
        MarketplaceJob job = new MarketplaceJob("algebra-lesson.pdf", buyerEmail, orderId);
        String result = new QueueWorker(new InfraiClient(base, key, queue)).handoff(job);
        System.out.println(result);
    }
}
