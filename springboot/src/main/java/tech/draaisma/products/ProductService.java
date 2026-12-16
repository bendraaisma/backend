package tech.draaisma.products;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Slf4j
public class ProductService {
  private final ProductRepository productRepository;

  public List<Product> getProducts() {
    log.info("Retrieving product catalog.");
    List<Product> products = productRepository.findAllByOrderByIdAsc();
    log.info("Retrieved {} catalog products.", products.size());
    return products;
  }
}
