package tech.draaisma.products;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
  List<Product> findAllByOrderByIdAsc();

  default List<Product> searchCatalog(
      String query, String category, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
    Specification<Product> criteria = (product, select, builder) -> {
      var productCategory = product.join("category");
      List<Predicate> filters = new ArrayList<>();
      if (query != null) {
        var pattern = builder.lower(builder.literal("%" + query + "%"));
        filters.add(builder.or(
            builder.like(builder.lower(product.get("title")), pattern, '\\'),
            builder.like(builder.lower(product.get("description")), pattern, '\\'),
            builder.like(builder.lower(productCategory.get("name")), pattern, '\\')));
      }
      if (category != null) {
        filters.add(builder.equal(builder.lower(productCategory.get("name")),
            builder.lower(builder.literal(category))));
      }
      if (minPrice != null) {
        filters.add(builder.greaterThanOrEqualTo(product.get("price"), minPrice));
      }
      if (maxPrice != null) {
        filters.add(builder.lessThanOrEqualTo(product.get("price"), maxPrice));
      }
      return builder.and(filters.toArray(Predicate[]::new));
    };
    return findAll(criteria, pageable).getContent();
  }
}
