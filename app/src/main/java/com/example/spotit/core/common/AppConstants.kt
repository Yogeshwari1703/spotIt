package com.example.spotit.core.common

object AppConstants {
    const val DATABASE_NAME = "spotit_database.db"
    const val DATASTORE_NAME = "spotit_preferences"

    const val IMAGE_DIR_NAME = "item_images"
    const val VOICE_NOTE_DIR_NAME = "voice_notes"
    const val QR_DIR_NAME = "qr_codes"
    const val EXPORT_DIR_NAME = "exports"

    const val QR_SCHEME_BOX_PREFIX = "spotit://box/"
    const val QR_SCHEME_ITEM_PREFIX = "spotit://item/"

    const val CHANNEL_REMINDERS_ID = "spotit_reminders_channel"
    const val CHANNEL_SYNC_ID = "spotit_sync_channel"

    const val DEEP_LINK_ITEM_URI = "spotit://spotit/item/"
    const val DEEP_LINK_BOX_URI = "spotit://spotit/box/"

    const val MAX_IMAGE_DIMENSION_PX = 1280
    const val JPEG_QUALITY = 82
    const val MAX_VOICE_NOTE_DURATION_MS = 10 * 60 * 1000L // 10 minutes
    const val SYNC_RETRY_MAX_ATTEMPTS = 3
    const val NETWORK_TIMEOUT_SECONDS = 20L
}
