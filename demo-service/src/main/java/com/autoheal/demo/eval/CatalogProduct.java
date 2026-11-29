package com.autoheal.demo.eval;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;

@Entity
public class CatalogProduct {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  private String sku;
  private String category;
  private BigDecimal unitPrice;

  protected CatalogProduct() {}

  public CatalogProduct(String sku, String category, BigDecimal unitPrice) {
    this.sku = sku;
    this.category = category;
    this.unitPrice = unitPrice;
  }

  public Long getId() {
    return id;
  }

  public String getSku() {
    return sku;
  }

  public String getCategory() {
    return category;
  }

  public BigDecimal getUnitPrice() {
    return unitPrice;
  }
}
