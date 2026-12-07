package tech.draaisma.products;

import java.util.List;

import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;

@Singleton
public class ProductRepository {
  private final EntityManager entityManager;

  public ProductRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  public List<Product> findAllByOrderByIdAsc() {
    return entityManager
        .createQuery("SELECT product FROM Product product ORDER BY product.id", Product.class)
        .getResultList();
  }
}
