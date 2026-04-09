package com.scalecore.product;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;

@Entity
public class ProductEntity extends PanacheEntity {
    public String name;
    public Integer stock;
}
