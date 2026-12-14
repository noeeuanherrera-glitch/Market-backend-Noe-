package mx.edu.tecdesoftware.market_backend_2026_3_a.repository;

import mx.edu.tecdesoftware.market_backend_2026_3_a.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
