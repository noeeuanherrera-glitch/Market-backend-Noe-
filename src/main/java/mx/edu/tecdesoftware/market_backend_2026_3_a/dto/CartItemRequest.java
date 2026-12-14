package mx.edu.tecdesoftware.market_backend_2026_3_a.dto;

/** Un renglon del carrito: { "productId": 1, "quantity": 2 } */
public record CartItemRequest(Long productId, Integer quantity) {
}
