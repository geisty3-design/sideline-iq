package com.sidelineiq.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FranchiseDao {

    @Query("SELECT * FROM madden_player_contracts WHERE programId = :programId ORDER BY (baseSalaryMillions + proratedBonusMillions) DESC")
    fun observeRosterContracts(programId: Long): Flow<List<MaddenPlayerContractEntity>>

    @Query("SELECT * FROM madden_player_contracts WHERE externalMaddenRosterId = :externalId LIMIT 1")
    suspend fun findByExternalMaddenId(externalId: String): MaddenPlayerContractEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContract(contract: MaddenPlayerContractEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContracts(contracts: List<MaddenPlayerContractEntity>)

    @Update
    suspend fun updateContract(contract: MaddenPlayerContractEntity)

    @Delete
    suspend fun deleteContract(contract: MaddenPlayerContractEntity)

    @Transaction
    suspend fun upsertFromCompanionWebhook(incoming: List<MaddenPlayerContractEntity>) {
        for (item in incoming) {
            val existing = item.externalMaddenRosterId?.let { findByExternalMaddenId(it) }
            if (existing != null) {
                updateContract(
                    item.copy(
                        id = existing.id,
                        plannedCapAction = existing.plannedCapAction
                    )
                )
            } else {
                upsertContract(item)
            }
        }
    }

    @Query("SELECT * FROM madden_draft_prospects WHERE programId = :programId ORDER BY customBoardRank ASC")
    fun observeDraftBoard(programId: Long): Flow<List<MaddenDraftProspectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraftProspect(prospect: MaddenDraftProspectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraftProspects(prospects: List<MaddenDraftProspectEntity>)

    @Delete
    suspend fun deleteDraftProspect(prospect: MaddenDraftProspectEntity)

    // [W004.7] Full-table snapshot queries
    @Query("SELECT * FROM madden_player_contracts ORDER BY id ASC")
    suspend fun getAllContracts(): List<MaddenPlayerContractEntity>

    @Query("SELECT * FROM madden_draft_prospects ORDER BY id ASC")
    suspend fun getAllDraftProspects(): List<MaddenDraftProspectEntity>
}
