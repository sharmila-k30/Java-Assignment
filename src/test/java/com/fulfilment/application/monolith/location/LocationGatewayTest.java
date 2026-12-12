package com.fulfilment.application.monolith.location;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

public class LocationGatewayTest {

  @Test
  public void testWhenResolveExistingLocationShouldReturn() {
    LocationGateway locationGateway = new LocationGateway();

    // when
    Location location = locationGateway.resolveByIdentifier("ZWOLLE-001");

    assertEquals("ZWOLLE-001", location.identification);
    assertEquals(1, location.maxNumberOfWarehouses);
    assertEquals(40, location.maxCapacity);
  }

  @Test
  public void testWhenResolveUnknownLocationShouldThrowNotFound() {
    LocationGateway locationGateway = new LocationGateway();

    NoSuchElementException exception =
        assertThrows(
            NoSuchElementException.class,
            () -> locationGateway.resolveByIdentifier("UNKNOWN"));

    assertEquals(
        "Location not found for the given identifier: UNKNOWN", exception.getMessage());
  }

  @Test
  public void testWhenIdentifierIsNullShouldThrowIllegalArgumentException() {
    LocationGateway locationGateway = new LocationGateway();

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> locationGateway.resolveByIdentifier(null));

    assertEquals("Identifier cannot be null or empty", exception.getMessage());
  }

  @Test
  public void testWhenIdentifierIsLiteralNullShouldBeTreatedAsText() {
    LocationGateway locationGateway = new LocationGateway();

    NoSuchElementException exception =
        assertThrows(
            NoSuchElementException.class,
            () -> locationGateway.resolveByIdentifier("null"));

    assertEquals(
        "Location not found for the given identifier: null", exception.getMessage());
  }

  @Test
  public void testWhenIdentifierIsEmptyShouldThrowIllegalArgumentException() {
    LocationGateway locationGateway = new LocationGateway();

    IllegalArgumentException exception =
        assertThrows(
            IllegalArgumentException.class, () -> locationGateway.resolveByIdentifier(""));

    assertEquals("Identifier cannot be null or empty", exception.getMessage());
  }
}
