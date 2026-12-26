# Contributing

Thanks for taking the time to contribute to JournalFlow.

## Before opening a pull request

1. Open an issue first for substantial changes so the scope can be agreed on.
2. Keep changes focused and preserve existing API behavior unless the issue calls for a breaking change.
3. Use Java 21 and follow the existing Spring Boot and Maven conventions.
4. Do not commit credentials, local `.env` files, database exports, or personal data.
5. Add or update focused tests for behavior changes.
6. Update the README or API documentation when public behavior changes.

## Local validation

Docker must be available because integration tests use MongoDB and Redis Testcontainers.

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress clean verify
docker build --pull -t journalflow:local .
```

## Pull requests

- Target `main` unless a maintainer asks you to target another branch.
- Describe the behavior change, any configuration impact, and the validation performed.
- Resolve review feedback and keep the pull request free of unrelated generated files.
- The CI workflow must pass before a pull request is considered ready.

Repository maintainers make the final merge decision.
