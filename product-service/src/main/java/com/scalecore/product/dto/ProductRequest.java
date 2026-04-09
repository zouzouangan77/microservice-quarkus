package com.scalecore.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

// ProductRequest.java — création + modification
public class ProductRequest {
    @NotBlank @Size(max = 200)
    public String name;

    @NotNull
    public UUID categoryId;

    @Size(max = 2000)
    public String description;

    @NotNull @DecimalMin("0.01")
    public BigDecimal price;

    @Min(0)
    public int initialStock = 0;
}
