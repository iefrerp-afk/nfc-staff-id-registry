package pk.edu.nfc.staffregistry.sync

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class RemoteStaffItem(
    val srNo: Int,
    val personalNo: String,
    val staffName: String,
    val designation: String,
    val department: String,
    val departmentId: Int,
    val employmentStatus: String,
    val exitDate: String,
    val seniorityRank: Int?,
    val notes: String,
    val updatedAt: String
)

data class RemoteDeptSummary(
    val deptId: Int,
    val department: String,
    val staffCount: Int,
    val presentAny: Int,
    val absentAll: Int,
    val totalPresentDays: Int,
    val totalAbsentDays: Int,
    val avgPct: Double
)

data class RemoteAttendanceRow(
    val srNo: Int,
    val personalNo: String,
    val staffName: String,
    val designation: String,
    val department: String,
    val departmentId: Int,
    val employmentStatus: String,
    val presentDays: Int,
    val absentDays: Int,
    val workingDays: Int,
    val attendancePct: Double,
    val firstPunch: String,
    val lastPunch: String,
    val presentToday: Boolean?
)

data class RemoteDashboard(
    val periodLabel: String,
    val startDate: String,
    val endDate: String,
    val isSingleDay: Boolean,
    val isOffDay: Boolean,
    val workingDaysCount: Int,
    val lastSyncLabel: String,
    val totalStaff: Int,
    val presentStaffCount: Int,
    val absentStaffCount: Int,
    val avgAttendancePct: Double,
    val departments: List<RemoteDeptSummary>,
    val staff: List<RemoteAttendanceRow>
)

data class RemoteTimelineDay(
    val date: String,
    val dateLabel: String,
    val day: String,
    val status: String,
    val badge: String,
    val firstPunch: String,
    val lastPunch: String,
    val punchCount: Int,
    val machines: String,
    val methods: String
)

data class RemoteStaffTimeline(
    val personalNo: String,
    val staffName: String,
    val designation: String,
    val department: String,
    val employmentStatus: String,
    val periodLabel: String,
    val presentDays: Int,
    val absentDays: Int,
    val workingDays: Int,
    val attendancePct: Double,
    val days: List<RemoteTimelineDay>
)

class PortalSyncPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("nfc_portal_sync", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = prefs.getString("base_url", "https://nfciefrfsd.pythonanywhere.com") ?: "https://nfciefrfsd.pythonanywhere.com"
        set(v) = prefs.edit().putString("base_url", v.trim().trimEnd('/')).apply()

    var syncToken: String
        get() = prefs.getString("sync_token", "") ?: ""
        set(v) = prefs.edit().putString("sync_token", v.trim()).apply()

    var lastSyncedLabel: String
        get() = prefs.getString("last_synced_label", "Never synced") ?: "Never synced"
        set(v) = prefs.edit().putString("last_synced_label", v).apply()

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && syncToken.isNotBlank()
}

class PortalSyncClient(private val prefs: PortalSyncPrefs) {

