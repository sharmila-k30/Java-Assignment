package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CreateWarehouseUseCaseTest {

  private static final String LOCATION_ID = "LOC-1";

  @Test
  void createsWarehouseWhenAllRulesAreSatisfied() {
    TestWarehouseStore store = new TestWarehouseStore();
    Warehouse warehouse = newWarehouse("BU-1", 50, 20);

    useCase(store, new Location(LOCATION_ID, 2, 100)).create(warehouse);

    assertEquals(List.of(warehouse), store.created);
    assertNotNull(warehouse.createdAt);
    assertNull(warehouse.archivedAt);
  }

  @Test
  void rejectsWarehouseWithMissingRequiredValues() {
    TestWarehouseStore store = new TestWarehouseStore();
    Warehouse warehouse = newWarehouse("BU-1", 50, 20);
    warehouse.stock = null;

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 2, 100)).create(warehouse));

    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsNegativeCapacityOrStock() {
    TestWarehouseStore store = new TestWarehouseStore();
    Warehouse warehouse = newWarehouse("BU-1", -1, 0);

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 2, 100)).create(warehouse));

    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsStockThatExceedsWarehouseCapacity() {
    TestWarehouseStore store = new TestWarehouseStore();
    Warehouse warehouse = newWarehouse("BU-1", 10, 11);

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 2, 100)).create(warehouse));

    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsDuplicateBusinessUnitCode() {
    TestWarehouseStore store = new TestWarehouseStore();
    store.warehouses.add(newWarehouse("BU-1", 20, 10));

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 2, 100)).create(newWarehouse("BU-1", 30, 10)));

    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsWhenLocationWarehouseLimitIsReached() {
    TestWarehouseStore store = new TestWarehouseStore();
    store.warehouses.add(newWarehouse("EXISTING", 20, 10));

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 1, 100)).create(newWarehouse("BU-1", 30, 10)));

    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsWhenCombinedCapacityExceedsLocationLimit() {
    TestWarehouseStore store = new TestWarehouseStore();
    store.warehouses.add(newWarehouse("EXISTING", 60, 10));

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 3, 100)).create(newWarehouse("BU-1", 50, 10)));

    assertEquals(List.of(), store.created);
  }

  @Test
  void ignoresArchivedWarehousesForLocationLimits() {
    TestWarehouseStore store = new TestWarehouseStore();
    Warehouse archived = newWarehouse("ARCHIVED", 100, 10);
    archived.archivedAt = java.time.LocalDateTime.now();
    store.warehouses.add(archived);
    Warehouse warehouse = newWarehouse("BU-1", 40, 10);

    useCase(store, new Location(LOCATION_ID, 1, 40)).create(warehouse);

    assertSame(warehouse, store.created.get(0));
  }

  private static CreateWarehouseUseCase useCase(
      TestWarehouseStore store, Location location) {
    return new CreateWarehouseUseCase(
        store,
        identifier -> {
          if (!location.identification.equals(identifier)) {
            throw new IllegalArgumentException("Unknown location: " + identifier);
          }
          return location;
        });
  }

  private static Warehouse newWarehouse(String buCode, int capacity, int stock) {
    Warehouse warehouse = new Warehouse();
    warehouse.businessUnitCode = buCode;
    warehouse.location = LOCATION_ID;
    warehouse.capacity = capacity;
    warehouse.stock = stock;
    return warehouse;
  }

  private static class TestWarehouseStore implements WarehouseStore {
    private final List<Warehouse> warehouses = new ArrayList<>();
    private final List<Warehouse> created = new ArrayList<>();

    @Override
    public List<Warehouse> getAll() {
      return warehouses.stream().filter(warehouse -> warehouse.archivedAt == null).toList();
    }

    @Override
    public void create(Warehouse warehouse) {
      created.add(warehouse);
      warehouses.add(warehouse);
    }

    @Override
    public void update(Warehouse warehouse) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void remove(Warehouse warehouse) {
      if (warehouse.archivedAt == null) {
        warehouse.archivedAt = java.time.LocalDateTime.now();
      }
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
