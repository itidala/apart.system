package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.ui.theme.AppThemeStyle
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UserRole(
    val name: String,
    val flatNo: String,
    val isManager: Boolean,
    val siteCode: String = "PAPATYA123",
    val phone: String = "05551111111",
    val siteName: String = "Papatya Sitesi"
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: Repository

    val roles = listOf(
        UserRole("Ahmet Yılmaz", "Daire 1", false, "PAPATYA123", "05551111111", "Papatya Sitesi"),
        UserRole("Mehmet Demir", "Daire 2", false, "PAPATYA123", "05552222222", "Papatya Sitesi"),
        UserRole("Elif Kaya", "Daire 3", false, "PAPATYA123", "05553333333", "Papatya Sitesi"),
        UserRole("Ayşe Özdemir", "Daire 4", false, "PAPATYA123", "05554444444", "Papatya Sitesi"),
        UserRole("Can Demir", "Daire 5", false, "PAPATYA123", "05555555555", "Papatya Sitesi"),
        UserRole("Zeynep Şahin", "Daire 6", false, "PAPATYA123", "05556666666", "Papatya Sitesi"),
        UserRole("Mustafa Yıldız", "Daire 7", false, "PAPATYA123", "05557777777", "Papatya Sitesi"),
        UserRole("Hüseyin Çelik", "Daire 8", false, "PAPATYA123", "05558888888", "Papatya Sitesi"),
        UserRole("Apartman Yönetimi", "Yönetici", true, "PAPATYA123", "05551234567", "Papatya Sitesi")
    )

    private val _isLoggedIn = MutableStateFlow(false)
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _currentRole = MutableStateFlow(roles[0]) // Default local role representation
    val currentRole: StateFlow<UserRole> = _currentRole.asStateFlow()

    private val _themeStyle = MutableStateFlow(AppThemeStyle.LIGHT_OCEAN)
    val themeStyle: StateFlow<AppThemeStyle> = _themeStyle.asStateFlow()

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

    fun loginUser(siteCode: String, phone: String, passwordCode: String, isManager: Boolean) {
        viewModelScope.launch {
            _loginError.value = null
            val uppercaseCode = siteCode.uppercase().trim()
            
            // Allow Quick Demo Papatya Login
            if (uppercaseCode == "PAPATYA123" || uppercaseCode == "PAPATYA") {
                val demoUser = roles.find { 
                    it.phone == phone || (isManager && it.isManager) 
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
                    _currentRole.value = UserRole(
                        name = resident.name,
                        flatNo = resident.flatNo,
                        isManager = false,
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
                passwordCode = passwordCode
            )
            repository.insertResident(newResident)
            triggerFirebaseSync()

            _currentRole.value = UserRole(
                name = name,
                flatNo = flatNo,
                isManager = false,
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

    fun selectRole(role: UserRole) {
        _currentRole.value = role
    }

    fun togglePaymentStatus(dues: Dues) {
        viewModelScope.launch {
            repository.updatePaymentStatus(dues.id, !dues.isPaid)
            triggerFirebaseSync()
        }
    }

    fun deleteDues(dues: Dues) {
        viewModelScope.launch {
            repository.deleteDues(dues)
            triggerFirebaseSync()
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
                    isPaid = false,
                    siteCode = _currentRole.value.siteCode
                )
            )
            triggerFirebaseSync()
        }
    }

    fun bulkAddDuesForPeriod(period: String, amount: Double) {
        viewModelScope.launch {
            // Bulk add to participants or default flats for the current site
            val targetFlats = if (_currentRole.value.siteCode == "PAPATYA123") {
                roles.filter { !it.isManager }
            } else {
                // Generate relative flats for registered site
                (1..12).map { 
                    UserRole("Sakin Daire $it", "Daire $it", false, _currentRole.value.siteCode)
                }
            }
            targetFlats.forEach { role ->
                repository.insertDues(
                    Dues(
                        tenantName = role.name,
                        flatNo = role.flatNo,
                        period = period,
                        amount = amount,
                        isPaid = false,
                        siteCode = _currentRole.value.siteCode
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
                (1..12).map { UserRole("Sakin Daire $it", "Daire $it", false, activeSite) }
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

    // --- Gemini AI Help states ---
    private val _aiResponse = MutableStateFlow<String?>(null)
    val aiResponse: StateFlow<String?> = _aiResponse.asStateFlow()

    private val _aiLoading = MutableStateFlow<Boolean>(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    fun resetAiState() {
        _aiResponse.value = null
        _aiError.value = null
        _aiLoading.value = false
    }

    private fun getApartmentContextString(): String {
        val build = StringBuilder()
        
        val role = _currentRole.value
        build.append("Aktif Kullanıcı Rolü: ${role.name} (${role.flatNo}, Yönetici mi: ${if (role.isManager) "Evet" else "Hayır"})\n\n")
        
        build.append("--- AİDATLAR (Ödemeler) ---\n")
        val dues = duesList.value
        build.append("Toplam Aidat Kaydı Sayısı: ${dues.size}\n")
        val paidCount = dues.count { it.isPaid }
        val unpaidCount = dues.count { !it.isPaid }
        val totalPaidAmount = dues.filter { it.isPaid }.sumOf { it.amount }
        val totalUnpaidAmount = dues.filter { !it.isPaid }.sumOf { it.amount }
        build.append("Ödenen Aidat Sayısı: $paidCount (Toplam: $totalPaidAmount TL)\n")
        build.append("Geciken/Ödenmeyen Aidat Sayısı: $unpaidCount (Toplam: $totalUnpaidAmount TL)\n")
        if (dues.isNotEmpty()) {
            build.append("Dairelere göre son durum: ")
            dues.take(15).forEach {
                build.append("Daire ${it.flatNo} - ${it.period} Dönemi - ${it.amount} TL (${if (it.isPaid) "Ödendi" else "Ödenmedi"}), ")
            }
            build.append("\n")
        }
        build.append("\n")

        build.append("--- APARTMAN KARARLARI & OYLAMALAR ---\n")
        val proposals = proposalsList.value
        build.append("Toplam Karar Sayısı: ${proposals.size}\n")
        proposals.forEach {
            build.append("• [ID: ${it.id}] Başlık: \"${it.title}\" | Açıklama: \"${it.description}\" | Oluşturan: ${it.creatorName} (${it.creatorFlatNo}) | Kabul: ${it.yesVotes}, Red: ${it.noVotes} | Durum: ${if (it.isCompleted) "Karara Bağlandı" else "Oylama Sürüyor"} | Onaylandı mı: ${if (it.isApproved) "Evet" else "Hayır"}\n")
        }
        build.append("\n")

        build.append("--- APARTMAN GİDERLERİ ---\n")
        val expenses = expensesList.value
        val totalExpense = expenses.sumOf { it.amount }
        build.append("Toplam Harcama Tutarı: $totalExpense TL\n")
        expenses.forEach {
            build.append("• ${it.description} - Kategori: ${it.category} - Tutar: ${it.amount} TL\n")
        }
        build.append("\n")

        build.append("--- YARDIMLAŞMA KUMBARASI ---\n")
        val txs = kumbaraTransactions.value
        val donationsSum = txs.filter { it.isDonation }.sumOf { it.amount }
        val usedSum = txs.filter { !it.isDonation }.sumOf { it.amount }
        val balance = donationsSum - usedSum
        build.append("Kumbara Güncel Bakiye: $balance TL (Toplam Bağış: $donationsSum TL, Kullanılan Yardım: $usedSum TL)\n")
        txs.take(5).forEach {
            build.append("• ${it.donorName} (Daire ${it.donorFlatNo}) - ${it.amount} TL (${if (it.isDonation) "Bağış" else "Daire ${it.usedForFlatNo ?: ""} için harcandı"})\n")
        }
        build.append("\n")

        build.append("--- KOMŞU PAZARI (İLANLAR & YARDIMLAŞMA) ---\n")
        val items = sharedItems.value
        build.append("Toplam Aktif İlan Sayısı: ${items.size}\n")
        items.forEach {
            build.append("• [${it.type}] Başlık: \"${it.title}\" | Açıklama: \"${it.description}\" | Fiyat/Durum: \"${it.priceText}\" | Sahibi: ${it.ownerName} (Daire ${it.ownerFlatNo})\n")
        }
        build.append("\n")

        build.append("--- ALTIN GÜNLERİ ---\n")
        val days = goldDays.value
        build.append("Toplam Altın Günü Grubu: ${days.size}\n")
        days.forEach {
            build.append("• Grup: \"${it.name}\" | Tur Başı Tutar: ${it.amountPerRound} TL | Mevcut/Toplam Tur: ${it.currentRound}/${it.totalRounds} | Aktif mi: ${if (it.isActive) "Evet" else "Hayır"}\n")
        }
        
        return build.toString()
    }

    fun askGemini(question: String) {
        _aiLoading.value = true
        _aiError.value = null
        _aiResponse.value = null

        viewModelScope.launch {
            val contextData = getApartmentContextString()
            val systemPrompt = "Sen 'Apartman ve Site AI' akıllı asistanısın. Apartmanın mali bütçesi, aidat durumları, oylanan kararlar, komşular arası yardımlaşma kumbarası ve altın günleri verilerinden oluşan güncel durum raporu sana sağlanacaktır. Bu verilere dayanarak apartman sakinlerinin veya yöneticilerin sorularını profesyonel, yapıcı, kibar ve çözüm odaklı bir Türk diliyle yanıtlamalısın. Soruda özel olarak veri istenirse güncel sayısal bilgileri kesinlikle doğru yansıt, eğer veri yoksa mantıklı tahminler yürütmek yerine nazikçe yerel modda veri olmadığını söyle. Soruyla alakasız iddialar yapma. Verilen veriler dışında uydurma veriler icat etme."
            val fullPrompt = "Sakin/Yönetici Sorusu:\n$question\n\nGüncel Apartman ve Site Durum Verileri:\n$contextData"
            
            val result = com.example.data.GeminiManager.generate(fullPrompt, systemPrompt)
            result.onSuccess {
                _aiResponse.value = it
                _aiLoading.value = false
            }.onFailure {
                _aiError.value = it.localizedMessage ?: "Bağlantı hatası oluştu"
                _aiLoading.value = false
            }
        }
    }

    fun generateRefinedProposal(title: String, draftDescription: String, onResponse: (String) -> Unit) {
        viewModelScope.launch {
            val systemPrompt = "Sen deneyimli bir bina yöneticisi ve apartman kurulu yazmanısın. Kullanıcı sana taslak bir apartman karar oylama başlığı ve kısa bir açıklama taslağı verecek. Sen bu taslağı; daha resmi, nezih, apartman sakinlerini ikna edebilecek, yasal apartman yönetmeliklerine uygun, objektif, net ve düzenli bir dille detaylandırıp geliştireceksin. Giderlerin paylaşımı, faydaları ve işbirliğinin önemini vurgulayan maddeleştirilmiş kısa bir metin döndür. Sadece üretilen oylama açıklaması metnini döndür, ek açıklamalar yazma."
            val prompt = "Karar Başlığı: $title\nYazarın Kısa Notu: $draftDescription"
            
            val result = com.example.data.GeminiManager.generate(prompt, systemPrompt)
            result.onSuccess {
                onResponse(it)
            }.onFailure {
                onResponse("Hata: ${it.localizedMessage}\n\n(Bu karar taslağı yapay zeka tarafından geliştirilemedi, lütfen elinizle doldurunuz.)")
            }
        }
    }
}
