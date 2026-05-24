package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UserRole(
    val name: String,
    val flatNo: String,
    val isManager: Boolean
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: Repository

    val roles = listOf(
        UserRole("Ahmet Yılmaz", "Daire 1", false),
        UserRole("Mehmet Demir", "Daire 2", false),
        UserRole("Elif Kaya", "Daire 3", false),
        UserRole("Ayşe Özdemir", "Daire 4", false),
        UserRole("Can Demir", "Daire 5", false),
        UserRole("Zeynep Şahin", "Daire 6", false),
        UserRole("Mustafa Yıldız", "Daire 7", false),
        UserRole("Hüseyin Çelik", "Daire 8", false),
        UserRole("Apartman Yönetimi", "Yönetici", true)
    )

    private val _currentRole = MutableStateFlow(roles[0]) // Default to Daire 1
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    init {
        val db = AppDatabase.getDatabase(application)
        repository = Repository(db)
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
        }
    }

    val duesList: StateFlow<List<Dues>> = repository.allDues
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val proposalsList: StateFlow<List<Proposal>> = repository.allProposals
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settingsList: StateFlow<List<SystemSetting>> = repository.allSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val kumbaraTransactions: StateFlow<List<KumbaraTransaction>> = repository.allTransactions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val sharedItems: StateFlow<List<SharedItem>> = repository.allSharedItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val goldDays: StateFlow<List<GoldDay>> = repository.allGoldDays
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val expensesList: StateFlow<List<Expense>> = repository.allExpenses
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Toggles the settings map representation
    val isProposalApprovalRequired: StateFlow<Boolean> = settingsList
        .map { list -> list.any { it.key == "proposal_approval_required" && it.value == "true" } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    fun selectRole(role: UserRole) {
        _currentRole.value = role
    }

    fun togglePaymentStatus(dues: Dues) {
        viewModelScope.launch {
            repository.updatePaymentStatus(dues.id, !dues.isPaid)
        }
    }

    fun deleteDues(dues: Dues) {
        viewModelScope.launch {
            repository.deleteDues(dues)
        }
    }

    fun addDues(flatNo: String, tenantName: String, period: String, amount: Double) {
        viewModelScope.launch {
            repository.insertDues(
                Dues(
                    tenantName = tenantName,
                    flatNo = flatNo,
                    period = period,
                    amount = amount,
                    isPaid = false
                )
            )
        }
    }

    fun bulkAddDuesForPeriod(period: String, amount: Double) {
        viewModelScope.launch {
            roles.filter { !it.isManager }.forEach { role ->
                repository.insertDues(
                    Dues(
                        tenantName = role.name,
                        flatNo = role.flatNo,
                        period = period,
                        amount = amount,
                        isPaid = false
                    )
                )
            }
        }
    }

    // Extended Proposal Creation to handle Manager Approval Flow
    fun createProposal(title: String, description: String) {
        viewModelScope.launch {
            val role = _currentRole.value
            // If manager creates, it's approved automatically.
            // If resident creates, it depends on setting.
            val approvalRequired = isProposalApprovalRequired.value
            val isApproved = role.isManager || !approvalRequired

            repository.createProposal(
                Proposal(
                    title = title,
                    description = description,
                    creatorName = role.name,
                    creatorFlatNo = role.flatNo,
                    yesVotes = 0,
                    noVotes = 0,
                    isCompleted = false,
                    isApproved = isApproved
                )
            )
        }
    }

    fun approveProposal(proposal: Proposal) {
        viewModelScope.launch {
            repository.updateProposalApproval(proposal, true)
        }
    }

    fun deleteProposal(proposal: Proposal) {
        viewModelScope.launch {
            repository.deleteProposal(proposal)
        }
    }

    fun toggleProposalCompletion(proposal: Proposal) {
        viewModelScope.launch {
            repository.updateProposalStatus(proposal, !proposal.isCompleted)
        }
    }

    fun submitVote(proposalId: Int, isYes: Boolean) {
        val role = _currentRole.value
        viewModelScope.launch {
            repository.submitVote(proposalId, role.flatNo, isYes)
        }
    }

    fun getVoteForProposal(proposalId: Int, voterFlatNo: String) = repository.getVote(proposalId, voterFlatNo)

    // System Settings Method
    fun updateProposalApprovalSetting(required: Boolean) {
        viewModelScope.launch {
            repository.saveSetting("proposal_approval_required", required.toString())
        }
    }

    // Kumbara (Charity Pool) Methods
    fun donateToKumbara(amount: Double) {
        viewModelScope.launch {
            val role = _currentRole.value
            repository.insertTransaction(
                KumbaraTransaction(
                    donorName = role.name,
                    donorFlatNo = role.flatNo,
                    amount = amount,
                    isDonation = true
                )
            )
        }
    }

    fun payUnpaidDuesWithKumbara(dues: Dues) {
        viewModelScope.launch {
            repository.updatePaymentStatus(dues.id, true)
            repository.insertTransaction(
                KumbaraTransaction(
                    donorName = "Yönetim (Kumbaradan)",
                    donorFlatNo = "Yönetici",
                    amount = dues.amount,
                    isDonation = false,
                    usedForFlatNo = dues.flatNo
                )
            )
        }
    }

    // Second-hand sharing corner
    fun addSharedItem(title: String, description: String, type: String, priceText: String) {
        viewModelScope.launch {
            val role = _currentRole.value
            val contacts = mapOf(
                "Daire 1" to "0532 123 45 67",
                "Daire 2" to "0543 987 65 43",
                "Daire 3" to "0554 111 22 33",
                "Daire 4" to "0535 222 33 44",
                "Daire 5" to "0544 333 44 55",
                "Daire 6" to "0555 444 55 66",
                "Daire 7" to "0536 555 66 77",
                "Daire 8" to "0546 666 77 88",
                "Yönetici" to "0532 000 00 00"
            )
            val phone = contacts[role.flatNo] ?: "0555 123 45 67"
            repository.insertSharedItem(
                SharedItem(
                    title = title,
                    description = description,
                    type = type,
                    priceText = priceText,
                    ownerName = role.name,
                    ownerFlatNo = role.flatNo,
                    ownerContact = phone
                )
            )
        }
    }

    fun deleteSharedItem(item: SharedItem) {
        viewModelScope.launch {
            repository.deleteSharedItem(item)
        }
    }

    // Gold Day Methods
    fun startNewGoldDay(name: String, amountPerRound: Double, totalRounds: Int, commissionPercent: Double, participantFlats: List<String>) {
        viewModelScope.launch {
            val mapping = roles.associateBy { it.flatNo }
            val selectedMembers = participantFlats.mapIndexed { index, flat ->
                val roleVal = mapping[flat]
                GoldDayMember(
                    goldDayId = 0,
                    flatNo = flat,
                    residentName = roleVal?.name ?: "Katılımcı",
                    turnOrder = index + 1,
                    isPaidForCurrentRound = false
                )
            }
            repository.createGoldDay(
                GoldDay(
                    name = name,
                    amountPerRound = amountPerRound,
                    totalRounds = totalRounds,
                    isActive = true,
                    managerCommissionPercent = commissionPercent
                ),
                selectedMembers
            )
        }
    }

    fun getGoldDayMembersFlow(goldDayId: Int) = repository.getGoldDayMembers(goldDayId)

    fun toggleMemberGoldPayment(member: GoldDayMember) {
        viewModelScope.launch {
            repository.updateMemberPayment(member.id, !member.isPaidForCurrentRound)
        }
    }

    fun advanceGoldDay(goldDay: GoldDay) {
        viewModelScope.launch {
            repository.advanceGoldDayRound(goldDay)
        }
    }

    fun deleteGoldDay(goldDay: GoldDay) {
        viewModelScope.launch {
            repository.deleteGoldDay(goldDay)
        }
    }

    // Expenses methods
    fun addExpense(description: String, amount: Double, category: String) {
        viewModelScope.launch {
            repository.addExpense(
                Expense(
                    description = description,
                    amount = amount,
                    category = category
                )
            )
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }
}
