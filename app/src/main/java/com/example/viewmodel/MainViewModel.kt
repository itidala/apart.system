package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.ui.theme.AppThemeStyle
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class RoleType(val label: String, val badge: String) {
    MANAGER("Yönetici", "👑 Yönetici"),
    OWNER_RESIDENT("Kat Maliki Sakin", "🏠 Kat Maliki"),
    TENANT("Kiracı Sakin", "🔑 Kiracı Sakin")
}

data class UserRole(
    val name: String,
    val flatNo: String,
    val isManager: Boolean,
    val isTenant: Boolean = false,
    val roleType: RoleType = if (isManager) RoleType.MANAGER else if (isTenant) RoleType.TENANT else RoleType.OWNER_RESIDENT,
    val siteCode: String = "PAPATYA123",
    val phone: String = "05551111111",
    val siteName: String = "Papatya Sitesi"
)

data class AutoPayInfo(
    val enabled: Boolean,
    val cardName: String,
    val executionDay: String,
    val maxLimit: Double
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: Repository

    val roles = listOf(
        UserRole("Ahmet Yılmaz", "Daire 1", isManager = false, isTenant = false, roleType = RoleType.OWNER_RESIDENT, siteCode = "PAPATYA123", phone = "05551111111", siteName = "Papatya Sitesi"),
        UserRole("Mehmet Demir", "Daire 2", isManager = false, isTenant = true, roleType = RoleType.TENANT, siteCode = "PAPATYA123", phone = "05552222222", siteName = "Papatya Sitesi"),
        UserRole("Elif Kaya", "Daire 3", isManager = false, isTenant = false, roleType = RoleType.OWNER_RESIDENT, siteCode = "PAPATYA123", phone = "05553333333", siteName = "Papatya Sitesi"),
        UserRole("Ayşe Özdemir", "Daire 4", isManager = false, isTenant = true, roleType = RoleType.TENANT, siteCode = "PAPATYA123", phone = "05554444444", siteName = "Papatya Sitesi"),
        UserRole("Can Demir", "Daire 5", isManager = false, isTenant = false, roleType = RoleType.OWNER_RESIDENT, siteCode = "PAPATYA123", phone = "05555555555", siteName = "Papatya Sitesi"),
        UserRole("Zeynep Şahin", "Daire 6", isManager = false, isTenant = true, roleType = RoleType.TENANT, siteCode = "PAPATYA123", phone = "05556666666", siteName = "Papatya Sitesi"),
        UserRole("Mustafa Yıldız", "Daire 7", isManager = false, isTenant = false, roleType = RoleType.OWNER_RESIDENT, siteCode = "PAPATYA123", phone = "05557777777", siteName = "Papatya Sitesi"),
        UserRole("Hüseyin Çelik", "Daire 8", isManager = false, isTenant = true, roleType = RoleType.TENANT, siteCode = "PAPATYA123", phone = "05558888888", siteName = "Papatya Sitesi"),
        UserRole("Apartman Yönetimi", "Yönetici", isManager = true, isTenant = false, roleType = RoleType.MANAGER, siteCode = "PAPATYA123", phone = "05551234567", siteName = "Papatya Sitesi")
    )

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _currentRole = MutableStateFlow(roles[0]) // Default local role representation
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    private val _themeStyle = MutableStateFlow(AppThemeStyle.LIGHT_OCEAN)
    val themeStyle: StateFlow<AppThemeStyle> = _themeStyle.asStateFlow()

    private val _appLanguage = MutableStateFlow("tr")
    val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    fun setAppLanguage(lang: String) {
        _appLanguage.value = lang
    }

    private val _isOnboardingComplete = MutableStateFlow(false)
    val isOnboardingComplete: StateFlow<Boolean> = _isOnboardingComplete.asStateFlow()

    fun completeOnboarding() {
        _isOnboardingComplete.value = true
    }

    fun setThemeStyle(style: AppThemeStyle) {
        _themeStyle.value = style
    }

    init {
        val db = AppDatabase.getDatabase(application)
        repository = Repository(db)
        FirebaseSyncManager.initFirebase(application)
        viewModelScope.launch {
            repository.prepopulateIfEmpty()
            if (FirebaseSyncManager.isEnabled()) {
                FirebaseSyncManager.syncAll(db)
            }
        }
    }

    val firebaseSyncStatus: StateFlow<String> = FirebaseSyncManager.syncStatus

    fun triggerFirebaseSync() {
        viewModelScope.launch {
            val db = AppDatabase.getDatabase(getApplication())
            FirebaseSyncManager.syncAll(db)
        }
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun logout() {
        _isLoggedIn.value = false
        _currentRole.value = roles[0]
    }

    fun loginUser(siteCode: String, phone: String, passwordCode: String, isManager: Boolean, isTenant: Boolean = false) {
        viewModelScope.launch {
            _loginError.value = null
            val uppercaseCode = siteCode.uppercase().trim()
            
            // Allow Quick Demo Papatya Login
            if (uppercaseCode == "PAPATYA123" || uppercaseCode == "PAPATYA") {
                val demoUser = roles.find { 
                    it.phone == phone || (isManager && it.isManager) || (!isManager && isTenant && it.isTenant) || (!isManager && !isTenant && !it.isTenant && !it.isManager)
                }
                if (demoUser != null) {
                    _currentRole.value = demoUser
                    _isLoggedIn.value = true
                    return@launch
                }
            }

            // Database Authentication
            val site = repository.getSiteByCode(uppercaseCode)
            if (site == null) {
                _loginError.value = "Hatalı Site Kodu! Lütfen yöneticinizden kodu öğrenin (Örnek: PAPATYA123)."
                return@launch
            }

            if (isManager) {
                if (site.managerPhone.trim() == phone.trim() && site.managerPassword == passwordCode) {
                    _currentRole.value = UserRole(
                        name = site.managerName,
                        flatNo = "Yönetici",
                        isManager = true,
                        isTenant = false,
                        roleType = RoleType.MANAGER,
                        siteCode = site.siteCode,
                        phone = site.managerPhone,
                        siteName = site.siteName
                    )
                    _isLoggedIn.value = true
                } else {
                    _loginError.value = "Yönetici telefon numarası veya şifresi hatalı!"
                }
            } else {
                val resident = repository.getResidentByPhone(site.siteCode, phone.trim())
                if (resident != null && resident.passwordCode == passwordCode) {
                    val actualTenant = isTenant || resident.isTenant
                    _currentRole.value = UserRole(
                        name = resident.name,
                        flatNo = resident.flatNo,
                        isManager = false,
                        isTenant = actualTenant,
                        roleType = if (actualTenant) RoleType.TENANT else RoleType.OWNER_RESIDENT,
                        siteCode = resident.siteCode,
                        phone = resident.phone,
                        siteName = site.siteName
                    )
                    _isLoggedIn.value = true
                } else {
                    _loginError.value = "Daire Sakini telefon numarası veya şifresi hatalı! Lütfen yöneticiden onay alın."
                }
            }
        }
    }

    fun registerSite(
        siteName: String,
        siteCode: String,
        managerName: String,
        managerPhone: String,
        managerPassword: String,
        flatCount: Int,
        pricingPlan: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _loginError.value = null
            val uppercaseCode = siteCode.uppercase().trim()
            if (uppercaseCode == "PAPATYA123" || uppercaseCode == "PAPATYA") {
                _loginError.value = "Bu Site Kodu sistem demoları için ayrılmıştır!"
                return@launch
            }
            
            val existing = repository.getSiteByCode(uppercaseCode)
            if (existing != null) {
                _loginError.value = "Bu Site Kodu zaten kullanımda!"
                return@launch
            }

            val newSite = RegisteredSite(
                siteName = siteName,
                siteCode = uppercaseCode,
                managerName = managerName,
                managerPhone = managerPhone,
                managerPassword = managerPassword,
                flatCount = flatCount,
                pricingPlan = pricingPlan
            )
            repository.insertSite(newSite)
            triggerFirebaseSync()
            
            // Set session directly
            _currentRole.value = UserRole(
                name = managerName,
                flatNo = "Yönetici",
                isManager = true,
                siteCode = uppercaseCode,
                phone = managerPhone,
                siteName = siteName
            )
            _isLoggedIn.value = true
            onSuccess()
        }
    }

    fun registerResident(
        siteCode: String,
        name: String,
        phone: String,
        flatNo: String,
        passwordCode: String,
        isTenant: Boolean = false,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _loginError.value = null
            val uppercaseCode = siteCode.uppercase().trim()
            val site = repository.getSiteByCode(uppercaseCode)
            if (site == null && uppercaseCode != "PAPATYA123" && uppercaseCode != "PAPATYA") {
                _loginError.value = "Böyle bir site bulunamadı! Site Kodunu kontrol edin."
                return@launch
            }

            val activeSiteName = site?.siteName ?: "Papatya Sitesi"
            val activeSiteCode = site?.siteCode ?: "PAPATYA123"

            val newResident = RegisteredResident(
                siteCode = activeSiteCode,
                flatNo = flatNo,
                name = name,
                phone = phone,
                passwordCode = passwordCode,
                isTenant = isTenant
            )
            repository.insertResident(newResident)
            triggerFirebaseSync()

            _currentRole.value = UserRole(
                name = name,
                flatNo = flatNo,
                isManager = false,
                isTenant = isTenant,
                roleType = if (isTenant) RoleType.TENANT else RoleType.OWNER_RESIDENT,
                siteCode = activeSiteCode,
                phone = phone,
                siteName = activeSiteName
            )
            _isLoggedIn.value = true
            onSuccess()
        }
    }

    // MULTI-TENANT FILTERED STATE FLOWS
    val duesList: StateFlow<List<Dues>> = repository.allDues
        .combine(currentRole) { list, role ->
            list.filter { it.siteCode == role.siteCode }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val proposalsList: StateFlow<List<Proposal>> = repository.allProposals
        .combine(currentRole) { list, role ->
            list.filter { it.siteCode == role.siteCode }
        }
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
        .combine(currentRole) { list, role ->
            list.filter { it.siteCode == role.siteCode }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val sharedItems: StateFlow<List<SharedItem>> = repository.allSharedItems
        .combine(currentRole) { list, role ->
            list.filter { it.siteCode == role.siteCode }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val goldDays: StateFlow<List<GoldDay>> = repository.allGoldDays
        .combine(currentRole) { list, role ->
            list.filter { it.siteCode == role.siteCode }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val expensesList: StateFlow<List<Expense>> = repository.allExpenses
        .combine(currentRole) { list, role ->
            list.filter { it.siteCode == role.siteCode }
        }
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

    // Auto-Pay State Flow for Current Resident Role
    val autoPayConfig: StateFlow<AutoPayInfo> = combine(settingsList, _currentRole) { settings, role ->
        val keyPrefix = "autopay_${role.siteCode}_${role.flatNo}"
        val enabled = settings.any { it.key == "${keyPrefix}_enabled" && it.value == "true" }
        val card = settings.find { it.key == "${keyPrefix}_card" }?.value ?: "Ziraat Bankası (**** 4242)"
        val day = settings.find { it.key == "${keyPrefix}_day" }?.value ?: "Aidat Tanımlandığı An"
        val limit = settings.find { it.key == "${keyPrefix}_limit" }?.value?.toDoubleOrNull() ?: 5000.0
        AutoPayInfo(enabled = enabled, cardName = card, executionDay = day, maxLimit = limit)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AutoPayInfo(false, "Ziraat Bankası (**** 4242)", "Aidat Tanımlandığı An", 5000.0)
    )

    fun updateAutoPayConfig(enabled: Boolean, cardName: String, executionDay: String, maxLimit: Double) {
        viewModelScope.launch {
            val role = _currentRole.value
            val keyPrefix = "autopay_${role.siteCode}_${role.flatNo}"
            repository.saveSetting("${keyPrefix}_enabled", enabled.toString())
            repository.saveSetting("${keyPrefix}_card", cardName)
            repository.saveSetting("${keyPrefix}_day", executionDay)
            repository.saveSetting("${keyPrefix}_limit", maxLimit.toString())
            triggerFirebaseSync()
        }
    }

    fun executeAutoPayForResident(onResult: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val role = _currentRole.value
            val info = autoPayConfig.value
            val unpaidForFlat = duesList.value.filter { 
                it.siteCode == role.siteCode && it.flatNo == role.flatNo && !it.isPaid && it.amount <= info.maxLimit
            }
            var paidCount = 0
            unpaidForFlat.forEach { due ->
                repository.updatePaymentStatus(due.id, true)
                paidCount++
            }
            if (paidCount > 0) {
                triggerFirebaseSync()
            }
            onResult(paidCount)
        }
    }

    fun selectRole(role: UserRole) {
        _currentRole.value = role
    }

    fun togglePaymentStatus(dues: Dues) {
        viewModelScope.launch {
            repository.updatePaymentStatus(dues.id, !dues.isPaid)
            triggerFirebaseSync()
        }
    }

    fun sendDuesReminder(dues: Dues) {
        viewModelScope.launch {
            repository.updateDues(dues.copy(reminderSent = true))
            triggerFirebaseSync()
        }
    }

    fun getResidentPhone(flatNo: String, tenantName: String): String {
        val roleMatch = roles.firstOrNull { 
            it.flatNo.equals(flatNo, ignoreCase = true) || 
            it.name.equals(tenantName, ignoreCase = true) ||
            flatNo.contains(it.flatNo, ignoreCase = true)
        }
        if (roleMatch != null && roleMatch.phone.isNotBlank()) {
            return roleMatch.phone
        }
        val digits = flatNo.filter { it.isDigit() }
        val num = if (digits.isNotEmpty()) digits.padStart(2, '0') else "01"
        return "0555 123 45 $num"
    }

    fun deleteDues(dues: Dues) {
        viewModelScope.launch {
            repository.deleteDues(dues)
            triggerFirebaseSync()
        }
    }

    fun addDues(flatNo: String, tenantName: String, period: String, amount: Double) {
        viewModelScope.launch {
            val siteCode = _currentRole.value.siteCode
            val isAutoPay = repository.getSetting("autopay_${siteCode}_${flatNo}_enabled") == "true"
            val limitStr = repository.getSetting("autopay_${siteCode}_${flatNo}_limit")
            val maxLimit = limitStr?.toDoubleOrNull() ?: 5000.0
            val autoPaid = isAutoPay && amount <= maxLimit

            repository.insertDues(
                Dues(
                    tenantName = tenantName,
                    flatNo = flatNo,
                    period = period,
                    amount = amount,
                    isPaid = autoPaid,
                    paymentDate = if (autoPaid) System.currentTimeMillis() else null,
                    siteCode = siteCode
                )
            )
            triggerFirebaseSync()
        }
    }

    fun bulkAddDuesForPeriod(period: String, amount: Double) {
        viewModelScope.launch {
            val siteCode = _currentRole.value.siteCode
            // Bulk add to participants or default flats for the current site
            val targetFlats = if (siteCode == "PAPATYA123") {
                roles.filter { !it.isManager }
            } else {
                // Generate relative flats for registered site
                (1..12).map { 
                    UserRole(name = "Sakin Daire $it", flatNo = "Daire $it", isManager = false, siteCode = siteCode)
                }
            }
            targetFlats.forEach { role ->
                val isAutoPay = repository.getSetting("autopay_${siteCode}_${role.flatNo}_enabled") == "true"
                val limitStr = repository.getSetting("autopay_${siteCode}_${role.flatNo}_limit")
                val maxLimit = limitStr?.toDoubleOrNull() ?: 5000.0
                val autoPaid = isAutoPay && amount <= maxLimit

                repository.insertDues(
                    Dues(
                        tenantName = role.name,
                        flatNo = role.flatNo,
                        period = period,
                        amount = amount,
                        isPaid = autoPaid,
                        paymentDate = if (autoPaid) System.currentTimeMillis() else null,
                        siteCode = siteCode
                    )
                )
            }
            triggerFirebaseSync()
        }
    }

    fun createProposal(title: String, description: String) {
        viewModelScope.launch {
            val role = _currentRole.value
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
                    isApproved = isApproved,
                    siteCode = role.siteCode
                )
            )
            triggerFirebaseSync()
        }
    }

    fun approveProposal(proposal: Proposal) {
        viewModelScope.launch {
            repository.updateProposalApproval(proposal, true)
            triggerFirebaseSync()
        }
    }

    fun deleteProposal(proposal: Proposal) {
        viewModelScope.launch {
            repository.deleteProposal(proposal)
            triggerFirebaseSync()
        }
    }

    fun toggleProposalCompletion(proposal: Proposal) {
        viewModelScope.launch {
            repository.updateProposalStatus(proposal, !proposal.isCompleted)
            triggerFirebaseSync()
        }
    }

    fun submitVote(proposalId: Int, isYes: Boolean) {
        val role = _currentRole.value
        viewModelScope.launch {
            repository.submitVote(proposalId, role.flatNo, isYes)
            triggerFirebaseSync()
        }
    }

    fun getVoteForProposal(proposalId: Int, voterFlatNo: String) = repository.getVote(proposalId, voterFlatNo)

    // System Settings Method
    fun updateProposalApprovalSetting(required: Boolean) {
        viewModelScope.launch {
            repository.saveSetting("proposal_approval_required", required.toString())
            triggerFirebaseSync()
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
                    isDonation = true,
                    siteCode = role.siteCode
                )
            )
            triggerFirebaseSync()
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
                    usedForFlatNo = dues.flatNo,
                    siteCode = _currentRole.value.siteCode
                )
            )
            triggerFirebaseSync()
        }
    }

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
                    ownerContact = phone,
                    siteCode = role.siteCode
                )
            )
            triggerFirebaseSync()
        }
    }

    fun deleteSharedItem(item: SharedItem) {
        viewModelScope.launch {
            repository.deleteSharedItem(item)
            triggerFirebaseSync()
        }
    }

    fun startNewGoldDay(name: String, amountPerRound: Double, totalRounds: Int, commissionPercent: Double, participantFlats: List<String>) {
        viewModelScope.launch {
            val activeSite = _currentRole.value.siteCode
            val lookupFlats = if (activeSite == "PAPATYA123") roles else {
                (1..12).map { UserRole(name = "Sakin Daire $it", flatNo = "Daire $it", isManager = false, siteCode = activeSite) }
            }
            val mapping = lookupFlats.associateBy { it.flatNo }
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
                    managerCommissionPercent = commissionPercent,
                    siteCode = activeSite
                ),
                selectedMembers
            )
            triggerFirebaseSync()
        }
    }

    fun getGoldDayMembersFlow(goldDayId: Int) = repository.getGoldDayMembers(goldDayId)

    fun toggleMemberGoldPayment(member: GoldDayMember) {
        viewModelScope.launch {
            repository.updateMemberPayment(member.id, !member.isPaidForCurrentRound)
            triggerFirebaseSync()
        }
    }

    fun advanceGoldDay(goldDay: GoldDay) {
        viewModelScope.launch {
            repository.advanceGoldDayRound(goldDay)
            triggerFirebaseSync()
        }
    }

    fun deleteGoldDay(goldDay: GoldDay) {
        viewModelScope.launch {
            repository.deleteGoldDay(goldDay)
            triggerFirebaseSync()
        }
    }

    fun addExpense(description: String, amount: Double, category: String) {
        viewModelScope.launch {
            repository.addExpense(
                Expense(
                    description = description,
                    amount = amount,
                    category = category,
                    siteCode = _currentRole.value.siteCode
                )
            )
            triggerFirebaseSync()
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            triggerFirebaseSync()
        }
    }
}