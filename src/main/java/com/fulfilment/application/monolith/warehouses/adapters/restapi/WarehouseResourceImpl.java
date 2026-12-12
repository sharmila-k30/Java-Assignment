package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import com.fulfilment.application.monolith.warehouses.adapters.database.WarehouseRepository;
import com.fulfilment.application.monolith.warehouses.domain.usecases.WarehouseNotFoundException;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.warehouse.api.WarehouseResource;
import com.warehouse.api.beans.Warehouse;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.NotFoundException;
import java.util.List;
import java.util.NoSuchElementException;

@RequestScoped
public class WarehouseResourceImpl implements WarehouseResource {

  @Inject private WarehouseRepository warehouseRepository;
  @Inject private ArchiveWarehouseOperation archiveWarehouseOperation;
  @Inject private CreateWarehouseOperation createWarehouseOperation;
  @Inject private ReplaceWarehouseOperation replaceWarehouseOperation;

  @Override
  public List<Warehouse> listAllWarehousesUnits() {
    return warehouseRepository.getAll().stream().map(this::toWarehouseResponse).toList();
  }

  @Override
  public Warehouse createANewWarehouseUnit(@NotNull Warehouse data) {
    var domainWarehouse = new com.fulfilment.application.monolith.warehouses.domain.models.Warehouse();
    domainWarehouse.businessUnitCode = data.getBusinessUnitCode();
    domainWarehouse.location = data.getLocation();
    domainWarehouse.capacity = data.getCapacity();
    domainWarehouse.stock = data.getStock();
    try {
      createWarehouseOperation.create(domainWarehouse);
    } catch (NoSuchElementException exception) {
      throw new BadRequestException(exception.getMessage());
    } catch (IllegalArgumentException exception) {
      throw new BadRequestException(exception.getMessage());
    }
    return toWarehouseResponse(domainWarehouse);
  }

  @Override
  public Warehouse getAWarehouseUnitByID(String id) {
    long warehouseId = parseWarehouseId(id);
    var warehouse = warehouseRepository.findByDatabaseId(warehouseId);
    if (warehouse == null) {
      throw new NotFoundException("Warehouse not found for ID: " + id);
    }

    return toWarehouseResponse(warehouse);
  }

  @Override
  public void archiveAWarehouseUnitByID(String id) {
    long warehouseId = parseWarehouseId(id);
    try {
      archiveWarehouseOperation.archive(warehouseId);
    } catch (WarehouseNotFoundException exception) {
      throw new NotFoundException(exception.getMessage());
    } catch (IllegalArgumentException exception) {
      throw new BadRequestException(exception.getMessage());
    }
  }

  @Override
  public Warehouse replaceTheCurrentActiveWarehouse(
      String businessUnitCode, @NotNull Warehouse data) {
    var domainWarehouse = new com.fulfilment.application.monolith.warehouses.domain.models.Warehouse();
    domainWarehouse.businessUnitCode = businessUnitCode;
    domainWarehouse.location = data.getLocation();
    domainWarehouse.capacity = data.getCapacity();
    domainWarehouse.stock = data.getStock();

    try {
      replaceWarehouseOperation.replace(domainWarehouse);
    } catch (WarehouseNotFoundException exception) {
      throw new NotFoundException(exception.getMessage());
    } catch (NoSuchElementException exception) {
      throw new BadRequestException(exception.getMessage());
    } catch (IllegalArgumentException exception) {
      throw new BadRequestException(exception.getMessage());
    }

    return toWarehouseResponse(domainWarehouse);
  }

  private long parseWarehouseId(String id) {
    try {
      long warehouseId = Long.parseLong(id);
      if (warehouseId <= 0) {
        throw new BadRequestException("Warehouse ID must be a positive number.");
      }
      return warehouseId;
    } catch (NumberFormatException exception) {
      throw new BadRequestException("Warehouse ID must be a positive number.");
    }
  }

  private Warehouse toWarehouseResponse(
      com.fulfilment.application.monolith.warehouses.domain.models.Warehouse warehouse) {
    var response = new Warehouse();
    response.setId(warehouse.id == null ? null : warehouse.id.toString());
    response.setBusinessUnitCode(warehouse.businessUnitCode);
    response.setLocation(warehouse.location);
    response.setCapacity(warehouse.capacity);
    response.setStock(warehouse.stock);

    return response;
  }
}
