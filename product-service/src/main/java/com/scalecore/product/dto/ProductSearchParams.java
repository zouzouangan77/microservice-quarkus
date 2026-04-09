package com.scalecore.product.dto;

import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.QueryParam;

import java.math.BigDecimal;
import java.util.UUID;

// ProductSearchParams.java — query params de la recherche
public class ProductSearchParams {
    @QueryParam("q")         public String  query;
    @QueryParam("category")  public UUID    categoryId;
    @QueryParam("minPrice")  public BigDecimal minPrice;
    @QueryParam("maxPrice")  public BigDecimal maxPrice;
    @QueryParam("inStock")   @DefaultValue("false") public boolean inStockOnly;
    @QueryParam("page")      @DefaultValue("0")     public int page;
    @QueryParam("size")      @DefaultValue("20")    public int size;
    @QueryParam("sort")      @DefaultValue("name")  public String sort; // name|price|stock
}