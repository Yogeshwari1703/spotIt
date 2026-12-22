package com.example.spotit

import com.example.spotit.domain.model.StorageLocation
import com.example.spotit.domain.usecase.LocationHierarchyUseCases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationHierarchyUseCasesTest {

    private val useCases = LocationHierarchyUseCases()

    private val sampleLocations = listOf(
        StorageLocation("loc_home", "Home", null, 1L),
        StorageLocation("loc_bedroom", "Bedroom", "loc_home", 2L),
        StorageLocation("loc_cupboard", "Cupboard", "loc_bedroom", 3L),
        StorageLocation("loc_drawer", "Top Drawer", "loc_cupboard", 4L),
        StorageLocation("loc_living", "Living Room", "loc_home", 5L)
    )

    @Test
    fun buildFullPath_resolvesNestedHierarchyInOrder() {
        val byId = sampleLocations.associateBy { it.id }
        val path = useCases.buildFullPath("loc_drawer", byId)
        assertEquals("Home → Bedroom → Cupboard → Top Drawer", path)
    }

    @Test
    fun buildFullPath_returnsNullForNullId() {
        assertNull(useCases.buildFullPath(null, sampleLocations.associateBy { it.id }))
    }

    @Test
    fun wouldCreateCycle_detectsSelfAndDescendantParenting() {
        assertTrue(useCases.wouldCreateCycle("loc_home", "loc_home", sampleLocations))
        assertTrue(useCases.wouldCreateCycle("loc_home", "loc_drawer", sampleLocations))
        assertTrue(useCases.wouldCreateCycle("loc_bedroom", "loc_cupboard", sampleLocations))
        assertFalse(useCases.wouldCreateCycle("loc_cupboard", "loc_living", sampleLocations))
        assertFalse(useCases.wouldCreateCycle("loc_drawer", null, sampleLocations))
    }

    @Test
    fun buildFlatHierarchyList_ordersDepthFirstWithItemCounts() {
        val result = useCases.buildFlatHierarchyList(
            locations = sampleLocations,
            itemCountsByLocation = mapOf("loc_drawer" to 3, "loc_living" to 1)
        )
        assertEquals(5, result.size)
        assertEquals("Home", result[0].location.name)
        assertEquals(0, result[0].depth)
        val drawer = result.first { it.location.id == "loc_drawer" }
        assertEquals(3, drawer.depth)
        assertEquals(3, drawer.itemCount)
    }
}
