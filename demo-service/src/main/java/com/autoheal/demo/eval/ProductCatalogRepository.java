package com.autoheal.demo.eval;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductCatalogRepository extends JpaRepository<CatalogProduct, Long> {

  @Query("SELECT p FROM CatalogProduct p WHERE p.category = :category")
  List<CatalogProduct> findByCategoryName(@Param("category") String category);

  @Query("SELECT p FROM CatalogProduct p WHERE p.unitPrice >= :minPrice")
  List<CatalogProduct> findPricedAtLeast(@Param("minPrice") BigDecimal minPrice);
}
