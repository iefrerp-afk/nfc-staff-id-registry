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
    const val DATABASE_VERSION = 1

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
        316 to NotableAdmin(316, "Mr. Fiaz Waheed", "AF4C, CKPG"),
        18 to NotableAdmin(
            18,
            "Ammar Rafiq",
            "CKPG",
            reviewWarning = "Admin privilege active on CKPG224760097 — review & revoke if retired."
        )
    )

    val STANDARD_ENROLLMENT_SOP: List<Pair<String, String>> = listOf(
        "1. Check Before Enrolling" to "Search the 451 Historical Ledger by name first to ensure the employee does not already have an official or legacy ID.",
        "2. Assign Sequential ID 525+" to "Open Enroll (525+) and use the next sequential available ID starting at 525. NEVER reuse IDs 1–524.",
        "3. Same ID on All 3 Machines" to "Enter the exact same Personal No. on AF4C211960443, CKPG224760097, and JYM6243800108.",
        "4. Face Algorithm Compatibility" to "AF4C uses Face Algo 7 while CKPG & JYM use Face Algo 12 — enroll faces directly on newer machines under the matching Personal No.",
        "5. Clear Display Names (<=22 chars)" to "For duplicate names (e.g. Asad Ali ID 190 vs ID 503), add a short department tag like \"Asad Ali (Sports)\" or \"Asad Ali (SC)\" on the machine.",
        "6. Promote & Export Registry" to "Once enrolled on all 3 terminals, tap Promote to Staff Master and export an updated Excel/JSON backup for desktop HR reporting."
    )
}
