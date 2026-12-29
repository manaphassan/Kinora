package my.slotify.app.core.designsystem.theme

/** Timetable screen and KPM takwim calendar dialog copy. Accessed as `strings.timetableUi`. */
data class TimetableStrings(
    // Section headers
    val groupTracker: String,
    val trackerSummary: (String) -> String,

    // School weekdays (1 = Monday … 5 = Friday)
    val dayMonday: String,
    val dayTuesday: String,
    val dayWednesday: String,
    val dayThursday: String,
    val dayFriday: String,

    // Header & session badge
    val studentFallback: String,
    val sessionBadgeMorning: (String) -> String,
    val sessionBadgeAfternoon: (String) -> String,
    val fullDay: String,
    val gap: String,
    val overlap: String,
    val checkTimes: String,
    val noSessions: String,
    val sessionHours: String,
    val today: String,
    val addSlotDesc: String,

    // Realtime tracker
    val clockLiveTag: String,
    val clockPreviewTag: String,
    val simLiveChip: String,
    val noClassOrBreak: String,
    val sessionFinished: String,

    // Day view & slot card
    val emptyDaySlots: String,
    val breakFallbackLabel: String,
    val subjectTeacherFallback: String,
    val slotOptionsDesc: String,
    val deleteSlotButton: String,

    // Week view
    val noSlotsYet: String,

    // Tomorrow view
    val bookTypeTextbook: String,
    val bookTypeWorkbook: String,
    val preparation: String,
    val booksFor: (String) -> String,
    val noBooks: String,
    val noLessons: String,

    // Add slot dialog
    val addSlotTitle: String,
    val dayLabel: String,
    val subjectLabel: String,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val teacherNameLabel: String,
    val teacherNamePlaceholder: String,
    val roomLabel: String,
    val roomPlaceholder: String,
    val textbookToggle: String,
    val workbookToggle: String,
    val invalidTimeMessage: String,
    val saveSlotButton: String,

    // KPM takwim calendar dialog
    val takwimTitle: String,
    val takwimSubtitle: String,
    val academicStatusLabel: String,
    val currentTermOngoing: (String) -> String,
    val sessionYearFallback: String,
    val groupBadge: String,
    val takwimTabAll: String,
    val takwimTabTermBreaks: String,
    val takwimTabPublicHolidays: String,
    val holidayOngoing: String,
    val holidayToday: String,
    val holidayDaysUntil: (Long) -> String,
    val holidayPast: String,
    val closeTakwimButton: String
)

val BmTimetableStrings = TimetableStrings(
    groupTracker = "Penjejak Masa Nyata",
    trackerSummary = { subject -> "Sekarang: $subject" },

    // School weekdays
    dayMonday = "Isnin",
    dayTuesday = "Selasa",
    dayWednesday = "Rabu",
    dayThursday = "Khamis",
    dayFriday = "Jumaat",

    // Header & session badge
    studentFallback = "Murid",
    sessionBadgeMorning = { school -> "$school · Pagi" },
    sessionBadgeAfternoon = { school -> "$school · Petang" },
    fullDay = "Sepenuh hari",
    gap = "Jeda antara sesi",
    overlap = "Sesi bertindih",
    checkTimes = "Semak waktu kelas",
    noSessions = "Belum ada sesi sekolah.",
    sessionHours = "Waktu sesi sekolah",
    today = "Hari ini",
    addSlotDesc = "Tambah kelas",

    // Realtime tracker
    clockLiveTag = "kini",
    clockPreviewTag = "pratonton",
    simLiveChip = "Kini",
    noClassOrBreak = "Tiada Kelas / Rehat",
    sessionFinished = "Tiada kelas seterusnya",

    // Day view & slot card
    emptyDaySlots = "Belum ada kelas untuk hari ini.",
    breakFallbackLabel = "Kantin / Rehat",
    subjectTeacherFallback = "Guru Subjek",
    slotOptionsDesc = "Opsyen",
    deleteSlotButton = "Padam Slot",

    // Week view
    noSlotsYet = "Tiada slot lagi",

    // Tomorrow view
    bookTypeTextbook = "Buku Teks",
    bookTypeWorkbook = "Buku Aktiviti",
    preparation = "Persediaan",
    booksFor = { "Buku untuk $it" },
    noBooks = "Tiada buku disenaraikan untuk kelas ini.",
    noLessons = "Jadual subjek belum tersedia.",

    // Add slot dialog
    addSlotTitle = "➕ Tambah Waktu Belajar",
    dayLabel = "Hari",
    subjectLabel = "Subjek",
    startTimeLabel = "Mula (HH:MM)",
    endTimeLabel = "Tamat (HH:MM)",
    teacherNameLabel = "Nama Guru (pilihan)",
    teacherNamePlaceholder = "cth: Cikgu Rosli",
    roomLabel = "Bilik / Lokasi (pilihan)",
    roomPlaceholder = "cth: Bilik 2 Imtiaz",
    textbookToggle = "📘 Buku Teks",
    workbookToggle = "📙 Buku Aktiviti",
    invalidTimeMessage = "Masa tidak sah: gunakan format HH:MM dan pastikan masa mula sebelum masa tamat.",
    saveSlotButton = "Simpan Waktu",

    // KPM takwim calendar dialog
    takwimTitle = "Takwim Persekolahan KPM",
    takwimSubtitle = "Sesi 2026/2027 • Kumpulan B (Selangor)",
    academicStatusLabel = "STATUS SESI AKADEMIK",
    currentTermOngoing = { term -> "$term (Sedang Berjalan)" },
    sessionYearFallback = "Sesi 2026/2027",
    groupBadge = "Kumpulan B",
    takwimTabAll = "Semua",
    takwimTabTermBreaks = "Cuti Penggal",
    takwimTabPublicHolidays = "Cuti Umum",
    holidayOngoing = "Sedang Berlangsung!",
    holidayToday = "Hari Ini!",
    holidayDaysUntil = { days -> "Lagi $days hari" },
    holidayPast = "Telah Lepas",
    closeTakwimButton = "Tutup Takwim"
)

