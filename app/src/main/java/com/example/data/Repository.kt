package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Repository(private val db: AppDatabase) {
    private val duesDao = db.duesDao()
    private val proposalDao = db.proposalDao()
    private val userVoteDao = db.userVoteDao()
    private val systemSettingDao = db.systemSettingDao()
    private val kumbaraDao = db.kumbaraDao()
    private val sharedItemDao = db.sharedItemDao()
    private val goldDayDao = db.goldDayDao()
    private val goldDayMemberDao = db.goldDayMemberDao()
    private val expenseDao = db.expenseDao()
    private val registeredSiteDao = db.registeredSiteDao()
    private val registeredResidentDao = db.registeredResidentDao()

    val allDues: Flow<List<Dues>> = duesDao.getAllDues()
    val allProposals: Flow<List<Proposal>> = proposalDao.getAllProposals()
    val allSettings: Flow<List<SystemSetting>> = systemSettingDao.getAllSettingsFlow()
    val allTransactions: Flow<List<KumbaraTransaction>> = kumbaraDao.getAllTransactions()
    val allSharedItems: Flow<List<SharedItem>> = sharedItemDao.getAllSharedItems()
    val allGoldDays: Flow<List<GoldDay>> = goldDayDao.getAllGoldDays()
    val allExpenses: Flow<List<Expense>> = expenseDao.getAllExpenses()

    val allSites: Flow<List<RegisteredSite>> = registeredSiteDao.getAllSites()
    val allResidents: Flow<List<RegisteredResident>> = registeredResidentDao.getAllResidents()

    suspend fun getSiteByCode(code: String): RegisteredSite? = withContext(Dispatchers.IO) {
        registeredSiteDao.getSiteByCode(code)
    }

    suspend fun insertSite(site: RegisteredSite) = withContext(Dispatchers.IO) {
        registeredSiteDao.insertSite(site)
    }

    fun getResidentsBySite(siteCode: String): Flow<List<RegisteredResident>> {
        return registeredResidentDao.getResidentsBySite(siteCode)
    }

    suspend fun getResidentByPhone(siteCode: String, phone: String): RegisteredResident? = withContext(Dispatchers.IO) {
        registeredResidentDao.getResidentByPhone(siteCode, phone)
    }

    suspend fun insertResident(resident: RegisteredResident) = withContext(Dispatchers.IO) {
        registeredResidentDao.insertResident(resident)
    }

    suspend fun insertDues(dues: Dues) = withContext(Dispatchers.IO) {
        duesDao.insertDues(dues)
    }

    suspend fun updateDues(dues: Dues) = withContext(Dispatchers.IO) {
        duesDao.updateDues(dues)
    }

    suspend fun deleteDues(dues: Dues) = withContext(Dispatchers.IO) {
        duesDao.deleteDues(dues)
    }

    suspend fun updatePaymentStatus(id: Int, isPaid: Boolean) = withContext(Dispatchers.IO) {
        val date = if (isPaid) System.currentTimeMillis() else null
        duesDao.updatePaymentStatus(id, isPaid, date)
    }

    suspend fun createProposal(proposal: Proposal) = withContext(Dispatchers.IO) {
        proposalDao.insertProposal(proposal)
    }

    suspend fun deleteProposal(proposal: Proposal) = withContext(Dispatchers.IO) {
        proposalDao.deleteProposal(proposal)
    }

    suspend fun updateProposalStatus(proposal: Proposal, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        proposalDao.updateProposal(proposal.copy(isCompleted = isCompleted))
    }

    suspend fun updateProposalApproval(proposal: Proposal, isApproved: Boolean) = withContext(Dispatchers.IO) {
        proposalDao.updateProposal(proposal.copy(isApproved = isApproved))
    }

    fun getVote(proposalId: Int, voterFlatNo: String): Flow<UserVote?> {
        return userVoteDao.getVote(proposalId, voterFlatNo)
    }

    suspend fun submitVote(proposalId: Int, voterFlatNo: String, isYes: Boolean) = withContext(Dispatchers.IO) {
        val existingVote = userVoteDao.getVoteOneShot(proposalId, voterFlatNo)
        if (existingVote == null) {
            userVoteDao.insertVote(
                UserVote(
                    proposalId = proposalId,
                    voterFlatNo = voterFlatNo,
                    isYes = isYes
                )
            )

            val proposal = proposalDao.getProposalById(proposalId)
            if (proposal != null && !proposal.isCompleted) {
                val updatedProposal = if (isYes) {
                    proposal.copy(yesVotes = proposal.yesVotes + 1)
                } else {
                    proposal.copy(noVotes = proposal.noVotes + 1)
                }
                proposalDao.updateProposal(updatedProposal)
            }
        }
    }

    // Setting management
    suspend fun getSetting(key: String): String? = withContext(Dispatchers.IO) {
        systemSettingDao.getSetting(key)?.value
    }

    suspend fun saveSetting(key: String, value: String) = withContext(Dispatchers.IO) {
        systemSettingDao.insertSetting(SystemSetting(key, value))
    }

    // Kumbara transactions
    suspend fun insertTransaction(transaction: KumbaraTransaction) = withContext(Dispatchers.IO) {
        kumbaraDao.insertTransaction(transaction)
    }

    // Second-hand items
    suspend fun insertSharedItem(item: SharedItem) = withContext(Dispatchers.IO) {
        sharedItemDao.insertSharedItem(item)
    }

    suspend fun deleteSharedItem(item: SharedItem) = withContext(Dispatchers.IO) {
        sharedItemDao.deleteSharedItem(item)
    }

    // Gold Day Management
    suspend fun createGoldDay(goldDay: GoldDay, members: List<GoldDayMember>) = withContext(Dispatchers.IO) {
        val newGoldDayId = goldDayDao.insertGoldDay(goldDay).toInt()
        members.forEach {
            goldDayMemberDao.insertMember(it.copy(goldDayId = newGoldDayId))
        }
    }

    fun getGoldDayMembers(goldDayId: Int): Flow<List<GoldDayMember>> {
        return goldDayMemberDao.getMembersFlow(goldDayId)
    }

    suspend fun updateGoldDay(goldDay: GoldDay) = withContext(Dispatchers.IO) {
        goldDayDao.updateGoldDay(goldDay)
    }

    suspend fun deleteGoldDay(goldDay: GoldDay) = withContext(Dispatchers.IO) {
        goldDayDao.deleteGoldDay(goldDay)
    }

    suspend fun updateMemberPayment(memberId: Int, isPaid: Boolean) = withContext(Dispatchers.IO) {
        goldDayMemberDao.updateMemberPaymentStatus(memberId, isPaid)
    }

    suspend fun advanceGoldDayRound(goldDay: GoldDay) = withContext(Dispatchers.IO) {
        val members = goldDayMemberDao.getMembersOnce(goldDay.id)
        if (members.isNotEmpty()) {
            val nextRound = goldDay.currentRound + 1
            if (nextRound > goldDay.totalRounds) {
                goldDayDao.updateGoldDay(goldDay.copy(currentRound = goldDay.totalRounds, isActive = false))
            } else {
                goldDayDao.updateGoldDay(goldDay.copy(currentRound = nextRound))
                goldDayMemberDao.resetMemberPaymentsForRound(goldDay.id)
            }
        }
    }

    // Expense Management
    suspend fun addExpense(expense: Expense) = withContext(Dispatchers.IO) {
        expenseDao.insertExpense(expense)
    }

    suspend fun deleteExpense(expense: Expense) = withContext(Dispatchers.IO) {
        expenseDao.deleteExpense(expense)
    }

    suspend fun prepopulateIfEmpty() = withContext(Dispatchers.IO) {
        val currentDues = duesDao.getAllDues().firstOrNull() ?: emptyList()
        val currentProposals = proposalDao.getAllProposals().firstOrNull() ?: emptyList()

        if (currentDues.isEmpty() && currentProposals.isEmpty()) {
            // 1. Prepopulate Dues
            val months = listOf("Mayıs 2026", "Nisan 2026", "Mart 2026")
            val residents = listOf(
                Pair("Ahmet Yılmaz", "Daire 1"),
                Pair("Mehmet Demir", "Daire 2"),
                Pair("Elif Kaya", "Daire 3"),
                Pair("Ayşe Özdemir", "Daire 4"),
                Pair("Can Demir", "Daire 5"),
                Pair("Zeynep Şahin", "Daire 6"),
                Pair("Mustafa Yıldız", "Daire 7"),
                Pair("Hüseyin Çelik", "Daire 8")
            )

            // Dues May 2026
            residents.forEachIndexed { index, (name, flat) ->
                val isPaid = index % 3 != 1
                val amount = 1500.0
                duesDao.insertDues(
                    Dues(
                        tenantName = name,
                        flatNo = flat,
                        period = months[0],
                        amount = amount,
                        isPaid = isPaid,
                        paymentDate = if (isPaid) System.currentTimeMillis() - (index * 86400000L) else null
                    )
                )
            }

            // Dues April 2026
            residents.forEachIndexed { index, (name, flat) ->
                val amount = 1200.0
                duesDao.insertDues(
                    Dues(
                        tenantName = name,
                        flatNo = flat,
                        period = months[1],
                        amount = amount,
                        isPaid = true,
                        paymentDate = System.currentTimeMillis() - 30 * 86400000L - (index * 86400000L)
                    )
                )
            }

            // Dues March 2026
            residents.forEachIndexed { index, (name, flat) ->
                val amount = 1200.0
                val isPaid = index != 2 && index != 5
                duesDao.insertDues(
                    Dues(
                        tenantName = name,
                        flatNo = flat,
                        period = months[2],
                        amount = amount,
                        isPaid = isPaid,
                        paymentDate = if (isPaid) System.currentTimeMillis() - 60 * 86400000L - (index * 86400000L) else null
                    )
                )
            }

            // 2. Prepopulate Proposals
            val p1Id = proposalDao.insertProposal(
                Proposal(
                    title = "Bahçe Peyzaj ve Çim Yenileme",
                    description = "Sitemizin ortak kullanım bahçesindeki kuruyan çimlerin rulo çimlerle değiştirilmesini, otomatik sulama fıskiyelerinin onarılmasını ve çocuk parkı çevresinin peyzaj taşlarıyla süslenmesini teklif ediyoruz. Maliyet apartman bütçesinden karşılanacaktır.",
                    creatorName = "Yönetim Kurulu",
                    creatorFlatNo = "Yönetici",
                    yesVotes = 5,
                    noVotes = 2,
                    isCompleted = false,
                    isApproved = true
                )
            ).toInt()

            val p2Id = proposalDao.insertProposal(
                Proposal(
                    title = "Ortak Çatıya Güneş Enerjisi Paneli Kurulumu",
                    description = "Asansör, çevre aydınlatması ve hidrofor elektrik giderlerini kalıcı olarak sıfıra indirmek için çatıya güneş enerjisi paneli kurdurulmasını öneriyoruz. Firma teklifi daire başı 12.000 TL yatırım gerektirmektedir. Devlet hibeleri dahil edilmiştir.",
                    creatorName = "Ayşe Özdemir",
                    creatorFlatNo = "Daire 4",
                    yesVotes = 3,
                    noVotes = 4,
                    isCompleted = false,
                    isApproved = true
                )
            ).toInt()

            val p3Id = proposalDao.insertProposal(
                Proposal(
                    title = "Dış Cephe Mantolama ve Isı Yalıtımı",
                    description = "Bina duvarlarındaki ısı kaçaklarını önleyerek kışın doğalgaz faturalarını %40 oranında azaltmak üzere dış cephe mantolama yapılmasını ve dış kaplamanın antrasit-beyaz renklerde yenilenmesini oylamaya sunuyoruz.",
                    creatorName = "Yönetim Kurulu",
                    creatorFlatNo = "Yönetici",
                    yesVotes = 8,
                    noVotes = 0,
                    isCompleted = true,
                    isApproved = true
                )
            ).toInt()

            // 3. Prepopulate Votes
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 1", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 3", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 5", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 6", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 7", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 2", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 4", isYes = false))

            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 4", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 1", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 3", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 2", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 5", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 6", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 7", isYes = false))

            // 4. Prepopulate Settings
            systemSettingDao.insertSetting(SystemSetting("proposal_approval_required", "false"))

            // 5. Prepopulate Kumbara Transactions
            kumbaraDao.insertTransaction(KumbaraTransaction(donorName = "Ahmet Yılmaz", donorFlatNo = "Daire 1", amount = 1000.0, isDonation = true))
            kumbaraDao.insertTransaction(KumbaraTransaction(donorName = "Elif Kaya", donorFlatNo = "Daire 3", amount = 500.0, isDonation = true))
            kumbaraDao.insertTransaction(KumbaraTransaction(donorName = "Yönetim", donorFlatNo = "Yönetici", amount = 1200.0, isDonation = false, usedForFlatNo = "Daire 2"))

            // 6. Prepopulate Shared Items (Komşu Paylaşım Köşesi)
            sharedItemDao.insertSharedItem(SharedItem(
                title = "Çift Kişilik Minder (Az Kullanılmış)",
                description = "Balkon için almıştık ama sığmadı. Sıfır gibi, yırtığı söküğü yoktur. Komşularımızdan ihtiyacı olan birisine ücretsiz verebiliriz.",
                type = "Ücretsiz",
                priceText = "Hediye",
                ownerName = "Can Demir",
                ownerFlatNo = "Daire 5",
                ownerContact = "0532 987 65 43"
            ))
            sharedItemDao.insertSharedItem(SharedItem(
                title = "Şarjlı Vidalama Seti (Bosh)",
                description = "Taşınırken almıştım, şu an fazlalık durumda. Her parçası tam, kutusundadır. Birkaç kez kullanıldı.",
                type = "Satılık",
                priceText = "Fiyat için iletişime geçiniz",
                ownerName = "Ahmet Yılmaz",
                ownerFlatNo = "Daire 1",
                ownerContact = "0505 123 45 67"
            ))
            sharedItemDao.insertSharedItem(SharedItem(
                title = "Merdiven (3 Basamaklı)",
                description = "Ev boyama veya temizlik işleriniz için ödünç alabilirsiniz. Kullandıktan sonra geri teslim etmeniz yeterlidir.",
                type = "Ödünç",
                priceText = "Emanet",
                ownerName = "Mehmet Demir",
                ownerFlatNo = "Daire 2",
                ownerContact = "0543 456 78 90"
            ))

            // 7. Prepopulate Expenses
            expenseDao.insertExpense(Expense(description = "Asansör Aylık Periyodik Bakım", amount = 1800.0, category = "Bakım Onarım", date = System.currentTimeMillis() - 5 * 86400000L))
            expenseDao.insertExpense(Expense(description = "Ortak Alan Temizlik Malzemeleri", amount = 950.0, category = "Temizlik", date = System.currentTimeMillis() - 10 * 86400000L))
            expenseDao.insertExpense(Expense(description = "Ortak Elektrik Faturası (Bina Ortak)", amount = 2450.0, category = "Fatura", date = System.currentTimeMillis() - 15 * 86400000L))
            expenseDao.insertExpense(Expense(description = "Bahçe Toprağı ve Çim Tohumu", amount = 1500.0, category = "Peyzaj", date = System.currentTimeMillis() - 25 * 86400000L))

            // 8. Prepopulate Gold Day
            val gdId = goldDayDao.insertGoldDay(GoldDay(
                name = "Komşu Altın Günü (2026)",
                amountPerRound = 1500.0,
                intervalWeeks = 4,
                totalRounds = 8,
                currentRound = 1,
                isActive = true,
                managerCommissionPercent = 2.0
            )).toInt()

            // Members
            val members = listOf(
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 1", residentName = "Ahmet Yılmaz", turnOrder = 1, isPaidForCurrentRound = true),
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 2", residentName = "Mehmet Demir", turnOrder = 2, isPaidForCurrentRound = true),
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 3", residentName = "Elif Kaya", turnOrder = 3, isPaidForCurrentRound = false),
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 4", residentName = "Ayşe Özdemir", turnOrder = 4, isPaidForCurrentRound = true),
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 5", residentName = "Can Demir", turnOrder = 5, isPaidForCurrentRound = false),
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 6", residentName = "Zeynep Şahin", turnOrder = 6, isPaidForCurrentRound = false),
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 7", residentName = "Mustafa Yıldız", turnOrder = 7, isPaidForCurrentRound = false),
                GoldDayMember(goldDayId = gdId, flatNo = "Daire 8", residentName = "Hüseyin Çelik", turnOrder = 8, isPaidForCurrentRound = false)
            )
            members.forEach { goldDayMemberDao.insertMember(it) }
        }
    }
}
