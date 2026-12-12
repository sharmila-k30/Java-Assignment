# Questions

Here we have 3 questions related to the code base for you to answer. It is not about right or wrong, but more about what's the reasoning behind your decisions.

1. In this code base, we have some different implementation strategies when it comes to database access layer and manipulation. If you would maintain this code base, would you refactor any of those? Why?

**Answer:**
```txt
1. I would gradually move the Product and Store persistence operations toward the same separation already used by the Warehouse flow: domain use cases depend on ports, and repository adapters contain Panache/database details. The current Active Record style is concise and works well for simple CRUD, but static calls such as `Store.findById` couple business operations directly to persistence and make isolated tests harder. The Warehouse port makes its business rules easier to exercise with a test double. I would not do a broad rewrite just for consistency; I would refactor as behavior changes, preserving the existing endpoints and adding regression tests.
```
----
2. When it comes to API spec and endpoints handlers, we have an Open API yaml file for the `Warehouse` API from which we generate code, but for the other endpoints - `Product` and `Store` - we just coded directly everything. What would be your thoughts about what are the pros and cons of each approach and what would be your choice?

**Answer:**
```txt
2. The Warehouse OpenAPI file gives the API contract a clear source of truth and can generate consistent request/response types and endpoint interfaces. That helps documentation and client generation, but generated signatures can limit implementation choices, and annotations in the spec do not always enforce runtime behavior. In this assignment, the generated create method returned HTTP 200 even though the OpenAPI contract specifies 201, so I had to verify the actual response rather than assume the spec was enforced. Handwritten Product and Store endpoints are flexible and easy to customize, but their contracts can drift unless maintained and tested. For externally consumed APIs, I would prefer OpenAPI-first generation with handwritten adapters and integration tests for status codes; for small internal endpoints, handwritten APIs can be reasonable if the contract is still explicit.
```
----
3. Given the need to balance thorough testing with time and resource constraints, how would you prioritize and implement tests for this project? Which types of tests would you focus on, and how would you ensure test coverage remains effective over time?

**Answer:**
```txt
3. I would start with tests for domain rules and their boundaries: duplicate business-unit codes, invalid locations, warehouse-count and aggregate-capacity limits, stock constraints, and replacement/archive behavior. Then I would add REST integration tests for specified status codes and database-backed behavior, including the Store legacy callback running only after commit and not after rollback. I would keep regression tests for existing Product and Store endpoints and make test doubles preserve the same soft-archive semantics as the repository. I would review coverage by domain rule, not just line count, while using the assignment's 80% domain-coverage target as a check. This was my first AI-agent-assisted assignment as a senior Java developer; it reinforced that generated code is only a starting point. The full test run exposed behaviors that needed checking against the real contract, such as status codes and validation paths.
```