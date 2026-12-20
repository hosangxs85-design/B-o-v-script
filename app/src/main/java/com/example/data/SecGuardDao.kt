package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BlacklistDao {
    @Query("SELECT * FROM blacklist_entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlacklistEntry>>

    @Query("SELECT * FROM blacklist_entries WHERE type = :type ORDER BY createdAt DESC")
    fun observeByType(type: BlacklistType): Flow<List<BlacklistEntry>>

    @Query("SELECT * FROM blacklist_entries WHERE normalizedValue = :normalized AND type = :type LIMIT 1")
    suspend fun findMatch(normalized: String, type: BlacklistType): BlacklistEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BlacklistEntry): Long

    @Query("UPDATE blacklist_entries SET blockedCount = blockedCount + 1 WHERE id = :id")
    suspend fun incrementBlockedCount(id: Long)

    @Delete
    suspend fun delete(entry: BlacklistEntry)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM security_alerts ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<SecurityAlert>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: SecurityAlert): Long

    @Query("UPDATE security_alerts SET isResolved = 1 WHERE id = :id")
    suspend fun markResolved(id: Long)

    @Query("DELETE FROM security_alerts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM security_alerts")
    suspend fun clearAll()
}

@Dao
interface ScanDao {
    @Query("SELECT * FROM scan_records ORDER BY timestamp DESC LIMIT 50")
    fun observeRecent(): Flow<List<ScanRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ScanRecord): Long

    @Query("DELETE FROM scan_records")
    suspend fun clearAll()
}

@Dao
interface CleanDao {
    @Query("SELECT * FROM clean_records ORDER BY timestamp DESC LIMIT 20")
    fun observeRecent(): Flow<List<CleanRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: CleanRecord): Long
}
