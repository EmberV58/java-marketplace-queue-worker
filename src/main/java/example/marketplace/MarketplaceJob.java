package example.marketplace;

import java.util.Map;

public record MarketplaceJob(String sellerAsset, String buyerEmail, String orderId) {
    public Map<String, String> payload() {
        return Map.of("sellerAsset", sellerAsset, "buyerEmail", buyerEmail, "orderId", orderId);
    }
}
