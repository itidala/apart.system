package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// Extension function to bridge play-services Tasks with Coroutines elegantly
suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (task.isSuccessful) {
            cont.resume(task.result)
        } else {
            cont.resumeWithException(task.exception ?: RuntimeException("Task compilation/execution failed"))
        }
    }
}

object FirebaseSyncManager {
    private const val TAG = "FirebaseSyncManager"
    
    private var isInitialized = false
    private var firestoreInstance: FirebaseFirestore? = null
    
    private val _syncStatus = MutableStateFlow("Yerel Mod")
    val syncStatus: StateFlow<String> = _syncStatus.asStateFlow()

    fun isEnabled(): Boolean = isInitialized

    fun getFirestore(): FirebaseFirestore? = firestoreInstance

    /**
     * Initializes Firebase App programmatically if it hasn't been auto-initialized by google-services-plugin.
     * Keeps the app stable and crash-free even if Firestore is not configured yet.
     */
    fun initFirebase(context: Context) {
        if (isInitialized) return
        
        try {
            _syncStatus.value = "Bulut bağlantısı kontrol ediliyor..."
            
            // 1. Try default auto-initialization (if google-services plugin was applied or FirebaseApp is already configured)
            try {
                FirebaseApp.getInstance()
                isInitialized = true
                firestoreInstance = FirebaseFirestore.getInstance()
                _syncStatus.value = "Bulut Eşitleme Aktif"
                Log.d(TAG, "Firebase initialized successfully via default provider")
                return
            } catch (e: IllegalStateException) {
                Log.d(TAG, "Default Firebase app not found, looking for assets google-services.json")
            }

            // 2. Try loading and parsing assets google-services.json programmatically (extremely robust!)
            var projectId: String? = null
            var apiKey: String? = null
            var appId: String? = null

            try {
                val jsonString = context.assets.open("google-services.json").bufferedReader().use { it.readText() }
                val jsonObject = org.json.JSONObject(jsonString)
                val projectInfo = jsonObject.getJSONObject("project_info")
                projectId = projectInfo.optString("project_id")

                val clientArray = jsonObject.optJSONArray("client")
                if (clientArray != null && clientArray.length() > 0) {
                    val client = clientArray.getJSONObject(0)
                    val clientInfo = client.optJSONObject("client_info")
                    appId = clientInfo?.optString("mobilesdk_app_id")
                    
                    val apiKeyArray = client.optJSONArray("api_key")
                    if (apiKeyArray != null && apiKeyArray.length() > 0) {
                        apiKey = apiKeyArray.getJSONObject(0).optString("current_key")
                    }
                }
                Log.d(TAG, "Successfully read credentials from assets google-services.json: projectId=$projectId, hasApiKey=${!apiKey.isNullOrBlank()}, hasAppId=${!appId.isNullOrBlank()}")
            } catch (e: Exception) {
                Log.w(TAG, "Could not load or parse assets/google-services.json: ${e.message}")
            }

            // 3. Fallback: try loading from BuildConfig/secrets if asset parsing failed
            if (projectId.isNullOrBlank() || apiKey.isNullOrBlank() || appId.isNullOrBlank()) {
                projectId = try { BuildConfig.FIREBASE_PROJECT_ID } catch (e: Exception) { "" }
                apiKey = try { BuildConfig.FIREBASE_API_KEY } catch (e: Exception) { "" }
                appId = try { BuildConfig.FIREBASE_APPLICATION_ID } catch (e: Exception) { "" }
            }

            // 4. If we have coordinates, initialize!
            if (!projectId.isNullOrBlank() && !apiKey.isNullOrBlank() && !appId.isNullOrBlank() &&
                projectId != "your-project-id" && apiKey != "your-api-key" && appId != "your-application-id") {
                
                val options = FirebaseOptions.Builder()
                    .setProjectId(projectId)
                    .setApiKey(apiKey)
                    .setApplicationId(appId)
                    .build()
                
                FirebaseApp.initializeApp(context.applicationContext, options)
                isInitialized = true
                firestoreInstance = FirebaseFirestore.getInstance()
                _syncStatus.value = "Bulut Eşitleme Aktif"
                Log.i(TAG, "Firebase initialized programmatically with google-services configuration!")
            } else {
                isInitialized = false
                _syncStatus.value = "Yerel Veritabanı Modu"
                Log.w(TAG, "Firebase credentials not provided. Running in offline/local-only mode.")
            }
        } catch (e: Exception) {
            isInitialized = false
            _syncStatus.value = "Yerel Mod: ${e.localizedMessage}"
            Log.e(TAG, "Error initializing Firebase", e)
        }
    }

