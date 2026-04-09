package com.scalecore.order;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;

@Entity
public class OrderEntity extends PanacheEntity {
    public Long productId;
    public Integer quantity;
    public String status;
}
