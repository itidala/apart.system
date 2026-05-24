package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DuesDao {
    @Query("SELECT * FROM dues_table ORDER BY period DESC, flatNo ASC")
    fun getAllDues(): Flow<List<Dues>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDues(dues: Dues)

    @Update
    suspend fun updateDues(dues: Dues)

    @Delete
    suspend fun deleteDues(dues: Dues)

    @Query("UPDATE dues_table SET isPaid = :isPaid, paymentDate = :paymentDate WHERE id = :id")
    suspend fun updatePaymentStatus(id: Int, isPaid: Boolean, paymentDate: Long?)
}

@Dao
interface ProposalDao {
    @Query("SELECT * FROM proposal_table ORDER BY timestamp DESC")
    fun getAllProposals(): Flow<List<Proposal>>

    @Query("SELECT * FROM proposal_table WHERE id = :id")
    suspend fun getProposalById(id: Int): Proposal?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProposal(proposal: Proposal): Long

    @Update
    suspend fun updateProposal(proposal: Proposal)

    @Delete
    suspend fun deleteProposal(proposal: Proposal)
}

@Dao
interface UserVoteDao {
    @Query("SELECT * FROM user_vote_table WHERE proposalId = :proposalId AND voterFlatNo = :voterFlatNo LIMIT 1")
    fun getVote(proposalId: Int, voterFlatNo: String): Flow<UserVote?>

    @Query("SELECT * FROM user_vote_table WHERE proposalId = :proposalId AND voterFlatNo = :voterFlatNo LIMIT 1")
    suspend fun getVoteOneShot(proposalId: Int, voterFlatNo: String): UserVote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVote(vote: UserVote)

    @Query("SELECT * FROM user_vote_table WHERE proposalId = :proposalId")
    fun getVotesForProposal(proposalId: Int): Flow<List<UserVote>>
}

@Dao
interface SystemSettingDao {
    @Query("SELECT * FROM system_settings WHERE key = :key LIMIT 1")
    suspend fun getSetting(key: String): SystemSetting?

    @Query("SELECT * FROM system_settings")
    fun getAllSettingsFlow(): Flow<List<SystemSetting>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetting(setting: SystemSetting)
}

@Dao
interface KumbaraDao {
    @Query("SELECT * FROM kumbara_table ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<KumbaraTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: KumbaraTransaction)
}

@Dao
interface SharedItemDao {
    @Query("SELECT * FROM shared_item_table ORDER BY timestamp DESC")
    fun getAllSharedItems(): Flow<List<SharedItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSharedItem(item: SharedItem)

    @Delete
    suspend fun deleteSharedItem(item: SharedItem)
}

@Dao
interface GoldDayDao {
    @Query("SELECT * FROM gold_day_table ORDER BY timestamp DESC")
    fun getAllGoldDays(): Flow<List<GoldDay>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoldDay(goldDay: GoldDay): Long

    @Update
    suspend fun updateGoldDay(goldDay: GoldDay)

    @Delete
    suspend fun deleteGoldDay(goldDay: GoldDay)
}

@Dao
interface GoldDayMemberDao {
    @Query("SELECT * FROM gold_day_member_table WHERE goldDayId = :goldDayId ORDER BY turnOrder ASC")
    fun getMembersFlow(goldDayId: Int): Flow<List<GoldDayMember>>

    @Query("SELECT * FROM gold_day_member_table WHERE goldDayId = :goldDayId ORDER BY turnOrder ASC")
    suspend fun getMembersOnce(goldDayId: Int): List<GoldDayMember>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMember(member: GoldDayMember)

    @Update
    suspend fun updateMember(member: GoldDayMember)

    @Query("UPDATE gold_day_member_table SET isPaidForCurrentRound = :isPaid WHERE id = :id")
    suspend fun updateMemberPaymentStatus(id: Int, isPaid: Boolean)

    @Query("UPDATE gold_day_member_table SET isPaidForCurrentRound = 0 WHERE goldDayId = :goldDayId")
    suspend fun resetMemberPaymentsForRound(goldDayId: Int)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expense_table ORDER BY date DESC")
    fun getAllExpenses(): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: Expense)

    @Delete
    suspend fun deleteExpense(expense: Expense)
}

