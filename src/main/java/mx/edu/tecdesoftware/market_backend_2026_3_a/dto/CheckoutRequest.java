package mx.edu.tecdesoftware.market_backend_2026_3_a.dto;

import java.util.List;

/** Body de POST /api/payments/create-checkout-session: { "items": [...] } */
public record CheckoutRequest(List<CartItemRequest> items) {
}
