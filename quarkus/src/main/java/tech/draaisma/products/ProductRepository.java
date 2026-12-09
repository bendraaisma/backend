package tech.draaisma.products;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;

@ApplicationScoped
public class ProductRepository {
  @Inject
  EntityManager entityManager;

  public List<Product> findAllByOrderByIdAsc() {
    return entityManager
        .createQuery("SELECT product FROM Product product ORDER BY product.id", Product.class)
        .getResultList();
  }
}
