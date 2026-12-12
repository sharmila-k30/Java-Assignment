package com.fulfilment.application.monolith.warehouses.adapters.restapi;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class WarehouseResourceTest {

  @Test
  void archivedWarehouseIsHiddenAndItsBusinessUnitCodeCanBeReused() {
    String businessUnitCode = "WH-" + UUID.randomUUID();
    String archivedId = createWarehouse(businessUnitCode, 20, 10);

    given().when().get("/warehouse/" + archivedId).then().statusCode(200);
    given().when().delete("/warehouse/" + archivedId).then().statusCode(204);
    given().when().get("/warehouse/" + archivedId).then().statusCode(404);
    given().when().delete("/warehouse/" + archivedId).then().statusCode(404);

    String replacementId = createWarehouse(businessUnitCode, 15, 10);
    assertNotEquals(archivedId, replacementId);

    List<String> visibleIds =
        given().when().get("/warehouse").then().statusCode(200).extract().jsonPath().getList("id");
    assertFalse(visibleIds.contains(archivedId));
    assertTrue(visibleIds.contains(replacementId));
  }

  @Test
  void invalidWarehouseRequestReturnsBadRequest() {
    given()
        .contentType("application/json")
        .body(
            "{\"businessUnitCode\":\"INVALID-"
                + UUID.randomUUID()
                + "\",\"location\":\"HELMOND-001\",\"capacity\":5,\"stock\":10}")
        .when()
        .post("/warehouse")
        .then()
        .statusCode(400);
  }

  @Test
  void invalidAndMissingIdsReturnBadRequestAndNotFound() {
    given().when().get("/warehouse/not-a-number").then().statusCode(400);
    given().when().get("/warehouse/999999999").then().statusCode(404);
  }

  private String createWarehouse(String businessUnitCode, int capacity, int stock) {
    return given()
        .contentType("application/json")
        .body(
            "{\"businessUnitCode\":\""
                + businessUnitCode
                + "\",\"location\":\"HELMOND-001\",\"capacity\":"
                + capacity
                + ",\"stock\":"
                + stock
                + "}")
        .when()
        .post("/warehouse")
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }
}
