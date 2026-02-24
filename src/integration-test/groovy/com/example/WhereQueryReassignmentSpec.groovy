package com.example

import grails.testing.mixin.integration.Integration
import grails.gorm.transactions.Rollback
import spock.lang.Specification

/**
 * Reproducer for GORM where query composition bug with re-assigned variables.
 *
 * Run: ./gradlew integrationTest
 *
 * The test "BUG" demonstrates the broken behavior - it PASSES by asserting
 * the INCORRECT results. When the fix is applied, this test would need
 * to be updated to assert the correct results.
 */
@Integration
@Rollback
class WhereQueryReassignmentSpec extends Specification {

    ResourceQueryService resourceQueryService

    def setup() {
        new Resource(name: 'Web Server 1', type: 'compute', visible: true).save(flush: true)
        new Resource(name: 'Web Server 2', type: 'compute', visible: true).save(flush: true)
        new Resource(name: 'DB Server', type: 'database', visible: true).save(flush: true)
        new Resource(name: 'Archived VM', type: 'compute', visible: false).save(flush: true)
        new Resource(name: 'Hidden DB', type: 'database', visible: false).save(flush: true)
    }

    def "BUG - where query with re-assigned variable ignores criteria"() {
        when: "querying for visible resources using the broken pattern"
        List<Resource> visibleResults = resourceQueryService.findResources(true)

        then: """
            BUG: The visible==true criterion is silently dropped because the
            DetachedCriteriaTransformer fails to track the re-assigned variable.
            All 5 resources are returned instead of just the 3 visible ones.
        """
        visibleResults.size() == 5

        // CORRECT behavior (uncomment when fix is applied):
        // visibleResults.size() == 3
        // visibleResults.every { it.visible == true }
    }

    def "WORKAROUND - where query with initialized variable works correctly"() {
        when: "querying for visible resources using the workaround pattern"
        List<Resource> visibleResults = resourceQueryService.findResourcesWorkaround(true)

        then: "only visible resources are returned"
        visibleResults.size() == 3
        visibleResults.every { it.visible == true }

        when: "querying for hidden resources"
        List<Resource> hiddenResults = resourceQueryService.findResourcesWorkaround(false)

        then: "only hidden resources are returned"
        hiddenResults.size() == 2
        hiddenResults.every { it.visible == false }
    }
}