    /**
     * Entry-point to synchronize all tables two-way.
     */
    suspend fun syncAll(db: AppDatabase) = withContext(Dispatchers.IO) {
        if (!isInitialized || firestoreInstance == null) {
            _syncStatus.value = "Eşitleme Başarısız: Bulut bağlantısı hazır değil"
            return@withContext
        }
        
        try {
            _syncStatus.value = "Bulut Verileri Eşitleniyor..."
            
            // 1. Dues Sync
            syncDues(db.duesDao())
            
            // 2. Proposals & Votes Sync
            syncProposalsAndVotes(db.proposalDao(), db.userVoteDao())
            
            // 3. Settings Sync
            syncSettings(db.systemSettingDao())
            
            // 4. Kumbara Sync
            syncKumbara(db.kumbaraDao())
            
            // 5. Shared Items Sync
            syncSharedItems(db.sharedItemDao())
            
            // 6. Expenses Sync
            syncExpenses(db.expenseDao())
            
            // 7. Gold Day Sync
            syncGoldDays(db.goldDayDao(), db.goldDayMemberDao())

            // 8. Registered Sites Sync
            syncRegisteredSites(db.registeredSiteDao())

            // 9. Registered Residents Sync
            syncRegisteredResidents(db.registeredResidentDao())

            _syncStatus.value = "Eşitleme Tamamlandı"
            Log.d(TAG, "All tables synced successfully with Firestore!")
        } catch (e: Exception) {
            _syncStatus.value = "Eşitleme Hatası: ${e.localizedMessage}"
            Log.e(TAG, "Error during full Firestore sync", e)
        }
    }

