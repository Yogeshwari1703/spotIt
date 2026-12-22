package com.example.spotit.data.local.database

import androidx.room.migration.Migration

/**
 * Explicit Room migrations registry.
 * Production database builder never uses fallbackToDestructiveMigration so user data is preserved.
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
