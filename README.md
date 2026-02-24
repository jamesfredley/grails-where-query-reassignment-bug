# Reproducer: GORM where query composition fails with re-assigned variables

**PR:** https://github.com/apache/grails-core/pull/15447

**Grails:** 7.0.7 | **GORM Hibernate:** via grails-data-hibernate5

## Bug Summary

When building dynamic GORM `where` queries with conditional logic, variables that are declared without an initializer and then re-assigned inside `if/else` blocks have their criteria silently dropped. All records are returned instead of the filtered subset.

### Root Cause

The `DetachedCriteriaTransformer` AST transform only tracks variables declared with an initializer (`def query = DomainClass.where{...}`) via `visitDeclarationExpression()`. Variables that are re-assigned (`query = DomainClass.where{...}`) are `BinaryExpression` nodes, which the transformer does not handle. When the transformer encounters `query.where{...}` later, it can't find `query` in its `detachedCriteriaVariables` map, so the closure body is left untransformed. At runtime, property access in the untransformed closure resolves via `propertyMissing` to a non-mutating clone, and the criteria are silently dropped.

### Broken Pattern

```groovy
def query
if (someCondition) {
    query = DomainClass.where { visible == true }   // Silently ignored!
} else {
    query = DomainClass.where { visible == false }   // Silently ignored!
}
query = query.where { name == 'test' }               // Also broken - chaining on untracked variable
def results = query.list()                            // Returns ALL records
```

### Working Workaround

```groovy
def query = DomainClass.where { id > 0 }             // Declare with initializer
if (someCondition) {
    query = query.where { visible == true }           // Chain from tracked variable - works
} else {
    query = query.where { visible == false }          // Chain from tracked variable - works
}
def results = query.list()                            // Returns filtered results
```

### Fix

Add `visitBinaryExpression()` to `DetachedCriteriaTransformer` to detect assignments where the RHS is a `DomainClass.where{...}` call and register the LHS variable in the tracking map.

## How to Reproduce

```bash
./gradlew integrationTest
```

### Expected Result

Both tests PASS:

- `"BUG - where query with re-assigned variable ignores criteria"` - asserts the BUGGY behavior (returns all 5 records instead of 3 visible ones)
- `"WORKAROUND - where query with initialized variable works correctly"` - asserts the correct behavior using the workaround pattern

### Project Structure

```
grails-app/
  conf/application.yml                              - H2 in-memory database
  domain/com/example/Resource.groovy                 - Domain with name, type, visible fields
  services/com/example/ResourceQueryService.groovy   - Broken pattern + working workaround
src/
  integration-test/groovy/com/example/
    WhereQueryReassignmentSpec.groovy                - Integration test proving the bug
```
