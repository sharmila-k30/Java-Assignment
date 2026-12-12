package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class ReplaceWarehouseUseCaseTest {

  private static final String LOCATION_ID = "LOC-1";

  @Test
  void archivesCurrentWarehouseAndCreatesReplacementWithSameCodeAndStock() {
    TestWarehouseStore store = new TestWarehouseStore();
    Warehouse current = newWarehouse("BU-1", 40, 20);
    store.warehouses.add(current);
    Warehouse replacement = newWarehouse("BU-1", 60, 20);

    useCase(store, new Location(LOCATION_ID, 2, 100)).replace(replacement);

    assertNotNull(current.archivedAt);
    assertEquals(1, store.updated.size());
    assertEquals(1, store.created.size());
    assertEquals("BU-1", store.created.get(0).businessUnitCode);
    assertEquals(20, store.created.get(0).stock);
    assertNull(store.created.get(0).archivedAt);
    assertNotNull(store.created.get(0).createdAt);
  }

  @Test
  void failsWhenActiveWarehouseDoesNotExist() {
    TestWarehouseStore store = new TestWarehouseStore();

    assertThrows(
        WarehouseNotFoundException.class,
        () -> useCase(store, new Location(LOCATION_ID, 2, 100))
            .replace(newWarehouse("MISSING", 60, 20)));

    assertEquals(List.of(), store.updated);
    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsStockThatDoesNotMatchCurrentWarehouse() {
    TestWarehouseStore store = storeWithCurrentWarehouse();

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 2, 100))
            .replace(newWarehouse("BU-1", 60, 19)));

    assertEquals(List.of(), store.updated);
    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsCapacityThatCannotAccommodateCurrentStock() {
    TestWarehouseStore store = storeWithCurrentWarehouse();

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 2, 100))
            .replace(newWarehouse("BU-1", 19, 20)));

    assertEquals(List.of(), store.updated);
    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsReplacementAtDifferentLocation() {
    TestWarehouseStore store = storeWithCurrentWarehouse();

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location("LOC-2", 2, 100))
            .replace(newWarehouse("BU-1", 60, 20, "LOC-2")));

    assertEquals(List.of(), store.updated);
    assertEquals(List.of(), store.created);
  }

  @Test
  void rejectsReplacementThatExceedsLocationCapacity() {
    TestWarehouseStore store = storeWithCurrentWarehouse();
    store.warehouses.add(newWarehouse("BU-2", 50, 20));

    assertThrows(
        IllegalArgumentException.class,
        () -> useCase(store, new Location(LOCATION_ID, 3, 100))
            .replace(newWarehouse("BU-1", 60, 20)));

    assertEquals(List.of(), store.updated);
    assertEquals(List.of(), store.created);
  }

  private static TestWarehouseStore storeWithCurrentWarehouse() {
    TestWarehouseStore store = new TestWarehouseStore();
    store.warehouses.add(newWarehouse("BU-1", 40, 20));
    return store;
  }

  private static ReplaceWarehouseUseCase useCase(
      TestWarehouseStore store, Location location) {
    return new ReplaceWarehouseUseCase(
        store,
        identifier -> {
          if (!location.identification.equals(identifier)) {
            throw new NoSuchElementException("Unknown location: " + identifier);
          }
          return location;
        });
  }

  private static Warehouse newWarehouse(String buCode, int capacity, int stock) {
    return newWarehouse(buCode, capacity, stock, LOCATION_ID);
  }

  private static Warehouse newWarehouse(
      String buCode, int capacity, int stock, String location) {
    Warehouse warehouse = new Warehouse();
    warehouse.businessUnitCode = buCode;
    warehouse.location = location;
    warehouse.capacity = capacity;
    warehouse.stock = stock;
    return warehouse;
  }

  private static class TestWarehouseStore implements WarehouseStore {
    private final List<Warehouse> warehouses = new ArrayList<>();
    private final List<Warehouse> updated = new ArrayList<>();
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
      updated.add(warehouse);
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
