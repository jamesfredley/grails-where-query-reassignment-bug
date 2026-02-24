package com.example

import grails.gorm.DetachedCriteria
import grails.gorm.transactions.Transactional

/**
 * Demonstrates the GORM where query composition bug.
 *
 * When a where query variable is declared without an initializer and then
 * re-assigned inside if/else blocks, the AST transform fails to track
 * the variable, causing criteria to be silently dropped.
 */
@Transactional(readOnly = true)
class ResourceQueryService {

    /**
     * This method demonstrates the BROKEN pattern.
     * The where query assigned via re-assignment inside if/else is silently ignored.
     *
     * @param onlyVisible if true, filter to visible resources; if false, filter to hidden
     * @param type optional type filter
     * @return list of matching resources
     */
    List<Resource> findResources(boolean onlyVisible, String type = null) {
        def query
        if (onlyVisible) {
            query = Resource.where { visible == true }
        } else {
            query = Resource.where { visible == false }
        }

        if (type) {
            query = query.where { type == type }
        }

        return query.list()
    }

    /**
     * This method demonstrates the WORKING pattern.
     * Starting with an initializer makes the AST transform track the variable correctly.
     *
     * @param onlyVisible if true, filter to visible resources; if false, filter to hidden
     * @param type optional type filter
     * @return list of matching resources
     */
    List<Resource> findResourcesWorkaround(boolean onlyVisible, String type = null) {
        // Works because the variable is declared with an initializer
        def query = Resource.where { id > 0 }

        if (onlyVisible) {
            query = query.where { visible == true }
        } else {
            query = query.where { visible == false }
        }

        if (type) {
            query = query.where { type == type }
        }

        return query.list()
    }
}
