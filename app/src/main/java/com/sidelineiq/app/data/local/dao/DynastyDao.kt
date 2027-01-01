package com.sidelineiq.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DynastyDao {

    @Query("SELECT * FROM dynasty_budgets WHERE programId = :programId ORDER BY seasonYear DESC LIMIT 1")
    fun observeActiveBudget(programId: Long): Flow<DynastyBudgetEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBudget(budget: DynastyBudgetEntity): Long

    @Query("SELECT * FROM nil_valuations WHERE programId = :programId ORDER BY expectedNilThousands DESC")
    fun observeNilValuations(programId: Long): Flow<List<NilValuationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNilValuation(valuation: NilValuationEntity): Long

    @Delete
    suspend fun deleteNilValuation(valuation: NilValuationEntity)

    @Query("SELECT * FROM cfb_recruits WHERE programId = :programId ORDER BY starRating DESC, leadMarginPoints ASC")
    fun observeRecruits(programId: Long): Flow<List<CfbRecruitEntity>>

    @Query("SELECT * FROM cfb_recruits WHERE exportToMaddenDraftStoryline IS NOT NULL")
    fun observeGraduatingStorylinePlayers(): Flow<List<CfbRecruitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecruit(recruit: CfbRecruitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecruits(recruits: List<CfbRecruitEntity>)

    @Update
    suspend fun updateRecruit(recruit: CfbRecruitEntity)

    @Delete
    suspend fun deleteRecruit(recruit: CfbRecruitEntity)

    // [W004.7] Full-table snapshot & restore queries
    @Query("SELECT * FROM dynasty_budgets ORDER BY id ASC")
    suspend fun getAllBudgets(): List<DynastyBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllBudgets(budgets: List<DynastyBudgetEntity>)

    @Query("SELECT * FROM nil_valuations ORDER BY id ASC")
    suspend fun getAllNilValuations(): List<NilValuationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllNilValuations(valuations: List<NilValuationEntity>)

    @Query("SELECT * FROM cfb_recruits ORDER BY id ASC")
    suspend fun getAllRecruits(): List<CfbRecruitEntity>
}
