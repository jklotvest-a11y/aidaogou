package com.aidaogou.domain;
import java.math.BigDecimal;
public record Product(Long id,String name,String brand,String category,BigDecimal price,Integer stock,BigDecimal rating,String specs,String description) {}
