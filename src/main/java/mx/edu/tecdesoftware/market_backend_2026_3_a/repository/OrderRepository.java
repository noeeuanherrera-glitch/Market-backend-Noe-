package mx.edu.tecdesoftware.market_backend_2026_3_a.repository;

import mx.edu.tecdesoftware.market_backend_2026_3_a.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, Long> {
}
