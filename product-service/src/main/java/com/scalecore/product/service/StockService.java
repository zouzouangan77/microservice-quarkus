package com.scalecore.product.service;

import com.scalecore.product.entity.Product;
import com.scalecore.product.entity.StockMovement;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import org.jboss.logging.Logger;

import io.quarkus.panache.common.Parameters;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class StockService {

    private static final Logger Log = Logger.getLogger(StockService.class);

    /**
     * Décrémente le stock pour chaque ligne d'une commande.
     * Utilise un UPDATE atomique avec vérification de stock suffisant.
     * Retourne la liste des produits en rupture (pour déclencher une compensation).
     */
    @Transactional
    public List<UUID> decrementStock(UUID orderId, List<StockItem> items) {
        List<UUID> outOfStock = new ArrayList<>();

        for (var item : items) {
            // UPDATE atomique : stock ne peut pas descendre sous 0
            int updated = Product.update(
                "stock = stock - :qty WHERE id = :id AND stock >= :qty",
                Parameters.with("qty", item.quantity()).and("id", item.productId())
            );

            if (updated == 0) {
                outOfStock.add(item.productId());
                Log.warnf("Stock insuffisant : produit %s, qté demandée %d",
                    item.productId(), item.quantity());
            } else {
                // Enregistrer le mouvement pour l'audit
                Product p = Product.findById(item.productId());
                StockMovement.record(p, -item.quantity(), "ORDER_CREATED", orderId);
            }
        }
        return outOfStock;
    }

    /**
     * Restaure le stock lors d'une annulation de commande.
     */
    @Transactional
    public void restoreStock(UUID orderId, List<StockItem> items) {
        for (var item : items) {
            Product.update(
                "stock = stock + :qty WHERE id = :id",
                Parameters.with("qty", item.quantity()).and("id", item.productId())
            );
            Product p = Product.findById(item.productId());
            StockMovement.record(p, item.quantity(), "ORDER_CANCELLED", orderId);
        }
        Log.infof("Stock restauré pour commande annulée %s", orderId);
    }

    /**
     * Ajustement manuel (admin) — correction d'inventaire.
     */
    @Transactional
    public void adjustStock(UUID productId, int delta, String reason) {
        Product p = Product.<Product>findByIdOptional(productId)
            .orElseThrow(() -> new NotFoundException("Produit introuvable"));

        if (p.stock + delta < 0) {
            throw new BadRequestException(
                "Stock résultant négatif (%d + %d = %d)".formatted(p.stock, delta, p.stock + delta)
            );
        }
        p.stock += delta;
        StockMovement.record(p, delta, reason != null ? reason : "ADMIN_ADJUSTMENT", null);
    }

    public record StockItem(UUID productId, int quantity) {}
}