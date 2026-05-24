package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Dues
import com.example.data.Proposal
import com.example.data.Repository
import com.example.data.UserVote
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UserRole(
    val name: String,
    val flatNo: String,
    val isManager: Boolean
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: Repository

    // Precompiled list of apartment roles for the switcher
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

    fun createProposal(title: String, description: String) {
        viewModelScope.launch {
            val role = _currentRole.value
            repository.createProposal(
                Proposal(
                    title = title,
                    description = description,
                    creatorName = role.name,
                    creatorFlatNo = role.flatNo,
                    yesVotes = 0,
                    noVotes = 0,
                    isCompleted = false
                )
            )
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
        // Managers can't vote in resident proposals usually but can if they want,
        // let's allow anyone to vote once per flat
        viewModelScope.launch {
            repository.submitVote(proposalId, role.flatNo, isYes)
        }
    }

    fun getVoteForProposal(proposalId: Int, voterFlatNo: String) = repository.getVote(proposalId, voterFlatNo)
}
