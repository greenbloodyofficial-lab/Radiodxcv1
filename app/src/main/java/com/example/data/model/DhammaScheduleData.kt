package com.example.data.model

data class PoyaDayInfo(
    val dateIso: String, // YYYY-MM-DD
    val displayDate: String,
    val name: String,
    val description: String
)

data class DhammaProgramSlot(
    val id: String,
    val title: String,
    val stationId: String,
    val stationName: String,
    val hour: Int,
    val minute: Int,
    val durationMinutes: Int,
    val timeLabel: String,
    val description: String
)

object DhammaScheduleData {
    val poyaDays: List<PoyaDayInfo> = listOf(
        PoyaDayInfo("2026-12-23", "Dec 23, 2026", "Unduvap Full Moon Poya", "Sanghamitta Therani & Sri Maha Bodhi sapling arrival"),
        PoyaDayInfo("2027-01-22", "Jan 22, 2027", "Duruthu Full Moon Poya", "Buddha's first visit to Sri Lanka (Mahiyanganaya)"),
        PoyaDayInfo("2027-02-20", "Feb 20, 2027", "Navam Full Moon Poya", "Appointment of Sariputta & Moggallana Chief Disciples"),
        PoyaDayInfo("2027-03-22", "Mar 22, 2027", "Medin Full Moon Poya", "Buddha's return visit to Kapilavatthu"),
        PoyaDayInfo("2027-04-20", "Apr 20, 2027", "Bak Full Moon Poya", "Buddha's second visit to Sri Lanka (Nagadeepa)"),
        PoyaDayInfo("2027-05-20", "May 20, 2027", "Vesak Full Moon Poya", "Birth, Enlightenment & Parinirvana of Lord Buddha"),
        PoyaDayInfo("2027-06-18", "Jun 18, 2027", "Poson Full Moon Poya", "Arahant Mahinda Thera brings Buddhism to Mihintale"),
        PoyaDayInfo("2027-07-18", "Jul 18, 2027", "Esala Full Moon Poya", "First Dhamma Sermon (Dhammacakkappavattana Sutta)"),
        PoyaDayInfo("2027-08-17", "Aug 17, 2027", "Nikini Full Moon Poya", "First Buddhist Dhamma Council (Sangayana)"),
        PoyaDayInfo("2027-09-15", "Sep 15, 2027", "Binara Full Moon Poya", "Establishment of the Bhikkhuni Sasana"),
        PoyaDayInfo("2027-10-15", "Oct 15, 2027", "Vap Full Moon Poya", "End of Vas Retreat & Kathina Robe Offering season"),
        PoyaDayInfo("2027-11-13", "Nov 13, 2027", "Il Full Moon Poya", "First 60 Arahant missionaries sent out to teach Dhamma"),
        PoyaDayInfo("2027-12-13", "Dec 13, 2027", "Unduvap Full Moon Poya", "Sanghamitta Therani & Sri Maha Bodhi commemoration")
    )

    val dailyDhammaPrograms: List<DhammaProgramSlot> = listOf(
        DhammaProgramSlot(
            id = "morning_pirith",
            title = "Morning Seth Pirith & Maha Piritha",
            stationId = "rangiri_sl",
            stationName = "Rangiri Sri Lanka",
            hour = 5,
            minute = 0,
            durationMinutes = 45,
            timeLabel = "05:00 AM",
            description = "Start the day with protective Sinhala Pirith chanting"
        ),
        DhammaProgramSlot(
            id = "buddha_vandana",
            title = "Morning Buddha Vandana & Anushasana",
            stationId = "shraddha_lakviru",
            stationName = "Shraddha Radio",
            hour = 6,
            minute = 0,
            durationMinutes = 60,
            timeLabel = "06:00 AM",
            description = "Mahamevnawa morning offerings & Dhamma reflection"
        ),
        DhammaProgramSlot(
            id = "midday_dhamma",
            title = "Midday Saddhamma Deshana",
            stationId = "the_buddhist",
            stationName = "The Buddhist Radio",
            hour = 12,
            minute = 0,
            durationMinutes = 45,
            timeLabel = "12:00 PM",
            description = "Live sermon & Dhamma Q&A from Sri Sambodhi Viharaya"
        ),
        DhammaProgramSlot(
            id = "evening_pirith",
            title = "Evening Gilanpasa & Pirith Chanting",
            stationId = "damsara_radio",
            stationName = "Damsara Buddhist",
            hour = 18,
            minute = 0,
            durationMinutes = 45,
            timeLabel = "06:00 PM",
            description = "Peaceful evening chanting and Metta meditation"
        ),
        DhammaProgramSlot(
            id = "night_bana",
            title = "Night Dhamma Deshana (Bana)",
            stationId = "shraddha_lakviru",
            stationName = "Shraddha Radio",
            hour = 20,
            minute = 0,
            durationMinutes = 60,
            timeLabel = "08:00 PM",
            description = "Deep Sinhala Dhamma discourse for quiet reflection"
        ),
        DhammaProgramSlot(
            id = "late_vipassana",
            title = "Late Night Meditation & Pirith",
            stationId = "waharaka_radio",
            stationName = "Waharaka Radio",
            hour = 21,
            minute = 30,
            durationMinutes = 60,
            timeLabel = "09:30 PM",
            description = "Guided Vipassana contemplation before sleep"
        )
    )
}