    private suspend fun getJson(urlStr: String): JSONObject = withContext(Dispatchers.IO) {
        require(prefs.isConfigured) { "Set Portal URL and Sync Token in Sync Settings first." }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty("X-Sync-Token", prefs.syncToken)
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = BufferedReader(InputStreamReader(stream)).use { it.readText() }
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: $body")
            }
            JSONObject(body)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchStaffMaster(): Pair<String, List<RemoteStaffItem>> {
        val json = getJson("${prefs.baseUrl}/api/mobile/staff-master/")
        val lastSync = json.optJSONObject("last_sync")?.optString("synced_label").orEmpty()
        val arr = json.getJSONArray("staff")
        val items = buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    RemoteStaffItem(
                        srNo = o.optInt("sr_no"),
                        personalNo = o.getString("personal_no"),
                        staffName = o.getString("staff_name"),
                        designation = o.optString("designation"),
                        department = o.optString("department"),
                        departmentId = o.optInt("department_id"),
                        employmentStatus = o.optString("employment_status", "Active"),
                        exitDate = o.optString("exit_date"),
                        seniorityRank = if (o.isNull("seniority_rank")) null else o.optInt("seniority_rank"),
                        notes = o.optString("notes"),
                        updatedAt = o.optString("updated_at")
                    )
                )
            }
        }
        return lastSync to items
    }

    suspend fun fetchDashboard(
        preset: String = "cycle",
        dateFrom: String = "",
        dateTo: String = "",
        deptId: Int? = null,
        sort: String = "seniority",
        query: String = ""
    ): RemoteDashboard {
        val b = Uri.parse("${prefs.baseUrl}/api/mobile/dashboard/").buildUpon()
            .appendQueryParameter("preset", preset)
            .appendQueryParameter("sort", sort)
        if (dateFrom.isNotBlank()) b.appendQueryParameter("date_from", dateFrom)
        if (dateTo.isNotBlank()) b.appendQueryParameter("date_to", dateTo)
        if (deptId != null) b.appendQueryParameter("dept", deptId.toString())
        if (query.isNotBlank()) b.appendQueryParameter("q", query)

        val json = getJson(b.build().toString())
        val kpis = json.getJSONObject("kpis")
        val lastSync = json.optJSONObject("last_sync")?.optString("synced_label").orEmpty()

        val deptsArr = json.getJSONArray("departments")
        val depts = buildList(deptsArr.length()) {
            for (i in 0 until deptsArr.length()) {
                val d = deptsArr.getJSONObject(i)
                add(
                    RemoteDeptSummary(
                        deptId = d.optInt("dept_id"),
                        department = d.optString("department"),
                        staffCount = d.optInt("staff_count"),
                        presentAny = d.optInt("present_any"),
                        absentAll = d.optInt("absent_all"),
                        totalPresentDays = d.optInt("total_present_days"),
                        totalAbsentDays = d.optInt("total_absent_days"),
                        avgPct = d.optDouble("avg_pct", 0.0)
                    )
                )
            }
        }

        val staffArr = json.getJSONArray("staff")
        val staff = buildList(staffArr.length()) {
            for (i in 0 until staffArr.length()) {
                val s = staffArr.getJSONObject(i)
                add(
                    RemoteAttendanceRow(
                        srNo = s.optInt("sr_no"),
                        personalNo = s.getString("personal_no"),
                        staffName = s.getString("staff_name"),
                        designation = s.optString("designation"),
                        department = s.optString("department"),
                        departmentId = s.optInt("department_id"),
                        employmentStatus = s.optString("employment_status", "Active"),
                        presentDays = s.optInt("present_days"),
                        absentDays = s.optInt("absent_days"),
                        workingDays = s.optInt("working_days"),
                        attendancePct = s.optDouble("attendance_pct", 0.0),
                        firstPunch = s.optString("first_punch"),
                        lastPunch = s.optString("last_punch"),
                        presentToday = if (s.isNull("present_today")) null else s.optBoolean("present_today")
                    )
                )
            }
        }

        return RemoteDashboard(
            periodLabel = json.optString("period_label"),
            startDate = json.optString("start_date"),
            endDate = json.optString("end_date"),
            isSingleDay = json.optBoolean("is_single_day"),
            isOffDay = json.optBoolean("is_off_day"),
            workingDaysCount = json.optInt("working_days_count"),
            lastSyncLabel = lastSync,
            totalStaff = kpis.optInt("total_staff"),
            presentStaffCount = kpis.optInt("present_staff_count"),
            absentStaffCount = kpis.optInt("absent_staff_count"),
            avgAttendancePct = kpis.optDouble("avg_attendance_pct", 0.0),
            departments = depts,
            staff = staff
        )
    }

    suspend fun fetchStaffTimeline(
        personalNo: String,
        preset: String = "cycle",
        dateFrom: String = "",
        dateTo: String = ""
    ): RemoteStaffTimeline {
        val b = Uri.parse("${prefs.baseUrl}/api/mobile/staff/$personalNo/").buildUpon()
            .appendQueryParameter("preset", preset)
        if (dateFrom.isNotBlank()) b.appendQueryParameter("date_from", dateFrom)
        if (dateTo.isNotBlank()) b.appendQueryParameter("date_to", dateTo)

        val json = getJson(b.build().toString())
        val st = json.getJSONObject("staff")
        val sum = json.getJSONObject("summary")
        val daysArr = json.getJSONArray("days")
        val days = buildList(daysArr.length()) {
            for (i in 0 until daysArr.length()) {
                val d = daysArr.getJSONObject(i)
                add(
                    RemoteTimelineDay(
                        date = d.optString("date"),
                        dateLabel = d.optString("date_label"),
                        day = d.optString("day"),
                        status = d.optString("status"),
                        badge = d.optString("badge"),
                        firstPunch = d.optString("first_punch"),
                        lastPunch = d.optString("last_punch"),
                        punchCount = d.optInt("punch_count"),
                        machines = d.optString("machines"),
                        methods = d.optString("methods")
                    )
                )
            }
        }

        return RemoteStaffTimeline(
            personalNo = st.optString("personal_no"),
            staffName = st.optString("staff_name"),
            designation = st.optString("designation"),
            department = st.optString("department"),
            employmentStatus = st.optString("employment_status"),
            periodLabel = json.optString("period_label"),
            presentDays = sum.optInt("present_days"),
            absentDays = sum.optInt("absent_days"),
            workingDays = sum.optInt("working_days"),
            attendancePct = sum.optDouble("attendance_pct", 0.0),
            days = days
        )
    }
}
