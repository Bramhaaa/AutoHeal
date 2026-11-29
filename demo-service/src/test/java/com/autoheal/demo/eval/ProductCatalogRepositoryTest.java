package com.autoheal.demo.eval;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class ProductCatalogRepositoryTest {

  @Autowired private ProductCatalogRepository repository;

  @Test
  void findsProductsByCategory() {
    repository.save(new CatalogProduct("SKU-1", "BOOKS", new BigDecimal("19.99")));
    repository.save(new CatalogProduct("SKU-2", "AUDIO", new BigDecimal("99.00")));
    repository.save(new CatalogProduct("SKU-3", "BOOKS", new BigDecimal("29.50")));

    List<CatalogProduct> books = repository.findByCategoryName("BOOKS");
    assertThat(books)
        .extracting(CatalogProduct::getSku)
        .containsExactlyInAnyOrder("SKU-1", "SKU-3");
  }

  @Test
  void findsProductsPricedAtLeastThreshold() {
    repository.save(new CatalogProduct("SKU-A", "TOOLS", new BigDecimal("15.00")));
    repository.save(new CatalogProduct("SKU-B", "TOOLS", new BigDecimal("50.00")));
    repository.save(new CatalogProduct("SKU-C", "TOOLS", new BigDecimal("75.00")));

    List<CatalogProduct> expensive = repository.findPricedAtLeast(new BigDecimal("50.00"));
    assertThat(expensive)
        .extracting(CatalogProduct::getSku)
        .containsExactlyInAnyOrder("SKU-B", "SKU-C");
  }
}
