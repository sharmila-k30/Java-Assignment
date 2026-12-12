package com.fulfilment.application.monolith.stores;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.quarkus.test.junit.QuarkusMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

@QuarkusTest
public class StoreResourceTest {

  @Inject DataSource dataSource;

  private CommitCheckingLegacyStoreManagerGateway legacyGateway;

  @BeforeEach
  void installLegacyGateway() {
    legacyGateway = new CommitCheckingLegacyStoreManagerGateway(dataSource);
    QuarkusMock.installMockForType(legacyGateway, LegacyStoreManagerGateway.class);
  }

  @Test
  public void testCreateUpdateAndPatchCallLegacyAfterCommit() {
    var createResponse =
        given()
            .contentType("application/json")
            .body(
                "{\"name\":\""
                    + uniqueStoreName()
                    + "\",\"quantityProductsInStock\":7}")
            .when()
            .post("/store")
            .then()
            .statusCode(201)
            .extract();
    long storeId = ((Number) createResponse.path("id")).longValue();

    assertTrue(legacyGateway.createObservedCommittedStore.get());

    given()
        .contentType("application/json")
        .body("{\"name\":\"UPDATED_AFTER_COMMIT\",\"quantityProductsInStock\":9}")
        .when()
        .put("/store/" + storeId)
        .then()
        .statusCode(200);

    assertTrue(legacyGateway.updateObservedCommittedStore.get());

    var namePatchResponse =
        given()
        .contentType("application/json")
        .body("{\"name\":\"PATCHED_AFTER_COMMIT\"}")
        .when()
        .patch("/store/" + storeId)
        .then()
        .statusCode(200);

    assertEquals(9, (int) namePatchResponse.extract().path("quantityProductsInStock"));
    assertTrue(legacyGateway.patchObservedCommittedStore.get());

    var stockPatchResponse =
        given()
            .contentType("application/json")
            .body("{\"quantityProductsInStock\":11}")
            .when()
            .patch("/store/" + storeId)
            .then()
            .statusCode(200);

    assertEquals("PATCHED_AFTER_COMMIT", stockPatchResponse.extract().path("name"));
    assertEquals(11, (int) stockPatchResponse.extract().path("quantityProductsInStock"));
    assertTrue(legacyGateway.patchObservedCommittedStore.get());
  }

  @Test
  public void testEmptyPatchIsRejected() {
    long storeId = createStore();

    given()
        .contentType("application/json")
        .body("{}")
        .when()
        .patch("/store/" + storeId)
        .then()
        .statusCode(422);

    assertFalse(legacyGateway.patchObservedCommittedStore.get());
  }

  @Test
  public void testCreateUpdateAndPatchRejectMissingOrBlankNames() {
    given()
        .contentType("application/json")
        .body("null")
        .when()
        .post("/store")
        .then()
        .statusCode(422);

    given()
        .contentType("application/json")
        .body("{}")
        .when()
        .post("/store")
        .then()
        .statusCode(422);

    given()
        .contentType("application/json")
        .body("{\"name\":\"   \",\"quantityProductsInStock\":0}")
        .when()
        .post("/store")
        .then()
        .statusCode(422);

    assertFalse(legacyGateway.createObservedCommittedStore.get());

    long storeId = createStore();
    legacyGateway.updateObservedCommittedStore.set(false);
    legacyGateway.patchObservedCommittedStore.set(false);

    given()
        .contentType("application/json")
        .body("{\"name\":\"   \",\"quantityProductsInStock\":7}")
        .when()
        .put("/store/" + storeId)
        .then()
        .statusCode(422);

    given()
        .contentType("application/json")
        .body("{\"name\":\"   \"}")
        .when()
        .patch("/store/" + storeId)
        .then()
        .statusCode(422);

    assertFalse(legacyGateway.updateObservedCommittedStore.get());
    assertFalse(legacyGateway.patchObservedCommittedStore.get());
  }

  @Test
  public void testRolledBackCreateDoesNotCallLegacy() {
    given()
        .contentType("application/json")
        .body("{\"name\":\"KALLAX\",\"quantityProductsInStock\":7}")
        .when()
        .post("/store")
        .then()
        .statusCode(500);

    assertFalse(legacyGateway.createObservedCommittedStore.get());
  }

  @Test
  public void testNegativeStockIsRejectedForCreateUpdateAndPatch() {
    given()
        .contentType("application/json")
        .body("{\"name\":\"NEGATIVE_CREATE\",\"quantityProductsInStock\":-1}")
        .when()
        .post("/store")
        .then()
        .statusCode(422);

    long storeId = createStore();
    legacyGateway.createObservedCommittedStore.set(false);

    given()
        .contentType("application/json")
        .body("{\"name\":\"NEGATIVE_UPDATE\",\"quantityProductsInStock\":-1}")
        .when()
        .put("/store/" + storeId)
        .then()
        .statusCode(422);

    given()
        .contentType("application/json")
        .body("{\"name\":\"NEGATIVE_PATCH\",\"quantityProductsInStock\":-1}")
        .when()
        .patch("/store/" + storeId)
        .then()
        .statusCode(422);

    assertFalse(legacyGateway.createObservedCommittedStore.get());
    assertFalse(legacyGateway.updateObservedCommittedStore.get());
    assertFalse(legacyGateway.patchObservedCommittedStore.get());
  }

  private long createStore() {
    var response =
        given()
            .contentType("application/json")
            .body(
                "{\"name\":\""
                    + uniqueStoreName()
                    + "\",\"quantityProductsInStock\":7}")
            .when()
            .post("/store")
            .then()
            .statusCode(201)
            .extract();
    return ((Number) response.path("id")).longValue();
  }

  private String uniqueStoreName() {
    return "T_" + UUID.randomUUID().toString().replace("-", "");
  }

  private static class CommitCheckingLegacyStoreManagerGateway
      extends LegacyStoreManagerGateway {

    private final DataSource dataSource;
    private final AtomicBoolean createObservedCommittedStore = new AtomicBoolean();
    private final AtomicBoolean updateObservedCommittedStore = new AtomicBoolean();
    private final AtomicBoolean patchObservedCommittedStore = new AtomicBoolean();

    private CommitCheckingLegacyStoreManagerGateway(DataSource dataSource) {
      this.dataSource = dataSource;
    }

    @Override
    public void createStoreOnLegacySystem(Store store) {
      createObservedCommittedStore.set(isCommitted(store));
    }

    @Override
    public void updateStoreOnLegacySystem(Store store) {
      boolean committed = isCommitted(store);
      if ("PATCHED_AFTER_COMMIT".equals(store.name)) {
        patchObservedCommittedStore.set(committed);
      } else {
        updateObservedCommittedStore.set(committed);
      }
    }

    private boolean isCommitted(Store store) {
      try (Connection connection = dataSource.getConnection();
          PreparedStatement statement =
              connection.prepareStatement(
                  "SELECT name, quantityproductsinstock FROM store WHERE id = ?")) {
        statement.setLong(1, store.id);
        try (ResultSet resultSet = statement.executeQuery()) {
          return resultSet.next()
              && store.name.equals(resultSet.getString("name"))
              && store.quantityProductsInStock
                  == resultSet.getInt("quantityproductsinstock");
        }
      } catch (SQLException e) {
        throw new IllegalStateException("Could not verify committed store state", e);
      }
    }
  }
}
