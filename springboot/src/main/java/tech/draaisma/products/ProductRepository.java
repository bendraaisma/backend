package tech.draaisma.products;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/** Provides persistence operations for products. */
public interface ProductRepository extends JpaRepository<Product, Long> {
  /** Finds every product in ascending ID order. */
  List<Product> findAllByOrderByIdAsc();
}