val EnTimetableStrings = TimetableStrings(
    groupTracker = "Live Tracker",
    trackerSummary = { subject -> "Now: $subject" },

    // School weekdays
    dayMonday = "Monday",
    dayTuesday = "Tuesday",
    dayWednesday = "Wednesday",
    dayThursday = "Thursday",
    dayFriday = "Friday",

    // Header & session badge
    studentFallback = "Student",
    sessionBadgeMorning = { school -> "$school · Morning" },
    sessionBadgeAfternoon = { school -> "$school · Afternoon" },
    fullDay = "Full day",
    gap = "Gap between sessions",
    overlap = "Sessions overlap",
    checkTimes = "Check lesson times",
    noSessions = "No school sessions yet.",
    sessionHours = "School session hours",
    today = "Today",
    addSlotDesc = "Add class",

    // Realtime tracker
    clockLiveTag = "live",
    clockPreviewTag = "preview",
    simLiveChip = "Now",
    noClassOrBreak = "No Class / Break",
    sessionFinished = "No later classes",

    // Day view & slot card
    emptyDaySlots = "No classes for this day yet.",
    breakFallbackLabel = "Canteen / Break",
    subjectTeacherFallback = "Subject Teacher",
    slotOptionsDesc = "Options",
    deleteSlotButton = "Delete Slot",

    // Week view
    noSlotsYet = "No slots yet",

    // Tomorrow view
    bookTypeTextbook = "Textbook",
    bookTypeWorkbook = "Activity Book",
    preparation = "Prepare",
    booksFor = { "Books for $it" },
    noBooks = "No books listed for these classes.",
    noLessons = "No subject timetable for this day yet.",

    // Add slot dialog
    addSlotTitle = "➕ Add Study Period",
    dayLabel = "Day",
    subjectLabel = "Subject",
    startTimeLabel = "Start (HH:MM)",
    endTimeLabel = "End (HH:MM)",
    teacherNameLabel = "Teacher Name (optional)",
    teacherNamePlaceholder = "e.g. Cikgu Rosli",
    roomLabel = "Room / Location (optional)",
    roomPlaceholder = "e.g. Bilik 2 Imtiaz",
    textbookToggle = "📘 Textbook",
    workbookToggle = "📙 Activity Book",
    invalidTimeMessage = "Invalid time: use the HH:MM format and make sure the start time is before the end time.",
    saveSlotButton = "Save Period",

    // KPM takwim calendar dialog
    takwimTitle = "KPM School Calendar (Takwim)",
    takwimSubtitle = "Session 2026/2027 • Group B (Selangor)",
    academicStatusLabel = "ACADEMIC SESSION STATUS",
    currentTermOngoing = { term -> "$term (Ongoing)" },
    sessionYearFallback = "Session 2026/2027",
    groupBadge = "Group B",
    takwimTabAll = "All",
    takwimTabTermBreaks = "Term Breaks",
    takwimTabPublicHolidays = "Public Holidays",
    holidayOngoing = "Happening Now!",
    holidayToday = "Today!",
    holidayDaysUntil = { days -> "In $days days" },
    holidayPast = "Past",
    closeTakwimButton = "Close Calendar"
)
