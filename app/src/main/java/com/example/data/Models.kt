package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dues_table")
data class Dues(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tenantName: String,
    val flatNo: String,
    val period: String, // e.g., "Mayıs 2026"
    val amount: Double,
    val isPaid: Boolean,
    val paymentDate: Long? = null
)

@Entity(tableName = "proposal_table")
data class Proposal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val creatorName: String,
    val creatorFlatNo: String,
    val yesVotes: Int = 0,
    val noVotes: Int = 0,
    val isCompleted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_vote_table")
data class UserVote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val proposalId: Int,
    val voterFlatNo: String,
    val isYes: Boolean
)
