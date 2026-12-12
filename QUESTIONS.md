# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
1. I would gradually make the architecture more consistent across Product, Store, and Warehouse. I would keep service or use-case ports separate from repository ports: services would hold the business logic and depend on repository interfaces, while repository adapters would handle database access. I would also keep persistence entities separate from domain models so database-specific details do not leak into business logic. Finally, I would centralize exception handling, mapping application or domain errors to consistent HTTP responses at the API boundary rather than scattering that logic through resources. This separation would make the business logic easier to test, persistence easier to change, and error responses more consistent. I would introduce it incrementally with regression tests, preserving existing behavior and transaction boundaries, rather than rewriting everything at once.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
2. OpenAPI provides a readable, version-controlled contract. YAML is easy to review, and the OpenAPI standard is language- and platform-independent, allowing teams to reuse it for documentation, generated clients, and environment-specific server URLs (without putting secrets in the specification). Here, it generates the Warehouse interface and models while the implementation remains handwritten. The trade-offs are generator constraints and the fact that a specification does not guarantee runtime behavior: a response filter sets Warehouse creation to 201, which an integration test verifies. Handwritten Product and Store endpoints are flexible but their contracts can drift. I would use OpenAPI-first for stable or external APIs, keep business logic handwritten, and require explicit documentation and tests for simpler handwritten APIs.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
3. I would prioritize tests based on risk and impact. I’d start with tests for core features to catch serious problems early. For each change, I’d check what could be affected and add focused unit tests for business rules and edge cases, followed by database and REST integration tests for important flows. In CI, I’d run the tests and JaCoCo report, then enforce agreed coverage and code-quality/security rules through configured quality gates such as SonarQube.
```