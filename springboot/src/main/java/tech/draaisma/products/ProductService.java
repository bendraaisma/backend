package tech.draaisma.products;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
@Slf4j
public class ProductService {
  private final ProductRepository productRepository;

  public List<Product> getProducts() {
    log.info("Retrieving product catalog.");
    try {
      var products = productRepository.findAllByOrderByIdAsc();
      log.info("Retrieved {} catalog products.", products.size());
      return products;
    } catch (DataAccessException exception) {
      log.error("Product catalog retrieval failed ({}).", exception.getClass().getSimpleName());
      throw exception;
    }
  }
}
