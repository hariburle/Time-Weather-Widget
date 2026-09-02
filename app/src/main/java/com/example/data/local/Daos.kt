package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationDao {
    @Query("SELECT * FROM saved_locations ORDER BY orderIndex ASC, id ASC")
    fun getAllLocations(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations ORDER BY orderIndex ASC, id ASC")
    suspend fun getAllLocationsList(): List<SavedLocationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocation(location: SavedLocationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocations(locations: List<SavedLocationEntity>)

    @Update
    suspend fun updateLocation(location: SavedLocationEntity)

    @Query("DELETE FROM saved_locations WHERE id = :id")
    suspend fun deleteLocationById(id: Long)

    @Query("DELETE FROM saved_locations WHERE isCurrentLocation = 1")
    suspend fun deleteCurrentLocation()

    @Query("SELECT COUNT(*) FROM saved_locations")
    suspend fun getLocationCount(): Int
}

@Dao
interface ConfigDao {
    @Query("SELECT * FROM widget_config WHERE configId = 1 LIMIT 1")
    fun getWidgetConfig(): Flow<WidgetConfigEntity?>

    @Query("SELECT * FROM widget_config WHERE configId = 1 LIMIT 1")
    suspend fun getWidgetConfigDirect(): WidgetConfigEntity?

    @Query("SELECT * FROM widget_config WHERE configId = :configId LIMIT 1")
    fun getWidgetConfig(configId: Int): Flow<WidgetConfigEntity?>

    @Query("SELECT * FROM widget_config WHERE configId = :configId LIMIT 1")
    suspend fun getWidgetConfigDirect(configId: Int): WidgetConfigEntity?

    @Query("SELECT * FROM widget_config")
    fun getAllConfigsFlow(): Flow<List<WidgetConfigEntity>>

    @Query("SELECT * FROM widget_config")
    suspend fun getAllConfigsList(): List<WidgetConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWidgetConfig(config: WidgetConfigEntity)

    @Query("DELETE FROM widget_config WHERE configId = :configId")
    suspend fun deleteConfig(configId: Int)

    @Query("DELETE FROM widget_config WHERE configId NOT IN (:activeConfigIds) AND configId != 1")
    suspend fun pruneOrphanConfigs(activeConfigIds: List<Int>)

    @Query("DELETE FROM widget_config WHERE configId != 1")
    suspend fun deleteAllConfigsExceptDefault()
}

@Dao
interface AllergyAlertDao {
    @Query("SELECT * FROM allergy_alert_config WHERE id = 1 LIMIT 1")
    fun getAllergyConfigFlow(): Flow<AllergyAlertEntity?>

    @Query("SELECT * FROM allergy_alert_config WHERE id = 1 LIMIT 1")
    suspend fun getAllergyConfigDirect(): AllergyAlertEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAllergyConfig(config: AllergyAlertEntity)

    @Query("UPDATE allergy_alert_config SET lastNotifiedDate = :date, lastPollenNotifiedDate = :date, lastNotifiedLocation = :location WHERE id = 1")
    suspend fun updateLastNotified(date: String, location: String)

    @Query("UPDATE allergy_alert_config SET lastPollenNotifiedDate = :date, lastNotifiedDate = :date, lastNotifiedLocation = :location WHERE id = 1")
    suspend fun updateLastPollenNotified(date: String, location: String)

    @Query("UPDATE allergy_alert_config SET lastMedicationNotifiedDate = :date WHERE id = 1")
    suspend fun updateLastMedicationNotified(date: String)

    @Query("UPDATE allergy_alert_config SET medicationTakenDate = :date WHERE id = 1")
    suspend fun updateMedicationTakenDate(date: String)
}

@Dao
interface CachedWeatherDao {
    @Query("SELECT * FROM cached_weather WHERE locationKey = :key LIMIT 1")
    suspend fun getCachedWeather(key: String): CachedWeatherEntity?

    @Query("SELECT * FROM cached_weather ORDER BY lastUpdatedMillis DESC LIMIT 1")
    suspend fun getLatestCachedWeather(): CachedWeatherEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCachedWeather(cachedWeather: CachedWeatherEntity)

    @Query("SELECT * FROM cached_weather")
    suspend fun getAllCachedWeather(): List<CachedWeatherEntity>
}


