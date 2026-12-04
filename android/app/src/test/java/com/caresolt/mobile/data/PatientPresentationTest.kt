package com.caresolt.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PatientPresentationTest {
    @Test
    fun slotsAreGroupedByDateInAscendingOrder() {
        val groups = groupSlotsByDate(
            listOf(
                Slot(id = "later-b", date = "2026-12-06", start = "11:00"),
                Slot(id = "earlier", date = "2026-12-05", start = "09:00"),
                Slot(id = "later-a", date = "2026-12-06", start = "10:00")
            )
        )

        assertEquals(listOf("2026-12-05", "2026-12-06"), groups.map { it.date })
        assertEquals(listOf("later-a", "later-b"), groups[1].slots.map { it.id })
    }

    @Test
    fun appointmentCarriesHospitalAndDoctorDisplayNames() {
        val appointment = Appointment(
            id = "appointment-1",
            date = "2026-12-05",
            time = "09:30:00",
            status = "confirmed",
            hospitalId = "hospital-1",
            doctorId = "doctor-1",
            hospitalName = "Care Solt Hospital",
            doctorName = "Dr. Example"
        )

        assertEquals("Care Solt Hospital", appointment.hospitalName)
        assertEquals("Dr. Example", appointment.doctorName)
    }
}
