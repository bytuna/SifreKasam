package com.bytuna.sifrekasam.sync

import com.bytuna.sifrekasam.model.VaultEntry

enum class DuplicateAction {
    KEEP_LOCAL,
    REPLACE_WITH_REMOTE,
    KEEP_BOTH
}

data class DuplicateWarning(
    val signature: String,
    val localEntry: VaultEntry,
    val remoteEntry: VaultEntry,
    val selectedAction: DuplicateAction = DuplicateAction.KEEP_LOCAL
)

data class SyncPlan(
    val baseMerged: List<VaultEntry>,
    val autoAddedCount: Int,
    val autoUpdatedCount: Int,
    val duplicateWarnings: List<DuplicateWarning>
)

object SyncEngine {

    /**
     * İki cihazdaki kayıtları karşılaştırır:
     * - Aynı UUID varsa en güncel olanı (updatedAt) seçer.
     * - Farklı UUID ama aynı mantıksal imzalardan (domain+kullanıcı, IBAN, KartNo, Kategori+Başlık)
     *   herhangi biri eşleşiyorsa mükerrer uyarısı (DuplicateWarning) üretir.
     */
    fun computeSyncPlan(
        localEntries: List<VaultEntry>,
        remoteEntries: List<VaultEntry>
    ): SyncPlan {
        val localById = localEntries.associateBy { it.id }.toMutableMap()
        val localActiveBySig = mutableMapOf<String, VaultEntry>()
        for (entry in localEntries) {
            if (!entry.isDeleted) {
                for (sig in entry.duplicateSignatures()) {
                    localActiveBySig.putIfAbsent(sig, entry)
                }
            }
        }

        var autoAdded = 0
        var autoUpdated = 0
        val warnings = mutableListOf<DuplicateWarning>()

        for (remote in remoteEntries) {
            val existingById = localById[remote.id]
            if (existingById != null) {
                if (remote.updatedAt > existingById.updatedAt) {
                    localById[remote.id] = remote
                    autoUpdated++
                }
                continue
            }

            if (remote.isDeleted) {
                continue
            }

            val remoteSigs = remote.duplicateSignatures()
            val matchedPair = remoteSigs.firstNotNullOfOrNull { sig ->
                localActiveBySig[sig]?.let { sig to it }
            }

            if (matchedPair != null) {
                warnings.add(
                    DuplicateWarning(
                        signature = matchedPair.first,
                        localEntry = matchedPair.second,
                        remoteEntry = remote
                    )
                )
            } else {
                localById[remote.id] = remote
                for (sig in remoteSigs) {
                    localActiveBySig.putIfAbsent(sig, remote)
                }
                autoAdded++
            }
        }

        return SyncPlan(
            baseMerged = localById.values.toList(),
            autoAddedCount = autoAdded,
            autoUpdatedCount = autoUpdated,
            duplicateWarnings = warnings
        )
    }

    fun applyDuplicateDecisions(
        plan: SyncPlan,
        decisions: Map<String, DuplicateAction>
    ): List<VaultEntry> {
        val resultMap = plan.baseMerged.associateBy { it.id }.toMutableMap()
        for (warning in plan.duplicateWarnings) {
            val action = decisions[warning.remoteEntry.id] ?: warning.selectedAction
            when (action) {
                DuplicateAction.KEEP_LOCAL -> Unit
                DuplicateAction.REPLACE_WITH_REMOTE -> {
                    resultMap[warning.localEntry.id] = warning.remoteEntry.copy(
                        id = warning.localEntry.id,
                        updatedAt = maxOf(warning.localEntry.updatedAt, warning.remoteEntry.updatedAt)
                    )
                }
                DuplicateAction.KEEP_BOTH -> {
                    resultMap[warning.remoteEntry.id] = warning.remoteEntry
                }
            }
        }
        return resultMap.values.toList()
    }
}
