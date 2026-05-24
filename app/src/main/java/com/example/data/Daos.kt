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
