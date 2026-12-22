package com.example.spotit.core.navigation

import android.net.Uri

object SpotItRoutes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val ITEMS = "items"
    const val LOCATIONS = "locations"
    const val REMINDERS = "reminders"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val QR_SCAN = "qr_scan"
    const val QR_BOXES = "qr_boxes"

    const val ADD_EDIT_ITEM = "item_editor?itemId={itemId}&locationId={locationId}&boxId={boxId}"
    const val ITEM_DETAIL = "item/{itemId}"
    const val LOCATION_DETAIL = "location/{locationId}"
    const val QR_BOX_DETAIL = "qr_box/{boxId}"
    const val ITEMS_BY_CATEGORY = "items?categoryId={categoryId}"
    const val REMINDERS_FOR_ITEM = "reminders?itemId={itemId}"

    fun addItem(locationId: String? = null, boxId: String? = null): String =
        "item_editor?locationId=${Uri.encode(locationId ?: "")}&boxId=${Uri.encode(boxId ?: "")}"

    fun editItem(itemId: String): String =
        "item_editor?itemId=${Uri.encode(itemId)}"

    fun itemDetail(itemId: String): String =
        "item/${Uri.encode(itemId)}"

    fun locationDetail(locationId: String): String =
        "location/${Uri.encode(locationId)}"

    fun qrBoxDetail(boxId: String): String =
        "qr_box/${Uri.encode(boxId)}"

    fun itemsByCategory(categoryId: String): String =
        "items?categoryId=${Uri.encode(categoryId)}"

    fun remindersForItem(itemId: String): String =
        "reminders?itemId=${Uri.encode(itemId)}"
}
