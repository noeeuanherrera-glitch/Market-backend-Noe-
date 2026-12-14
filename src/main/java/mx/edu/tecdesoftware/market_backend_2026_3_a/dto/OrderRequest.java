package mx.edu.tecdesoftware.market_backend_2026_3_a.dto;

import java.util.List;

/** Body de POST /api/orders: { "items": [...], "stripeSessionId": "cs_test_..." } */
public record OrderRequest(List<CartItemRequest> items, String stripeSessionId) {
}
