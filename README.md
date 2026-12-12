# Java Code Assignment

This is a short code assignment that explores various aspects of software development, including API implementation, documentation, persistence layer handling, and testing.

## About the assignment

You will find the tasks of this assignment on [CODE_ASSIGNMENT](CODE_ASSIGNMENT.md) file

## About the code base

This is based on https://github.com/quarkusio/quarkus-quickstarts

## Functionality and assumptions

- **Products:** list, retrieve, create, update, and delete products.
- **Stores:** list, retrieve, create, update, partially update, and delete stores. Legacy-system synchronization happens only after the database transaction commits.
- **Warehouses:** list, retrieve, create, replace, and archive warehouses. Archiving is soft; archived warehouses are excluded from active queries.
- Warehouse business-unit codes and locations are required and cannot be null or blank. Codes must be unique among active warehouses, and locations must be valid; each location determines the active warehouse-count and total-capacity limits. Capacity and stock are required, must be non-negative, and stock cannot exceed capacity. Replacement keeps the same business-unit code and location, and preserves the current stock.
- The test profile expects PostgreSQL at `localhost:15432` with database, username, and password `quarkus_test`. Dev Services is disabled for tests, so PostgreSQL must already be running.
- Hibernate is configured with `drop-and-create` and loads `import.sql`; use a disposable database because its schema and data are recreated.

### Requirements

To compile and run this demo you will need:

- JDK 17+

In addition, you will need either a PostgreSQL database, or Docker to run one.

### Configuring JDK 17+

Make sure that `JAVA_HOME` environment variables has been set, and that a JDK 17+ `java` command is on the path.

## Building the demo

Execute the Maven build on the root of the project:

```sh
./mvnw package
```

### Running tests with coverage

Run the verification build without coverage:

```sh
./mvnw clean verify
```

Run it with the JaCoCo coverage profile enabled:

```sh
./mvnw clean verify -Pcoverage
```

The coverage report is generated at `target/site/jacoco/index.html`.
The JaCoCo profile generates a report but does not enforce a minimum coverage threshold.

#### Using a local PostgreSQL database for tests

The test datasource settings are already in `src/main/resources/application.properties`.
Make sure PostgreSQL is running at the configured address before running tests. If you
use a different database, update the `%test` datasource settings there.

## Running the demo

### Live coding with Quarkus

The Maven Quarkus plugin provides a development mode that supports
live coding. To try this out:

```sh
./mvnw quarkus:dev
```

In this mode you can make changes to the code and have the changes immediately applied, by just refreshing your browser.

    Hot reload works even when modifying your JPA entities.
    Try it! Even the database schema will be updated on the fly.

## (Optional) Run Quarkus in JVM mode

When you're done iterating in developer mode, you can run the application as a conventional jar file.

First compile it:

```sh
./mvnw package
```

Before running the app, make sure PostgreSQL is running. Quarkus Dev Services can start a
database for dev mode when Docker is available. Tests use the configured local database
and do not start one automatically. To start that database with Docker:

```sh
docker run -it --rm=true --name quarkus_test -e POSTGRES_USER=quarkus_test -e POSTGRES_PASSWORD=quarkus_test -e POSTGRES_DB=quarkus_test -p 15432:5432 postgres:13.3
```

Connection properties for the Agroal datasource are defined in the standard Quarkus configuration file,
`src/main/resources/application.properties`.

Then run it:

```sh
java -jar ./target/quarkus-app/quarkus-run.jar
```
    Have a look at how fast it boots.
    Or measure total native memory consumption...


## See the demo in your browser

Navigate to:

<http://localhost:8080/index.html>

Have fun, and join the team of contributors!

## Troubleshooting

Using **IntelliJ**, in case the generated code is not recognized and you have compilation failures, you may need to add `target/.../jaxrs` folder as "generated sources".