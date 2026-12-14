package mx.edu.tecdesoftware.market_backend_2026_3_a.controller;

import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import jakarta.annotation.PostConstruct;
import mx.edu.tecdesoftware.market_backend_2026_3_a.dto.CartItemRequest;
import mx.edu.tecdesoftware.market_backend_2026_3_a.dto.CheckoutRequest;
import mx.edu.tecdesoftware.market_backend_2026_3_a.entity.Product;
import mx.edu.tecdesoftware.market_backend_2026_3_a.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final ProductRepository productRepository;

    // La llave se lee de application-dev.properties, nunca va escrita en el codigo
    @Value("${stripe.secret.key}")
    private String stripeSecretKey;

    public PaymentController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @PostConstruct
    public void init() {
        Stripe.apiKey = stripeSecretKey;
    }

    @PostMapping("/create-checkout-session")
    public Map<String, String> createCheckoutSession(@RequestBody CheckoutRequest request) throws StripeException {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El carrito esta vacio");
        }

        SessionCreateParams.Builder params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl("https://checkout.success/done?session_id={CHECKOUT_SESSION_ID}")
                .setCancelUrl("https://checkout.cancel/cancel");

        for (CartItemRequest item : request.items()) {
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cantidad invalida");
            }

            // Precio y stock reales desde PostgreSQL (no confiamos en lo que manda el cliente)
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Producto no existe: " + item.productId()));

            if (product.getStock() == null || product.getStock() < item.quantity()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para: " + product.getName());
            }

            // Stripe trabaja en centavos: 199.50 MXN -> 19950
            long unitAmountCents = product.getPrice().multiply(BigDecimal.valueOf(100)).longValue();

            params.addLineItem(SessionCreateParams.LineItem.builder()
                    .setQuantity(item.quantity().longValue())
                    .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                            .setCurrency("mxn")
                            .setUnitAmount(unitAmountCents)
                            .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                    .setName(product.getName())
                                    .build())
                            .build())
                    .build());
        }

        Session session = Session.create(params.build());
        return Map.of("url", session.getUrl(), "sessionId", session.getId());
    }
}
