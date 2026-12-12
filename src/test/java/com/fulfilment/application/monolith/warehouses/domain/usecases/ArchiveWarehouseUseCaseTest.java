package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ArchiveWarehouseUseCaseTest {

  @Test
  void archivesExistingActiveWarehouse() {
    InMemoryWarehouseStore store = new InMemoryWarehouseStore();
    Warehouse warehouse = warehouse(42L);
    store.warehouses.add(warehouse);

    new ArchiveWarehouseUseCase(store).archive(42L);

    assertNotNull(warehouse.archivedAt);
    assertEquals(List.of(warehouse), store.updated);
  }

  @Test
  void failsWhenWarehouseDoesNotExist() {
    InMemoryWarehouseStore store = new InMemoryWarehouseStore();

    assertThrows(
        WarehouseNotFoundException.class, () -> new ArchiveWarehouseUseCase(store).archive(42L));

    assertEquals(List.of(), store.updated);
  }

  @Test
  void failsWhenWarehouseIsAlreadyArchived() {
    InMemoryWarehouseStore store = new InMemoryWarehouseStore();
    Warehouse warehouse = warehouse(42L);
    warehouse.archivedAt = java.time.LocalDateTime.now();
    store.warehouses.add(warehouse);

    assertThrows(
        WarehouseNotFoundException.class, () -> new ArchiveWarehouseUseCase(store).archive(42L));

    assertEquals(List.of(), store.updated);
  }

  @Test
  void rejectsInvalidWarehouseId() {
    InMemoryWarehouseStore store = new InMemoryWarehouseStore();

    assertThrows(
        IllegalArgumentException.class, () -> new ArchiveWarehouseUseCase(store).archive(0L));

    assertEquals(List.of(), store.updated);
  }

  private static Warehouse warehouse(Long id) {
    Warehouse warehouse = new Warehouse();
    warehouse.id = id;
    warehouse.businessUnitCode = "BU-1";
    warehouse.location = "LOC-1";
    warehouse.capacity = 50;
    warehouse.stock = 20;
    return warehouse;
  }

  private static class InMemoryWarehouseStore implements WarehouseStore {
    private final List<Warehouse> warehouses = new ArrayList<>();
    private final List<Warehouse> updated = new ArrayList<>();

    @Override
    public List<Warehouse> getAll() {
      return warehouses.stream().filter(warehouse -> warehouse.archivedAt == null).toList();
    }

    @Override
    public void create(Warehouse warehouse) {
      warehouses.add(warehouse);
    }

    @Override
    public void update(Warehouse warehouse) {
      updated.add(warehouse);
    }

    @Override
    public void remove(Warehouse warehouse) {
      if (warehouse.archivedAt == null) {
        warehouse.archivedAt = java.time.LocalDateTime.now();
      }
      update(warehouse);
    }

    @Override
    public Warehouse findByBusinessUnitCode(String buCode) {
      return warehouses.stream()
          .filter(warehouse -> warehouse.archivedAt == null)
          .filter(warehouse -> buCode.equals(warehouse.businessUnitCode))
          .findFirst()
          .orElse(null);
    }

    @Override
    public Warehouse findByDatabaseId(Long id) {
      return warehouses.stream()
          .filter(warehouse -> warehouse.archivedAt == null)
          .filter(warehouse -> id.equals(warehouse.id))
          .findFirst()
          .orElse(null);
    }
  }
}
