package pk.edu.nfc.staffregistry.domain

import pk.edu.nfc.staffregistry.data.RegistryConstants
import pk.edu.nfc.staffregistry.data.local.HistoricalIdEntity
import pk.edu.nfc.staffregistry.data.local.StaffMasterEntity
import kotlin.math.min

data class DuplicateCandidate(
    val personalNo: Int,
    val displayName: String,
    val department: String,
    val status: String,
    val matchReason: String,
    val score: Double
)

object DuplicateNameMatcher {

    private val honorifics = setOf(
        "mr", "mrs", "ms", "miss", "dr", "engr", "prof", "hafiz", "hafiza", "syed", "ch", "rana", "muhammad", "m", "mohammad"
    )

    fun normalize(raw: String): String {
        return raw.lowercase()
            .replace(Regex("\\[.*?]"), " ")
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun coreTokens(raw: String): List<String> {
        val all = normalize(raw).split(" ").filter { it.length >= 2 }
        val filtered = all.filter { it !in honorifics }
        return if (filtered.isNotEmpty()) filtered else all
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, prev.size)
        }
        return prev[b.length]
    }

    fun similarity(a: String, b: String): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val maxLen = maxOf(a.length, b.length)
        return 1.0 - (levenshtein(a, b).toDouble() / maxLen.toDouble())
    }

    fun findMatches(
        queryName: String,
        staffMaster: List<StaffMasterEntity>,
        historicalIds: List<HistoricalIdEntity>,
        limit: Int = 6
    ): List<DuplicateCandidate> {
        val normQuery = normalize(queryName)
        if (normQuery.length < 3) return emptyList()
        val queryTokens = coreTokens(queryName)
        if (queryTokens.isEmpty()) return emptyList()

        val candidatesById = LinkedHashMap<Int, DuplicateCandidate>()

        fun evaluate(
            personalNo: Int,
            primaryName: String,
            alternateNames: List<String>,
            department: String,
            status: String
        ) {
            if (primaryName.startsWith("[Empty")) return
            val allNames = listOf(primaryName) + alternateNames.filter {
                it.isNotBlank() && !it.equals("MISSING", ignoreCase = true) && !it.all(Char::isDigit)
            }

            var bestScore = 0.0
            var bestReason = ""

            for (name in allNames) {
                val normTarget = normalize(name)
                if (normTarget.length < 2) continue
                val targetTokens = coreTokens(name)

                if (normTarget == normQuery) {
                    bestScore = 1.0
                    bestReason = "Exact name match"
                    break
                }
                if (normTarget.contains(normQuery) || (normQuery.length >= 5 && normQuery.contains(normTarget))) {
                    if (0.94 > bestScore) {
                        bestScore = 0.94
                        bestReason = "Name substring match"
                    }
                }

                if (targetTokens.isNotEmpty()) {
                    var matchedTokens = 0.0
                    for (qt in queryTokens) {
                        val bestTokSim = targetTokens.maxOf { tt ->
                            when {
                                qt == tt -> 1.0
                                tt.startsWith(qt) && qt.length >= 3 -> 0.88
                                qt.startsWith(tt) && tt.length >= 3 -> 0.88
                                else -> similarity(qt, tt)
                            }
                        }
                        if (bestTokSim >= 0.78) {
                            matchedTokens += bestTokSim
                        }
                    }
                    val tokenCoverage = matchedTokens / queryTokens.size.toDouble()
                    if (queryTokens.size >= 2 && tokenCoverage >= 0.80) {
                        val sc = (0.75 + tokenCoverage * 0.20).coerceAtMost(0.95)
                        if (sc > bestScore) {
                            bestScore = sc
                            bestReason = "Similar name tokens"
                        }
                    } else if (queryTokens.size == 1 && tokenCoverage >= 0.85 && queryTokens.first().length >= 4) {
                        if (0.80 > bestScore) {
                            bestScore = 0.80
                            bestReason = "Matching name part"
                        }
                    }
                }

                val fullSim = similarity(queryTokens.joinToString(" "), targetTokens.joinToString(" "))
                if (fullSim >= 0.76 && fullSim > bestScore) {
                    bestScore = fullSim
                    bestReason = "Fuzzy spelling match"
                }
            }

            if (bestScore >= 0.76) {
                val existing = candidatesById[personalNo]
                if (existing == null || bestScore > existing.score) {
                    candidatesById[personalNo] = DuplicateCandidate(
                        personalNo = personalNo,
                        displayName = primaryName,
                        department = department,
                        status = status,
                        matchReason = bestReason,
                        score = bestScore
                    )
                }
            }
        }

        staffMaster.forEach { s ->
            val st = if (s.employmentStatus != RegistryConstants.EMP_ACTIVE) {
                "${s.employmentStatus} • ${s.machineSyncStatus}"
            } else {
                s.machineSyncStatus
            }
            evaluate(
                personalNo = s.personalNo,
                primaryName = s.staffName,
                alternateNames = emptyList(),
                department = s.department,
                status = st
            )
        }

        historicalIds.forEach { h ->
            evaluate(
                personalNo = h.personalNo,
                primaryName = h.recommendedCleanName,
                alternateNames = listOf(h.af4cName, h.ckpgName, h.jymName, h.octNovPdfName),
                department = h.department,
                status = "${h.employmentStatus} • ${h.registryStatus}"
            )
        }

        return candidatesById.values
            .sortedWith(compareByDescending<DuplicateCandidate> { it.score }.thenBy { it.personalNo })
            .take(limit)
    }
}
