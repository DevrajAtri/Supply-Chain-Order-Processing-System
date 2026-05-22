package com.supplychain.inventoryservice;

import com.supplychain.inventoryservice.entity.Inventory;
import com.supplychain.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final InventoryRepository inventoryRepository;

    @Override
    public void run(String... args) {
        long count = inventoryRepository.count();
        if (count > 0) {
            log.info("Inventory table already has {} records. Skipping data initialization.", count);
            return;
        }

        log.info("Seeding initial inventory data...");

        List<Inventory> products = List.of(
                Inventory.builder()
                        .productId("PROD-001")
                        .productName("Premium Laptop")
                        .availableStock(100)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-002")
                        .productName("Wireless Mouse")
                        .availableStock(500)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-003")
                        .productName("USB-C Hub")
                        .availableStock(250)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-004")
                        .productName("Mechanical Keyboard")
                        .availableStock(75)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-005")
                        .productName("4K Monitor")
                        .availableStock(50)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-006")
                        .productName("Webcam HD")
                        .availableStock(200)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-007")
                        .productName("Desk Lamp")
                        .availableStock(300)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-008")
                        .productName("Standing Desk")
                        .availableStock(30)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-009")
                        .productName("Office Chair")
                        .availableStock(40)
                        .reservedStock(0)
                        .build(),
                Inventory.builder()
                        .productId("PROD-010")
                        .productName("Headset Pro")
                        .availableStock(150)
                        .reservedStock(0)
                        .build()
        );

        List<Inventory> saved = inventoryRepository.saveAll(products);
        log.info("Successfully seeded {} inventory records.", saved.size());

        saved.forEach(inv ->
                log.debug("Seeded: productId={}, productName={}, availableStock={}",
                        inv.getProductId(), inv.getProductName(), inv.getAvailableStock()));
    }
}