    // ==========================================
    // 1. Dues Sync (Aidatlar)
    // ==========================================
    private suspend fun syncDues(duesDao: DuesDao) {
        val firestore = firestoreInstance ?: return
        val collection = firestore.collection("dues")

        // 1. Pull current local dues
        val localItems = duesDao.getAllDues().first()

        // 2. Sync Up
        for (item in localItems) {
            val map = mapOf(
                "id" to item.id,
                "tenantName" to item.tenantName,
                "flatNo" to item.flatNo,
                "period" to item.period,
                "amount" to item.amount,
                "isPaid" to item.isPaid,
                "paymentDate" to item.paymentDate,
                "siteCode" to item.siteCode
            )
            collection.document(item.id.toString()).set(map, SetOptions.merge()).await()
        }

        // 3. Sync Down
        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val item = Dues(
                id = id,
                tenantName = map["tenantName"] as? String ?: "",
                flatNo = map["flatNo"] as? String ?: "",
                period = map["period"] as? String ?: "",
                amount = (map["amount"] as? Number)?.toDouble() ?: 0.0,
                isPaid = map["isPaid"] as? Boolean ?: false,
                paymentDate = (map["paymentDate"] as? Number)?.toLong(),
                siteCode = map["siteCode"] as? String ?: "PAPATYA123"
            )
            duesDao.insertDues(item)
        }
    }

    // ==========================================
    // 2. Proposals & Votes Sync (Kararlar & Oylar)
    // ==========================================
    private suspend fun syncProposalsAndVotes(proposalDao: ProposalDao, userVoteDao: UserVoteDao) {
        val firestore = firestoreInstance ?: return
        val pCollection = firestore.collection("proposals")
        val vCollection = firestore.collection("votes")

        // Sync Proposals Up
        val localProposals = proposalDao.getAllProposals().first()
        for (item in localProposals) {
            val map = mapOf(
                "id" to item.id,
                "title" to item.title,
                "description" to item.description,
                "creatorName" to item.creatorName,
                "creatorFlatNo" to item.creatorFlatNo,
                "yesVotes" to item.yesVotes,
                "noVotes" to item.noVotes,
                "isCompleted" to item.isCompleted,
                "timestamp" to item.timestamp,
                "isApproved" to item.isApproved,
                "siteCode" to item.siteCode
            )
            pCollection.document(item.id.toString()).set(map, SetOptions.merge()).await()
        }

        // Sync Proposals Down
        val pSnapshot = pCollection.get().await()
        for (doc in pSnapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val item = Proposal(
                id = id,
                title = map["title"] as? String ?: "",
                description = map["description"] as? String ?: "",
                creatorName = map["creatorName"] as? String ?: "",
                creatorFlatNo = map["creatorFlatNo"] as? String ?: "",
                yesVotes = (map["yesVotes"] as? Number)?.toInt() ?: 0,
                noVotes = (map["noVotes"] as? Number)?.toInt() ?: 0,
                isCompleted = map["isCompleted"] as? Boolean ?: false,
                timestamp = (map["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                isApproved = map["isApproved"] as? Boolean ?: true,
                siteCode = map["siteCode"] as? String ?: "PAPATYA123"
            )
            proposalDao.insertProposal(item)
        }

        // Sync Votes
        // Since we can't extract all votes directly without a generic query, we will query Firestore
        // and insert. We also upload local. For votes we focus on downloading and sharing:
        val vSnapshot = vCollection.get().await()
        for (doc in vSnapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val vote = UserVote(
                id = id,
                proposalId = (map["proposalId"] as? Number)?.toInt() ?: 0,
                voterFlatNo = map["voterFlatNo"] as? String ?: "",
                isYes = map["isYes"] as? Boolean ?: false
            )
            userVoteDao.insertVote(vote)
        }
    }

    // ==========================================
    // 3. Settings Sync (Ayarlar)
    // ==========================================
    private suspend fun syncSettings(settingDao: SystemSettingDao) {
        val firestore = firestoreInstance ?: return
        val collection = firestore.collection("settings")

        val localSettings = settingDao.getAllSettingsFlow().first()
        for (item in localSettings) {
            val map = mapOf(
                "key" to item.key,
                "value" to item.value
            )
            collection.document(item.key).set(map, SetOptions.merge()).await()
        }

        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val key = map["key"] as? String ?: doc.id
            val item = SystemSetting(
                key = key,
                value = map["value"] as? String ?: ""
            )
            settingDao.insertSetting(item)
        }
    }

    // ==========================================
    // 4. Kumbara Sync (Yardımlaşma Kasası)
    // ==========================================
    private suspend fun syncKumbara(kumbaraDao: KumbaraDao) {
        val firestore = firestoreInstance ?: return
        val collection = firestore.collection("kumbara")

        val localTransactions = kumbaraDao.getAllTransactions().first()
        for (item in localTransactions) {
            val map = mapOf(
                "id" to item.id,
                "donorName" to item.donorName,
                "donorFlatNo" to item.donorFlatNo,
                "amount" to item.amount,
                "timestamp" to item.timestamp,
                "isDonation" to item.isDonation,
                "usedForFlatNo" to item.usedForFlatNo,
                "siteCode" to item.siteCode
            )
            collection.document(item.id.toString()).set(map, SetOptions.merge()).await()
        }

        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val item = KumbaraTransaction(
                id = id,
                donorName = map["donorName"] as? String ?: "",
                donorFlatNo = map["donorFlatNo"] as? String ?: "",
                amount = (map["amount"] as? Number)?.toDouble() ?: 0.0,
                timestamp = (map["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                isDonation = map["isDonation"] as? Boolean ?: true,
                usedForFlatNo = map["usedForFlatNo"] as? String,
                siteCode = map["siteCode"] as? String ?: "PAPATYA123"
            )
            kumbaraDao.insertTransaction(item)
        }
    }

    // ==========================================
    // 5. Shared Items Sync (Komşu Pazarı)
    // ==========================================
    private suspend fun syncSharedItems(sharedDao: SharedItemDao) {
        val firestore = firestoreInstance ?: return
        val collection = firestore.collection("shared_items")

        val localItems = sharedDao.getAllSharedItems().first()
        for (item in localItems) {
            val map = mapOf(
                "id" to item.id,
                "title" to item.title,
                "description" to item.description,
                "type" to item.type,
                "priceText" to item.priceText,
                "ownerName" to item.ownerName,
                "ownerFlatNo" to item.ownerFlatNo,
                "ownerContact" to item.ownerContact,
                "timestamp" to item.timestamp,
                "siteCode" to item.siteCode
            )
            collection.document(item.id.toString()).set(map, SetOptions.merge()).await()
        }

        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val item = SharedItem(
                id = id,
                title = map["title"] as? String ?: "",
                description = map["description"] as? String ?: "",
                type = map["type"] as? String ?: "Ücretsiz",
                priceText = map["priceText"] as? String ?: "",
                ownerName = map["ownerName"] as? String ?: "",
                ownerFlatNo = map["ownerFlatNo"] as? String ?: "",
                ownerContact = map["ownerContact"] as? String ?: "",
                timestamp = (map["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                siteCode = map["siteCode"] as? String ?: "PAPATYA123"
            )
            sharedDao.insertSharedItem(item)
        }
    }

    // ==========================================
    // 6. Expenses Sync (Apartman Giderleri)
    // ==========================================
    private suspend fun syncExpenses(expenseDao: ExpenseDao) {
        val firestore = firestoreInstance ?: return
        val collection = firestore.collection("expenses")

        val localItems = expenseDao.getAllExpenses().first()
        for (item in localItems) {
            val map = mapOf(
                "id" to item.id,
                "description" to item.description,
                "amount" to item.amount,
                "category" to item.category,
                "date" to item.date,
                "siteCode" to item.siteCode
            )
            collection.document(item.id.toString()).set(map, SetOptions.merge()).await()
        }

        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val item = Expense(
                id = id,
                description = map["description"] as? String ?: "",
                amount = (map["amount"] as? Number)?.toDouble() ?: 0.0,
                category = map["category"] as? String ?: "Diğer",
                date = (map["date"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                siteCode = map["siteCode"] as? String ?: "PAPATYA123"
            )
            expenseDao.insertExpense(item)
        }
    }

    // ==========================================
    // 7. Gold Day Sync (Komşu Altın Günü & Üyeler)
    // ==========================================
    private suspend fun syncGoldDays(goldDayDao: GoldDayDao, gdMemberDao: GoldDayMemberDao) {
        val firestore = firestoreInstance ?: return
        val gdCollection = firestore.collection("gold_days")
        val mCollection = firestore.collection("gold_day_members")

        // Sync Gold Days Up
        val localDays = goldDayDao.getAllGoldDays().first()
        for (item in localDays) {
            val map = mapOf(
                "id" to item.id,
                "name" to item.name,
                "amountPerRound" to item.amountPerRound,
                "intervalWeeks" to item.intervalWeeks,
                "totalRounds" to item.totalRounds,
                "currentRound" to item.currentRound,
                "isActive" to item.isActive,
                "managerCommissionPercent" to item.managerCommissionPercent,
                "timestamp" to item.timestamp,
                "siteCode" to item.siteCode
            )
            gdCollection.document(item.id.toString()).set(map, SetOptions.merge()).await()

            // Sync members of this day
            val members = gdMemberDao.getMembersOnce(item.id)
            for (m in members) {
                val mMap = mapOf(
                    "id" to m.id,
                    "goldDayId" to m.goldDayId,
                    "flatNo" to m.flatNo,
                    "residentName" to m.residentName,
                    "turnOrder" to m.turnOrder,
                    "isPaidForCurrentRound" to m.isPaidForCurrentRound
                )
                mCollection.document(m.id.toString()).set(mMap, SetOptions.merge()).await()
            }
        }

        // Sync Gold Days Down
        val snapshot = gdCollection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val item = GoldDay(
                id = id,
                name = map["name"] as? String ?: "",
                amountPerRound = (map["amountPerRound"] as? Number)?.toDouble() ?: 0.0,
                intervalWeeks = (map["intervalWeeks"] as? Number)?.toInt() ?: 4,
                totalRounds = (map["totalRounds"] as? Number)?.toInt() ?: 1,
                currentRound = (map["currentRound"] as? Number)?.toInt() ?: 1,
                isActive = map["isActive"] as? Boolean ?: true,
                managerCommissionPercent = (map["managerCommissionPercent"] as? Number)?.toDouble() ?: 0.0,
                timestamp = (map["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                siteCode = map["siteCode"] as? String ?: "PAPATYA123"
            )
            goldDayDao.insertGoldDay(item)
        }

        // Sync Members Down
        val mSnapshot = mCollection.get().await()
        for (doc in mSnapshot.documents) {
            val map = doc.data ?: continue
            val id = doc.id.toIntOrNull() ?: continue
            val m = GoldDayMember(
                id = id,
                goldDayId = (map["goldDayId"] as? Number)?.toInt() ?: 0,
                flatNo = map["flatNo"] as? String ?: "",
                residentName = map["residentName"] as? String ?: "",
                turnOrder = (map["turnOrder"] as? Number)?.toInt() ?: 0,
                isPaidForCurrentRound = map["isPaidForCurrentRound"] as? Boolean ?: false
            )
            gdMemberDao.insertMember(m)
        }
    }

    // ==========================================
    // 8. Registered Sites Sync (SaaS Siteleri)
    // ==========================================
    private suspend fun syncRegisteredSites(siteDao: RegisteredSiteDao) {
        val firestore = firestoreInstance ?: return
        val collection = firestore.collection("registered_sites")

        val localItems = siteDao.getAllSites().first()
        for (item in localItems) {
            val map = mapOf(
                "id" to item.id,
                "siteName" to item.siteName,
                "siteCode" to item.siteCode,
                "managerName" to item.managerName,
                "managerPhone" to item.managerPhone,
                "managerPassword" to item.managerPassword,
                "flatCount" to item.flatCount,
                "pricingPlan" to item.pricingPlan
            )
            collection.document(item.siteCode).set(map, SetOptions.merge()).await()
        }

        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val siteCode = map["siteCode"] as? String ?: doc.id
            if (siteCode.isBlank()) continue
            val item = RegisteredSite(
                id = (map["id"] as? Number)?.toInt() ?: 0,
                siteName = map["siteName"] as? String ?: "",
                siteCode = siteCode,
                managerName = map["managerName"] as? String ?: "",
                managerPhone = map["managerPhone"] as? String ?: "",
                managerPassword = map["managerPassword"] as? String ?: "",
                flatCount = (map["flatCount"] as? Number)?.toInt() ?: 12,
                pricingPlan = map["pricingPlan"] as? String ?: "SaaS Planı"
            )
            siteDao.insertSite(item)
        }
    }

    // ==========================================
    // 9. Registered Residents Sync (Sakin Hesapları)
    // ==========================================
    private suspend fun syncRegisteredResidents(residentDao: RegisteredResidentDao) {
        val firestore = firestoreInstance ?: return
        val collection = firestore.collection("registered_residents")

        val localItems = residentDao.getAllResidents().first()
        for (item in localItems) {
            val map = mapOf(
                "id" to item.id,
                "siteCode" to item.siteCode,
                "flatNo" to item.flatNo,
                "name" to item.name,
                "phone" to item.phone,
                "passwordCode" to item.passwordCode,
                "isApproved" to item.isApproved
            )
            // Use unique key combining siteCode and phone to avoid collisions
            val docId = "${item.siteCode}_${item.phone}"
            collection.document(docId).set(map, SetOptions.merge()).await()
        }

        val snapshot = collection.get().await()
        for (doc in snapshot.documents) {
            val map = doc.data ?: continue
            val phone = map["phone"] as? String ?: continue
            val siteCode = map["siteCode"] as? String ?: continue
            val item = RegisteredResident(
                id = (map["id"] as? Number)?.toInt() ?: 0,
                siteCode = siteCode,
                flatNo = map["flatNo"] as? String ?: "",
                name = map["name"] as? String ?: "",
                phone = phone,
                passwordCode = map["passwordCode"] as? String ?: "",
                isApproved = map["isApproved"] as? Boolean ?: true
            )
            residentDao.insertResident(item)
        }
    }
}
