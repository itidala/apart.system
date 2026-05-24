package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Repository(private val db: AppDatabase) {
    private val duesDao = db.duesDao()
    private val proposalDao = db.proposalDao()
    private val userVoteDao = db.userVoteDao()

    val allDues: Flow<List<Dues>> = duesDao.getAllDues()
    val allProposals: Flow<List<Proposal>> = proposalDao.getAllProposals()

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

    fun getVote(proposalId: Int, voterFlatNo: String): Flow<UserVote?> {
        return userVoteDao.getVote(proposalId, voterFlatNo)
    }

    suspend fun submitVote(proposalId: Int, voterFlatNo: String, isYes: Boolean) = withContext(Dispatchers.IO) {
        // Double check if already voted
        val existingVote = userVoteDao.getVoteOneShot(proposalId, voterFlatNo)
        if (existingVote == null) {
            // Save the user's vote log
            userVoteDao.insertVote(
                UserVote(
                    proposalId = proposalId,
                    voterFlatNo = voterFlatNo,
                    isYes = isYes
                )
            )

            // Update the proposal voting counts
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

    suspend fun prepopulateIfEmpty() = withContext(Dispatchers.IO) {
        val currentDues = duesDao.getAllDues().firstOrNull() ?: emptyList()
        val currentProposals = proposalDao.getAllProposals().firstOrNull() ?: emptyList()

        if (currentDues.isEmpty() && currentProposals.isEmpty()) {
            // 1. Prepopulate Dues
            val months = listOf("Mayıs 2026", "Nisan 2026")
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
                // Make some paid, some unpaid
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

            // Dues April 2026 (all paid for simplicity)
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

            // 2. Prepopulate Proposals
            val p1Id = proposalDao.insertProposal(
                Proposal(
                    title = "Bahçe Peyzaj ve Çim Yenileme",
                    description = "Sitemizin ortak kullanım bahçesindeki kuruyan çimlerin rulo çimlerle değiştirilmesini, otomatik sulama fıskiyelerinin onarılmasını ve çocuk parkı çevresinin peyzaj taşlarıyla süslenmesini teklif ediyoruz. Maliyet apartman bütçesinden karşılanacaktır.",
                    creatorName = "Yönetim Kurulu",
                    creatorFlatNo = "Yönetici",
                    yesVotes = 5,
                    noVotes = 2,
                    isCompleted = false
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
                    isCompleted = false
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
                    isCompleted = true
                )
            ).toInt()

            // 3. Prepopulate Votes
            // Proposal 1
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 1", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 3", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 5", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 6", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 7", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 2", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p1Id, voterFlatNo = "Daire 4", isYes = false))

            // Proposal 2
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 4", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 1", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 3", isYes = true))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 2", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 5", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 6", isYes = false))
            userVoteDao.insertVote(UserVote(proposalId = p2Id, voterFlatNo = "Daire 7", isYes = false))
        }
    }
}
