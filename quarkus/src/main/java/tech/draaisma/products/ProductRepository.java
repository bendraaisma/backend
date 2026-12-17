package tech.draaisma.products;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

@ApplicationScoped
@RequiredArgsConstructor
public class ProductRepository {
  private final EntityManager entityManager;

  public List<Product> findAllByOrderByIdAsc() {
    return entityManager
        .createQuery("SELECT product FROM Product product ORDER BY product.id", Product.class)
        .getResultList();
  }
}
