package tech.draaisma.products;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {
  List<Product> findAllByOrderByIdAsc();

  @Query("""
      select p from Product p join p.category c
      where (lower(p.title) like lower(concat('%', coalesce(:query, ''), '%')) escape '\\'
          or lower(p.description) like lower(concat('%', coalesce(:query, ''), '%')) escape '\\'
          or lower(c.name) like lower(concat('%', coalesce(:query, ''), '%')) escape '\\')
        and lower(c.name) = lower(coalesce(:category, c.name))
        and p.price >= coalesce(:minPrice, p.price)
        and p.price <= coalesce(:maxPrice, p.price)
      """)
  List<Product> searchCatalog(
      @Param("query") String query, @Param("category") String category,
      @Param("minPrice") BigDecimal minPrice, @Param("maxPrice") BigDecimal maxPrice, Pageable pageable);
}
