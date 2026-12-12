package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;

@ApplicationScoped
public class ArchiveWarehouseUseCase implements ArchiveWarehouseOperation {

  private final WarehouseStore warehouseStore;

  public ArchiveWarehouseUseCase(WarehouseStore warehouseStore) {
    this.warehouseStore = warehouseStore;
  }

  @Override
  @Transactional
  public void archive(Long id) {
    if (id == null || id <= 0) {
      throw new IllegalArgumentException("Warehouse ID must be a positive number.");
    }

    Warehouse warehouse = warehouseStore.findByDatabaseId(id);
    if (warehouse == null || warehouse.archivedAt != null) {
      throw new WarehouseNotFoundException("Active warehouse not found for ID: " + id);
    }

    warehouse.archivedAt = LocalDateTime.now();
    warehouseStore.remove(warehouse);
  }
}
