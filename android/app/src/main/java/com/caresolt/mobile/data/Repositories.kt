package com.caresolt.mobile.data

import kotlinx.serialization.json.*

const val BOOKING_RPC_VERIFIED = false

sealed interface SignUpResult { data object SignedIn : SignUpResult; data object ConfirmEmail : SignUpResult }

class AuthRepository(private val http: SupabaseHttp, private val store: SessionStore) {
    val isSignedIn get() = store.accessToken != null

    suspend fun signIn(email: String, password: String) {
        val res = http.request("POST", "/auth/v1/token", mapOf("grant_type" to "password"),
            buildJsonObject { put("email", email.trim()); put("password", password) }.toString(), anon = true)
        save(http.json.decodeFromString<AuthSession>(res))
    }

    suspend fun signUp(email: String, password: String): SignUpResult {
        val res = http.request("POST", "/auth/v1/signup", body =
            buildJsonObject { put("email", email.trim()); put("password", password) }.toString(), anon = true)
        val o = http.json.parseToJsonElement(res).jsonObject
        return if (o["access_token"] != null) { save(http.json.decodeFromString<AuthSession>(res)); SignUpResult.SignedIn }
        else SignUpResult.ConfirmEmail
    }

    suspend fun recover(email: String) {
        http.request("POST", "/auth/v1/recover", body = buildJsonObject { put("email", email.trim()) }.toString(), anon = true)
    }

    fun signOut() = store.clearSession()
    data class Identity(val role: String?, val patientId: String?)

    /** A patient is linked only through patients.user_id = auth.uid(); phone matching is never used for ownership. */
    suspend fun identity(): Identity {
        val uid = store.userId ?: return Identity(null, null)
        val role = runCatching { http.get<List<UserRow>>("/rest/v1/users", mapOf("id" to "eq.$uid", "select" to "id,role", "limit" to "1")).firstOrNull()?.role }.getOrNull()
        val pid = runCatching { http.get<List<Patient>>("/rest/v1/patients", mapOf("user_id" to "eq.$uid", "select" to "id,user_id", "limit" to "1")).firstOrNull()?.id }.getOrNull()
        return Identity(role, pid)
    }

    private fun save(s: AuthSession) {
        store.accessToken = s.accessToken; store.refreshToken = s.refreshToken
        store.userId = s.user.id; store.email = s.user.email
    }
}

class CareRepository(private val http: SupabaseHttp) {
    suspend fun hospitals(): List<Hospital> =
        http.get("/rest/v1/hospitals", mapOf("active" to "eq.true", "select" to "*", "order" to "name.asc"))

    suspend fun departments(hospitalId: String): List<Department> =
        http.get("/rest/v1/departments", mapOf("hospital_id" to "eq.$hospitalId", "active" to "eq.true", "select" to "*", "order" to "name.asc"))

    suspend fun doctors(hospitalId: String, departmentId: String): List<Doctor> {
        val sch = http.get<List<DoctorSchedule>>("/rest/v1/doctor_schedules",
            mapOf("hospital_id" to "eq.$hospitalId", "department_id" to "eq.$departmentId", "active" to "eq.true", "select" to "id,doctor_id"))
        val ids = sch.map { it.doctorId }.distinct()
        if (ids.isEmpty()) return emptyList()
        return http.rpc("get_public_doctors_for_booking", buildJsonObject { put("p_doctor_ids", JsonArray(ids.map { JsonPrimitive(it) })) })
    }

    private fun today(): String = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

    private suspend fun scheduleIds(doctorId: String): List<String> =
        http.get<List<DoctorSchedule>>("/rest/v1/doctor_schedules", mapOf("doctor_id" to "eq.$doctorId", "active" to "eq.true", "select" to "id,doctor_id")).map { it.id }

    suspend fun slots(doctorId: String): List<Slot> {
        val ids = scheduleIds(doctorId); if (ids.isEmpty()) return emptyList()
        return http.get("/rest/v1/schedule_slots", mapOf("schedule_id" to ("in.(" + ids.joinToString(",") + ")"), "is_available" to "eq.true", "slot_date" to ("gte." + today()), "select" to "*", "order" to "slot_date.asc,start_time.asc"))
    }

    suspend fun windows(doctorId: String, date: String): List<ConsultationWindow> =
        http.rpc("get_public_consultation_windows", buildJsonObject { put("p_doctor_id", doctorId); put("p_date", date) })

    private fun JsonObjectBuilder.patient(f: BookingForm) {
        put("p_patient_first_name", f.firstName); put("p_patient_last_name", f.lastName)
        put("p_patient_phone", f.phone); put("p_patient_email", f.email); put("p_patient_dob", f.dob)
    }

    suspend fun bookSlot(slotId: String, f: BookingForm) {
        check(BOOKING_RPC_VERIFIED) { "Booking RPC not verified yet" }
        http.request("POST", "/rest/v1/rpc/book_appointment", body = buildJsonObject { put("p_slot_id", slotId); patient(f) }.toString())
    }

    suspend fun bookWindow(scheduleId: String, date: String, f: BookingForm) {
        check(BOOKING_RPC_VERIFIED) { "Booking RPC not verified yet" }
        http.request("POST", "/rest/v1/rpc/book_consultation_window", body = buildJsonObject { put("p_schedule_id", scheduleId); put("p_date", date); patient(f) }.toString())
    }

    /** Return only the signed-in patient's booking summary; RLS remains the access boundary. */
    suspend fun myBookings(patientId: String): List<Appointment> {
        val rows = http.get<List<Appointment>>(
            "/rest/v1/appointments",
            mapOf(
                "patient_id" to "eq.$patientId",
                "select" to "id,status,scheduled_date,scheduled_time,hospital_id,doctor_id",
                "order" to "scheduled_date.desc,scheduled_time.desc"
            )
        )
        if (rows.isEmpty()) return emptyList()

        val hospitalIds = rows.mapNotNull { it.hospitalId }.distinct()
        val doctorIds = rows.mapNotNull { it.doctorId }.distinct()
        val hospitalNames = if (hospitalIds.isEmpty()) emptyMap() else runCatching {
            http.get<List<Hospital>>(
                "/rest/v1/hospitals",
                mapOf("id" to ("in.(" + hospitalIds.joinToString(",") + ")"), "select" to "id,name")
            ).associate { it.id to it.name }
        }.getOrDefault(emptyMap())
        val doctorNames = if (doctorIds.isEmpty()) emptyMap() else runCatching {
            http.rpc<List<Doctor>>(
                "get_public_doctors_for_booking",
                buildJsonObject { put("p_doctor_ids", JsonArray(doctorIds.map { JsonPrimitive(it) })) }
            ).associate { it.id to it.display }
        }.getOrDefault(emptyMap())

        return rows.map { appointment ->
            appointment.copy(
                hospitalName = appointment.hospitalId?.let(hospitalNames::get),
                doctorName = appointment.doctorId?.let(doctorNames::get)
            )
        }
    }
}
