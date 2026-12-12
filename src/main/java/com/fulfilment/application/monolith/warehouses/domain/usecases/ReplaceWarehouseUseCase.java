package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.Objects;

@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;

  public ReplaceWarehouseUseCase(
      WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
  }

  @Override
  @Transactional
  public void replace(Warehouse newWarehouse) {
    validateRequest(newWarehouse);

    Warehouse currentWarehouse =
        warehouseStore.findByBusinessUnitCode(newWarehouse.businessUnitCode);
    if (currentWarehouse == null) {
      throw new WarehouseNotFoundException(
          "Active warehouse not found for business unit code: "
              + newWarehouse.businessUnitCode);
    }

    if (currentWarehouse.stock == null || currentWarehouse.stock < 0) {
      throw new IllegalStateException(
          "Existing warehouse has invalid stock: " + currentWarehouse.businessUnitCode);
    }
    if (!newWarehouse.stock.equals(currentWarehouse.stock)) {
      throw new IllegalArgumentException(
          "Replacement warehouse stock must match the current warehouse stock.");
    }
    if (newWarehouse.capacity < currentWarehouse.stock) {
      throw new IllegalArgumentException(
          "Replacement warehouse capacity cannot be less than the current stock.");
    }

    Location location = locationResolver.resolveByIdentifier(newWarehouse.location);
    if (!Objects.equals(currentWarehouse.location, newWarehouse.location)) {
      throw new IllegalArgumentException(
          "Replacement warehouse must use the current warehouse location.");
    }
    validateLocationCapacity(newWarehouse, currentWarehouse, location);

    LocalDateTime replacementTime = LocalDateTime.now();
    currentWarehouse.archivedAt = replacementTime;
    warehouseStore.update(currentWarehouse);

    newWarehouse.createdAt = replacementTime;
    newWarehouse.archivedAt = null;
    warehouseStore.create(newWarehouse);
  }

  private void validateRequest(Warehouse warehouse) {
    if (warehouse == null) {
      throw new IllegalArgumentException("Replacement warehouse must be provided.");
    }
    if (warehouse.businessUnitCode == null || warehouse.businessUnitCode.isBlank()) {
      throw new IllegalArgumentException("Business unit code must be provided.");
    }
    if (warehouse.location == null || warehouse.location.isBlank()) {
      throw new IllegalArgumentException("Location must be provided.");
    }
    if (warehouse.capacity == null || warehouse.stock == null) {
      throw new IllegalArgumentException("Warehouse capacity and stock must be provided.");
    }
    if (warehouse.capacity < 0 || warehouse.stock < 0) {
      throw new IllegalArgumentException("Warehouse capacity and stock cannot be negative.");
    }
    if (warehouse.stock > warehouse.capacity) {
      throw new IllegalArgumentException("Warehouse capacity cannot be less than its stock.");
    }
  }

  private void validateLocationCapacity(
      Warehouse newWarehouse, Warehouse currentWarehouse, Location location) {
    int activeWarehouseCount = 0;
    long activeCapacity = 0;

    for (Warehouse existing : warehouseStore.getAll()) {
      if (existing.archivedAt != null
          || !Objects.equals(location.identification, existing.location)
          || Objects.equals(currentWarehouse.businessUnitCode, existing.businessUnitCode)) {
        continue;
      }
      if (existing.capacity == null || existing.capacity < 0) {
        throw new IllegalStateException(
            "Existing warehouse has invalid capacity: " + existing.businessUnitCode);
      }

      activeWarehouseCount++;
      activeCapacity += existing.capacity;
    }

    if (activeWarehouseCount + 1 > location.maxNumberOfWarehouses) {
      throw new IllegalArgumentException(
          "Maximum number of warehouses reached for location: " + location.identification);
    }
    if (activeCapacity + newWarehouse.capacity > location.maxCapacity) {
      throw new IllegalArgumentException(
          "Total warehouse capacity would exceed the limit for location: "
              + location.identification);
    }
  }
}
