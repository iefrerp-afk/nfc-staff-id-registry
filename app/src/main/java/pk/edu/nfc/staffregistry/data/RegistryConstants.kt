package pk.edu.nfc.staffregistry.data

data class BiometricTerminal(
    val code: String,
    val serial: String,
    val label: String,
    val faceAlgorithm: String
)

data class NotableAdmin(
    val personalNo: Int,
    val name: String,
    val roleLabel: String,
    val reviewWarning: String? = null
)

object RegistryConstants {

    const val MIN_NEW_STAFF_ID = 525
    const val MAX_LEGACY_ID = 524
    const val MACHINE_LABEL_MAX_CHARS = 22
    const val DATABASE_VERSION = 2
    const val CURRENT_SEED_VERSION = 2

    const val EMP_ACTIVE = "Active"
    const val EMP_LEFT = "Left"
    const val EMP_TERMINATED = "Terminated"
    const val EMP_LONG_LEAVE = "On Long Leave"

    val EMPLOYMENT_STATUS_OPTIONS: List<String> = listOf(
        EMP_ACTIVE,
        EMP_LEFT,
        EMP_TERMINATED,
        EMP_LONG_LEAVE
    )

    val HISTORICAL_EMPLOYMENT_STATUSES: List<String> = listOf(
        "Active",
        "Left / Inactive",
        "Left (Former Owner)",
        "Active (ID Overwritten)",
        "Duplicate Slot",
        "Unused Slot",
        "Verify (Former vs New)"
    )

    const val PRIORITY_P1 = "P1 — URGENT (Both Active)"
    const val PRIORITY_P2_LEFT = "P2 — Former Owner Left"
    const val PRIORITY_P2_VERIFY = "P2 — Verify Former vs New"
    const val PRIORITY_P3 = "P3 — Vacated Slot Reused"

    val TERMINALS: List<BiometricTerminal> = listOf(
        BiometricTerminal(
            code = "AF4C",
            serial = "AF4C211960443",
            label = "Main Terminal",
            faceAlgorithm = "Face Algo 7"
        ),
        BiometricTerminal(
            code = "CKPG",
            serial = "CKPG224760097",
            label = "Machine 2",
            faceAlgorithm = "Face Algo 12"
        ),
        BiometricTerminal(
            code = "JYM",
            serial = "JYM6243800108",
            label = "Machine 3",
            faceAlgorithm = "Face Algo 12"
        )
    )

    val DEPARTMENTS: List<String> = listOf(
        "Accounts",
        "Admission",
        "Basic Sciences",
        "CS",
        "Chem",
        "Civil",
        "Commercial",
        "EE",
        "Examination",
        "Hostels",
        "Library",
        "ME",
        "Other / Verify",
        "P&A",
        "R&D",
        "R&M",
        "SBM",
        "Sports Complex",
        "Store"
    )

    val DEPARTMENT_SHORT_TAGS: Map<String, String> = mapOf(
        "Accounts" to "Acc",
        "Admission" to "Adm",
        "Basic Sciences" to "BS",
        "CS" to "CS",
        "Chem" to "Chem",
        "Civil" to "Civil",
        "Commercial" to "Com",
        "EE" to "EE",
        "Examination" to "Exam",
        "Hostels" to "Hstl",
        "Library" to "Lib",
        "ME" to "ME",
        "Other / Verify" to "Vrfy",
        "P&A" to "P&A",
        "R&D" to "R&D",
        "R&M" to "R&M",
        "SBM" to "SBM",
        "Sports Complex" to "SC",
        "Store" to "Str"
    )

    val ROSTER_TIERS: List<String> = listOf(
        "Official Master",
        "Other Active Staff",
        "Verify Owner"
    )

    val REGISTRY_STATUSES: List<String> = listOf(
        "Official Active (Synced All 3)",
        "Official — Missing on Machine(s)",
        "Other Active Staff",
        "DUPLICATE Low ID — DO NOT USE",
        "OVERWRITTEN Conflict — Fix First",
        "Verify Owner",
        "Inactive / Former — Do Not Reuse",
        "Empty / Numeric Slot — Reserved"
    )

    const val SYNC_ALL_3 = "Synced All 3"
    const val SYNC_MISSING = "Missing on Machine(s)"
    const val SYNC_FIX_OVERWRITE = "Fix Overwrite on AF4C"
    const val SYNC_VERIFY_OWNER = "Verify Owner"

