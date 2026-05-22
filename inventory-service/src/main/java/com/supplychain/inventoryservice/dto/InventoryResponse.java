package com.supplychain.inventoryservice.dto;

import com.supplychain.inventoryservice.entity.Inventory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryResponse {

    private String productId;
    private String productName;
    private Integer availableStock;
    private Integer reservedStock;
    private Integer totalStock;

    /**
     * Static factory method to build an InventoryResponse from an Inventory entity.
     * totalStock is computed as availableStock + reservedStock.
     *
     * @param inv the Inventory entity
     * @return the populated InventoryResponse
     */
    public static InventoryResponse fromEntity(Inventory inv) {
        return InventoryResponse.builder()
                .productId(inv.getProductId())
                .productName(inv.getProductName())
                .availableStock(inv.getAvailableStock())
                .reservedStock(inv.getReservedStock())
                .totalStock(inv.getAvailableStock() + inv.getReservedStock())
                .build();
    }
}
