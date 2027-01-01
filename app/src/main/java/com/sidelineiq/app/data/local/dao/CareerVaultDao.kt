package com.sidelineiq.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CareerVaultDao {

    // ==================== OVERALL GAMING & DYNASTY MASTER LIST ====================
    @Query("SELECT * FROM gaming_campaigns ORDER BY CASE WHEN statusLabel = 'ACTIVE' THEN 0 WHEN statusLabel = 'ONLINE LEAGUE' THEN 1 ELSE 2 END, createdAtEpochMs DESC")
    fun observeAllCampaigns(): Flow<List<GamingCampaignEntity>>

    @Query("SELECT * FROM gaming_campaigns ORDER BY id ASC")
    suspend fun getAllCampaigns(): List<GamingCampaignEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaign(campaign: GamingCampaignEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCampaigns(campaigns: List<GamingCampaignEntity>)

    @Update
    suspend fun updateCampaign(campaign: GamingCampaignEntity)

    @Delete
    suspend fun deleteCampaign(campaign: GamingCampaignEntity)

    // ==================== YEAR-BY-YEAR DYNASTY / FRANCHISE SEASON LEDGER ====================
    @Query("SELECT * FROM dynasty_season_records ORDER BY seasonYear DESC, id DESC")
    fun observeAllSeasonRecords(): Flow<List<DynastySeasonRecordEntity>>

    @Query("SELECT * FROM dynasty_season_records ORDER BY id ASC")
    suspend fun getAllSeasonRecords(): List<DynastySeasonRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSeasonRecord(record: DynastySeasonRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSeasonRecords(records: List<DynastySeasonRecordEntity>)

    @Delete
    suspend fun deleteSeasonRecord(record: DynastySeasonRecordEntity)

    // ==================== PLAYER & GAME STATS TRACKER ====================
    @Query("SELECT * FROM player_stat_lines ORDER BY seasonYear DESC, (passYards + rushYards + receivingYards + totalTackles * 10 + sacksTenths * 3) DESC, id DESC")
    fun observeAllPlayerStats(): Flow<List<PlayerStatLineEntity>>

    @Query("SELECT * FROM player_stat_lines ORDER BY id ASC")
    suspend fun getAllPlayerStats(): List<PlayerStatLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlayerStatLine(statLine: PlayerStatLineEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPlayerStats(statLines: List<PlayerStatLineEntity>)

    @Update
    suspend fun updatePlayerStatLine(statLine: PlayerStatLineEntity)

    @Delete
    suspend fun deletePlayerStatLine(statLine: PlayerStatLineEntity)

    // ==================== CUSTOM FREEFORM SPREADSHEET ROWS ====================
    @Query("SELECT * FROM custom_spreadsheet_rows ORDER BY sheetName ASC, isHeaderRow DESC, rowOrder ASC, id ASC")
    fun observeAllCustomSheetRows(): Flow<List<CustomSpreadsheetRowEntity>>

    @Query("SELECT * FROM custom_spreadsheet_rows ORDER BY id ASC")
    suspend fun getAllCustomSheetRows(): List<CustomSpreadsheetRowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomSheetRow(row: CustomSpreadsheetRowEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllCustomSheetRows(rows: List<CustomSpreadsheetRowEntity>)

    @Delete
    suspend fun deleteCustomSheetRow(row: CustomSpreadsheetRowEntity)

    @Query("DELETE FROM custom_spreadsheet_rows WHERE sheetName = :sheetName")
    suspend fun deleteCustomSheetByName(sheetName: String)
}