    const val ENROLL_STATUS_READY = "Ready & Synced"
    const val ENROLL_STATUS_PENDING = "Pending Machines"
    const val ENROLL_STATUS_RESERVED = "Reserved Slot"

    val ENROLL_MACHINE_STATES = listOf("Pending", "Yes", "N/A")

    val ORIGINAL_MISSING_IDS: Set<Int> = setOf(
        456, 458, 501, 503, 504, 506, 510, 512, 515, 517, 518, 519, 524
    )

    val CONFIRMED_V22_LEFT_IDS: Set<Int> = setOf(179, 316)
    val CONFIRMED_V22_ACTIVE_IDS: Set<Int> = setOf(146)
    val FORMER_OWNER_LEFT_IDS: Set<Int> = setOf(17, 18, 25, 52)
    val P1_URGENT_OVERWRITE_IDS: Set<Int> = setOf(11, 155)
    val P2_VERIFY_IDS: Set<Int> = setOf(20, 63)

    val MACHINE_LABEL_SUGGESTIONS: Map<Int, String> = mapOf(
        456 to "Ms. Fiza Khalil",
        458 to "Mr. Muhammad Awais Alt",
        501 to "Khizar",
        503 to "Asad Ali (Sports)",
        504 to "Kashan",
        506 to "Saud",
        510 to "Rai Waheed Asad",
        512 to "Bilal Bhatti",
        515 to "Shan Iqbal",
        517 to "Irfan Basra",
        518 to "Aashan Nasir",
        519 to "Waheed Iqbal",
        524 to "Mr.Nadeem Masih"
    )

    val NOTABLE_ADMINS: Map<Int, NotableAdmin> = mapOf(
        270 to NotableAdmin(270, "Mr. Waqas Irshad", "AF4C, CKPG, JYM"),
        316 to NotableAdmin(
            316,
            "Mr. Fiaz Waheed",
            "AF4C, CKPG",
            reviewWarning = "URGENT SECURITY: Departed staff still holds Admin on AF4C & CKPG. Verify a 2nd active Admin exists alongside ID 270 (Mr. Waqas Irshad), revoke Admin, wipe FP/Face/PIN on all 3 machines, and rotate Comm Key."
        ),
        18 to NotableAdmin(
            18,
            "Ammar Rafiq",
            "CKPG",
            reviewWarning = "URGENT SECURITY: Former owner still holds Admin privilege on CKPG224760097 — revoke Admin, wipe ID 18, and move M. Ismail (ismailcs) to Official ID 449."
        )
    )

    val STANDARD_ENROLLMENT_AND_OFFBOARDING_SOP: List<Pair<String, String>> = listOf(
        "1. Pre-Check Before Enrollment" to "Search the 451 Historical Ledger or Quick ID Lookup by name first so no employee receives a duplicate ID or reuses a departed staff slot.",
        "2. Assign Sequential ID 525+ Forever" to "New hires MUST start sequentially at ID 525+ on AF4C211960443, CKPG224760097, and JYM6243800108. NEVER reuse departed or legacy IDs 1–524.",
        "3. Same ID & Face Algo Rules" to "Enter the identical Personal No. on all 3 terminals. AF4C uses Face Algo 7 while CKPG & JYM use Face Algo 12 — enroll faces directly on newer terminals (CKPG ↔ JYM can share Algo 12 templates).",
        "4. Disambiguate Duplicate Names (<=22 chars)" to "For matching names (e.g. Asad Ali ID 190 ME vs ID 503 Sports Complex), set a clear machine label like \"Asad Ali (Sports)\" within 22 characters.",
        "5. Immediate Offboarding & Biometric Wipe" to "When an employee leaves or is terminated, record their Exit Date for HR payroll, mark status as Left/Terminated, and wipe FP/Face/PIN across AF4C, CKPG & JYM.",
        "6. Admin Security & Payroll Audit Lock" to "For departed Admins (e.g. ID 316, ID 18), ensure a 2nd active Admin exists alongside ID 270 (Mr. Waqas Irshad), revoke Admin, rotate Comm Key, and keep the exited ID permanently locked so historical attlog.dat payroll audits stay intact."
    )

    fun isDepartedEmploymentStatus(status: String): Boolean {
        val s = status.trim().lowercase()
        return s == "left" || s == "terminated" || s.startsWith("left ") || s.contains("inactive") || s.contains("former")
    }
}
