package mx.edu.tecdesoftware.market_backend_2026_3_a.controller;

import jakarta.servlet.http.HttpServletRequest;
import mx.edu.tecdesoftware.market_backend_2026_3_a.dto.CartItemRequest;
import mx.edu.tecdesoftware.market_backend_2026_3_a.dto.OrderRequest;
import mx.edu.tecdesoftware.market_backend_2026_3_a.entity.Order;
import mx.edu.tecdesoftware.market_backend_2026_3_a.entity.OrderItem;
import mx.edu.tecdesoftware.market_backend_2026_3_a.entity.Product;
import mx.edu.tecdesoftware.market_backend_2026_3_a.repository.OrderRepository;
import mx.edu.tecdesoftware.market_backend_2026_3_a.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    public OrderController(ProductRepository productRepository, OrderRepository orderRepository) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
    }

    /**
     * Crea la orden y descuenta el stock real.
     * @Transactional: si algo falla (ej. stock insuficiente) se hace rollback de TODO.
     */
    @PostMapping
    @Transactional
    public ResponseEntity<Order> create(@RequestBody OrderRequest request, HttpServletRequest httpRequest) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La orden no tiene productos");
        }

        Order order = new Order();
        order.setUserEmail((String) httpRequest.getAttribute("userEmail")); // lo pone FirebaseAuthFilter
        order.setStripeSessionId(request.stripeSessionId());

        BigDecimal total = BigDecimal.ZERO;

        for (CartItemRequest item : request.items()) {
            if (item.quantity() == null || item.quantity() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cantidad invalida");
            }

            // 1. Validar que el producto exista
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Producto no existe: " + item.productId()));

            // 2. Validar stock suficiente
            if (product.getStock() == null || product.getStock() < item.quantity()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para: " + product.getName());
            }

            // 3. Descontar stock y guardar producto
            product.setStock(product.getStock() - item.quantity());
            productRepository.save(product);

            // 4. Agregar renglon a la orden
            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getName());
            orderItem.setQuantity(item.quantity());
            orderItem.setUnitPrice(product.getPrice());
            order.addItem(orderItem);

            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        order.setTotal(total);
        return ResponseEntity.status(HttpStatus.CREATED).body(orderRepository.save(order));
    }
}
