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
    val paymentDate: Long? = null,
    val siteCode: String = "PAPATYA123",
    val reminderSent: Boolean = false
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
    val timestamp: Long = System.currentTimeMillis(),
    val isApproved: Boolean = true, // If true, visible on the board. Resident submits can start as false.
    val siteCode: String = "PAPATYA123"
)

@Entity(tableName = "user_vote_table")
data class UserVote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val proposalId: Int,
    val voterFlatNo: String,
    val isYes: Boolean
)

@Entity(tableName = "system_settings")
data class SystemSetting(
    @PrimaryKey val key: String,
    val value: String
)

@Entity(tableName = "kumbara_table")
data class KumbaraTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val donorName: String,
    val donorFlatNo: String,
    val amount: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val isDonation: Boolean = true, // true if incoming, false if outgoing (to pay an unpaid due)
    val usedForFlatNo: String? = null,
    val siteCode: String = "PAPATYA123"
)

@Entity(tableName = "shared_item_table")
data class SharedItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String,
    val type: String, // "Ücretsiz", "Satılık", "Ödünç"
    val priceText: String = "",
    val ownerName: String,
    val ownerFlatNo: String,
    val ownerContact: String,
    val timestamp: Long = System.currentTimeMillis(),
    val siteCode: String = "PAPATYA123"
)

@Entity(tableName = "gold_day_table")
data class GoldDay(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val amountPerRound: Double,
    val intervalWeeks: Int = 4,
    val totalRounds: Int,
    val currentRound: Int = 1,
    val isActive: Boolean = true,
    val managerCommissionPercent: Double = 0.0,
    val timestamp: Long = System.currentTimeMillis(),
    val siteCode: String = "PAPATYA123"
)

@Entity(tableName = "gold_day_member_table")
data class GoldDayMember(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val goldDayId: Int,
    val flatNo: String,
    val residentName: String,
    val turnOrder: Int,
    val isPaidForCurrentRound: Boolean = false
)

@Entity(tableName = "expense_table")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val description: String,
    val amount: Double,
    val category: String, // "Bakım Onarım", "Temizlik", "Peyzaj", "Fatura", "Diğer"
    val date: Long = System.currentTimeMillis(),
    val siteCode: String = "PAPATYA123"
)

@Entity(tableName = "registered_sites_table")
data class RegisteredSite(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val siteName: String,
    val siteCode: String,
    val managerName: String,
    val managerPhone: String,
    val managerPassword: String,
    val flatCount: Int,
    val pricingPlan: String = "Mobil Deneme Sürümü"
)

@Entity(tableName = "registered_residents_table")
data class RegisteredResident(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val siteCode: String,
    val flatNo: String,
    val name: String,
    val phone: String,
    val passwordCode: String,
    val isTenant: Boolean = false,
    val isApproved: Boolean = true
)
