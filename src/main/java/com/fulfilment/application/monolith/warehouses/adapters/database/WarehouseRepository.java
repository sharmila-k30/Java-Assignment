package com.fulfilment.application.monolith.warehouses.adapters.database;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.NoSuchElementException;
import java.time.LocalDateTime;

@ApplicationScoped
public class WarehouseRepository implements WarehouseStore, PanacheRepository<DbWarehouse> {

  @Override
  public List<Warehouse> getAll() {
    return find("archivedAt is null").list().stream().map(DbWarehouse::toWarehouse).toList();
  }

  @Override
  public void create(Warehouse warehouse) {
    DbWarehouse entity = new DbWarehouse();
    entity.businessUnitCode = warehouse.businessUnitCode;
    entity.location = warehouse.location;
    entity.capacity = warehouse.capacity;
    entity.stock = warehouse.stock;
    entity.createdAt = warehouse.createdAt;
    entity.archivedAt = warehouse.archivedAt;
    persist(entity);
    warehouse.id = entity.id;
  }

  @Override
  public void update(Warehouse warehouse) {
    if (warehouse.id == null) {
      throw new IllegalArgumentException("Warehouse database ID must be provided for update.");
    }

    DbWarehouse entity = findById(warehouse.id);
    if (entity == null) {
      throw new NoSuchElementException(
          "Warehouse not found for database ID: " + warehouse.id);
    }

    entity.businessUnitCode = warehouse.businessUnitCode;
    entity.location = warehouse.location;
    entity.capacity = warehouse.capacity;
    entity.stock = warehouse.stock;
    entity.createdAt = warehouse.createdAt;
    entity.archivedAt = warehouse.archivedAt;
  }

  @Override
  public void remove(Warehouse warehouse) {
    if (warehouse == null || warehouse.id == null) {
      throw new IllegalArgumentException("Warehouse database ID must be provided for archiving.");
    }

    DbWarehouse entity = findById(warehouse.id);
    if (entity == null) {
      throw new NoSuchElementException(
          "Warehouse not found for database ID: " + warehouse.id);
    }

    entity.archivedAt =
        warehouse.archivedAt == null ? LocalDateTime.now() : warehouse.archivedAt;
    warehouse.archivedAt = entity.archivedAt;
  }

  @Override
  public Warehouse findByBusinessUnitCode(String buCode) {
    if (buCode == null || buCode.isBlank()) {
      return null;
    }

    DbWarehouse entity =
        find("businessUnitCode = ?1 and archivedAt is null", buCode).firstResult();

    return entity == null ? null : entity.toWarehouse();
  }

  @Override
  public Warehouse findByDatabaseId(Long id) {
    if (id == null) {
      return null;
    }

    DbWarehouse entity = find("id = ?1 and archivedAt is null", id).firstResult();
    return entity == null ? null : entity.toWarehouse();
  }
}
