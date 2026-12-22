package com.example.spotit.domain.usecase

import com.example.spotit.domain.model.LocationWithPath
import com.example.spotit.domain.model.StorageLocation
import javax.inject.Inject

/**
 * Pure domain logic for managing hierarchical storage locations,
 * resolving readable paths ("Home → Bedroom → Cupboard → Top Drawer"),
 * and preventing circular parent-child relationships.
 */
class LocationHierarchyUseCases @Inject constructor() {

    fun buildFullPath(
        locationId: String?,
        locationsById: Map<String, StorageLocation>,
        separator: String = " → "
    ): String? {
        if (locationId == null) return null
        val segments = mutableListOf<String>()
        val visited = mutableSetOf<String>()
        var currentId: String? = locationId

        while (currentId != null && visited.add(currentId)) {
            val location = locationsById[currentId] ?: break
            segments.add(location.name)
            currentId = location.parentLocationId
        }

        return if (segments.isEmpty()) null else segments.asReversed().joinToString(separator)
    }

    fun getDepth(
        locationId: String,
        locationsById: Map<String, StorageLocation>
    ): Int {
        var depth = 0
        val visited = mutableSetOf<String>()
        var current = locationsById[locationId]?.parentLocationId
        while (current != null && visited.add(current)) {
            depth++
            current = locationsById[current]?.parentLocationId
        }
        return depth
    }

    /**
     * Returns true if setting [candidateParentId] as the parent of [locationId]
     * would introduce a cycle (self-parenting or assigning a descendant as parent).
     */
    fun wouldCreateCycle(
        locationId: String,
        candidateParentId: String?,
        allLocations: List<StorageLocation>
    ): Boolean {
        if (candidateParentId == null) return false
        if (locationId == candidateParentId) return true

        val byId = allLocations.associateBy { it.id }
        val visited = mutableSetOf<String>()
        var currentId: String? = candidateParentId

        while (currentId != null && visited.add(currentId)) {
            if (currentId == locationId) return true
            currentId = byId[currentId]?.parentLocationId
        }
        return false
    }

    fun getDescendantIds(
        rootLocationId: String,
        allLocations: List<StorageLocation>
    ): Set<String> {
        val childrenByParent = allLocations.groupBy { it.parentLocationId }
        val result = mutableSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(rootLocationId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (child in childrenByParent[current].orEmpty()) {
                if (result.add(child.id)) {
                    queue.add(child.id)
                }
            }
        }
        return result
    }

    fun buildFlatHierarchyList(
        locations: List<StorageLocation>,
        itemCountsByLocation: Map<String, Int>
    ): List<LocationWithPath> {
        val byId = locations.associateBy { it.id }
        val childrenByParent = locations.groupBy { it.parentLocationId }
        val ordered = mutableListOf<LocationWithPath>()
        val visited = mutableSetOf<String>()

        fun visit(loc: StorageLocation, depth: Int) {
            if (!visited.add(loc.id)) return
            val path = buildFullPath(loc.id, byId) ?: loc.name
            ordered.add(
                LocationWithPath(
                    location = loc,
                    fullPath = path,
                    depth = depth,
                    itemCount = itemCountsByLocation[loc.id] ?: 0
                )
            )
            childrenByParent[loc.id]
                .orEmpty()
                .sortedBy { it.name.lowercase() }
                .forEach { child -> visit(child, depth + 1) }
        }

        locations
            .filter { it.parentLocationId == null || !byId.containsKey(it.parentLocationId) }
            .sortedBy { it.name.lowercase() }
            .forEach { root -> visit(root, 0) }

        return ordered
    }
}
