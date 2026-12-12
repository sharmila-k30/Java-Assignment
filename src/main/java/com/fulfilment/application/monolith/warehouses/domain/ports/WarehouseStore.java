package com.fulfilment.application.monolith.warehouses.domain.ports;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import java.util.List;

public interface WarehouseStore {

  List<Warehouse> getAll();

  void create(Warehouse warehouse);

  void update(Warehouse warehouse);

  /** Soft-archives the warehouse while retaining its database row for replacement history. */
  void remove(Warehouse warehouse);

  Warehouse findByBusinessUnitCode(String buCode);

  Warehouse findByDatabaseId(Long id);
}
