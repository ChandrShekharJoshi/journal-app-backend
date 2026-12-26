# Production Plan Research

**Date**: 2026-12-26

## Database Decision

### MongoDB — retain

**Benefits**:

- Fits the current flexible journal document model.
- Spring Data MongoDB is already integrated.
- Journal entries do not require complex relational joins.
- Lower initial migration effort.
- Good enough for per-user document retrieval and tags if indexed correctly.

**Costs**:

- Cross-document transactional guarantees require deliberate design.
- User-to-journal references use `@DBRef`, which is less efficient than explicit ownership filtering.
- Schema drift is possible without migration discipline.
- Aggregate queries and relational reporting can become harder.

**Use MongoDB when**:

- Journal entry remains the main extensible JSON-like entity.
- Document search, tags and version history evolve rapidly.
- Resume goal is MongoDB/Spring Data and Redis caching.

### PostgreSQL — migrate

**Benefits**:

- Strong ACID transactions.
- Mature indexing and migration ecosystem.
- Easier relational ownership and audit modeling.
- Better for pagination, filtering and reporting.
- More common in enterprise and tier-1 backend interviews.

**Costs**:

- Requires schema/migration work.
- Version history and flexible tags require normalized models.
- More initial implementation than retaining MongoDB.
- JPA mappings and transaction boundaries need careful implementation.

**Use PostgreSQL when**:

- Transactions and referential integrity are primary.
- The project becomes multi-user/team based.
- Audit and reporting features become important.
- Enterprise-style relational design is expected.

## Recommendation

For this first production pass, **retain MongoDB** and explicitly document transaction/index limitations.

Reason:

1. The existing app already uses MongoDB and has a feature-complete path.
2. Migrating database engines would add risk before authentication, pagination, testing and security are fixed.
3. MongoDB can be portfolio-relevant if indexing, repository methods, cache design and data ownership are explained accurately.
4. A PostgreSQL migration can become a second migration task after the project is stable.

PostgreSQL becomes the preferred choice if the project is expanded to teams, shared workspaces, billing, double-entry finance or strict transactional reporting.

## Decision Gate

Proceed with MongoDB if all these remain true:

- Journal entries remain per-user documents.
- Tags/categories do not require complex joins.
- No strict cross-collection multi-document transaction is needed.
- Search requirements can be served by MongoDB indexes or external search later.

Reopen the PostgreSQL decision if any becomes true:

- Team members share and edit entries.
- Transactions span user, entry, role and audit records.
- Financial or compliance-grade audit guarantees are required.
- Analytics/reporting require many joins or SQL-specific indexes.

## Baseline Runtime Finding

`mvnw test` currently fails before test execution because stale compiled classes are newer than the active Java runtime.

Evidence:

```text
class file version 69.0
only runtime class version 63.0 is supported
```

Required resolution:

1. Clean `target/` output.
2. Verify JDK 17 is used for Maven and tests.
3. Remove stale IDE-generated target files.
4. Run `mvnw clean test` again.
