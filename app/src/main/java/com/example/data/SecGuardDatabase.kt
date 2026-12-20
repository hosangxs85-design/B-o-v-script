package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class SecGuardConverters {
    @TypeConverter
    fun fromThreatLevel(value: ThreatLevel): String = value.name

    @TypeConverter
    fun toThreatLevel(value: String): ThreatLevel =
        runCatching { ThreatLevel.valueOf(value) }.getOrDefault(ThreatLevel.CAUTION)

    @TypeConverter
    fun fromAlertType(value: AlertType): String = value.name

    @TypeConverter
    fun toAlertType(value: String): AlertType =
        runCatching { AlertType.valueOf(value) }.getOrDefault(AlertType.LINK)

    @TypeConverter
    fun fromBlacklistType(value: BlacklistType): String = value.name

    @TypeConverter
    fun toBlacklistType(value: String): BlacklistType =
        runCatching { BlacklistType.valueOf(value) }.getOrDefault(BlacklistType.PHONE)
}

@Database(
    entities = [BlacklistEntry::class, SecurityAlert::class, ScanRecord::class, CleanRecord::class],
    version = 1,
    exportSchema = false,
)
@TypeConverters(SecGuardConverters::class)
abstract class SecGuardDatabase : RoomDatabase() {
    abstract fun blacklistDao(): BlacklistDao
    abstract fun alertDao(): AlertDao
    abstract fun scanDao(): ScanDao
    abstract fun cleanDao(): CleanDao

    companion object {
        @Volatile
        private var INSTANCE: SecGuardDatabase? = null

        fun getInstance(context: Context): SecGuardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SecGuardDatabase::class.java,
                    "secguard.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
