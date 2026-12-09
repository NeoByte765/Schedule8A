package com.school.schedule8a

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

data class Lesson(
    val number: Int,
    val name: String,
    val room: String
)

data class Bell(
    val number: Int,
    val start: LocalTime,
    val end: LocalTime
)

sealed class ScheduleStatus {
    data class InClass(
        val current: Lesson,
        val bell: Bell,
        val minutesLeft: Long,
        val progress: Float,
        val currentIndex: Int,
        val totalToday: Int,
        val next: Lesson?,
        val nextBell: Bell?
    ) : ScheduleStatus()

    data class Break(
        val minutesLeft: Long,
        val progress: Float,
        val passedCount: Int,
        val totalToday: Int,
        val next: Lesson,
        val nextBell: Bell
    ) : ScheduleStatus()

    data class BeforeSchool(
        val next: Lesson,
        val nextBell: Bell,
        val minutesUntil: Long,
        val totalToday: Int
    ) : ScheduleStatus()

    data class AfterSchool(
        val tomorrowFirst: Lesson?,
        val tomorrowLabel: String
    ) : ScheduleStatus()
}

object ScheduleRepository {
    val bells = listOf(
        Bell(1, LocalTime.of(8, 0), LocalTime.of(8, 40)),
        Bell(2, LocalTime.of(8, 50), LocalTime.of(9, 30)),
        Bell(3, LocalTime.of(9, 40), LocalTime.of(10, 20)),
        Bell(4, LocalTime.of(10, 30), LocalTime.of(11, 10)),
        Bell(5, LocalTime.of(11, 20), LocalTime.of(12, 0)),
        Bell(6, LocalTime.of(12, 10), LocalTime.of(12, 50)),
        Bell(7, LocalTime.of(13, 0), LocalTime.of(13, 40)),
        Bell(8, LocalTime.of(13, 50), LocalTime.of(14, 30))
    )

    fun isNativeLitWeek(date: LocalDate): Boolean {
        val anchorMonday = LocalDate.of(2026, 12, 7)
        val weeksBetween = ChronoUnit.WEEKS.between(anchorMonday, date)
        return Math.floorMod(weeksBetween, 2L) == 1L
    }

    fun getLessonsForDate(date: LocalDate): List<Lesson> {
        val nativeLitActive = isNativeLitWeek(date)
        return when (date.dayOfWeek) {
            DayOfWeek.MONDAY -> listOf(
                Lesson(1, "Физика", "13"),
                Lesson(2, "Алгебра", "6"),
                Lesson(3, "Труд (техн.)", "17/с"),
                Lesson(4, "ВИС", "6"),
                Lesson(5, "География", "5"),
                Lesson(6, "Русский язык", "6"),
                Lesson(7, "РоВ", "5")
            )
            DayOfWeek.TUESDAY -> listOf(
                Lesson(1, "Биология", "1"),
                Lesson(2, "История", "2"),
                Lesson(3, "Геометрия", "6"),
                Lesson(4, "Информатика", "7"),
                Lesson(5, "Химия", "1"),
                Lesson(6, "Родной язык", "4"),
                Lesson(7, "Физ-ра", "с")
            )
            DayOfWeek.WEDNESDAY -> buildList {
                add(Lesson(1, "Химия", "1"))
                add(Lesson(2, "Ин. яз.", "12/13"))
                add(Lesson(3, "Алгебра", "6"))
                add(Lesson(4, "Геометрия", "6"))
                add(Lesson(5, "ОБЗР", "13"))
                add(Lesson(6, "Литература", "4"))
                if (nativeLitActive) add(Lesson(7, "Род. лит-ра", "5"))
            }
            DayOfWeek.THURSDAY -> listOf(
                Lesson(1, "РМГ", "5"),
                Lesson(2, "История", "2"),
                Lesson(3, "Ин. яз.", "12/13"),
                Lesson(4, "Физ-ра", "с"),
                Lesson(5, "Биология", "1"),
                Lesson(6, "География", "5"),
                Lesson(7, "Русский язык", "5"),
                Lesson(8, "Родной язык", "3")
            )
            DayOfWeek.FRIDAY -> buildList {
                if (!nativeLitActive) add(Lesson(1, "Музыка", "4"))
                add(Lesson(2, "Физика", "7"))
                add(Lesson(3, "Ин. яз.", "12/13"))
                add(Lesson(4, "История", "2"))
                add(Lesson(5, "Русский язык", "2"))
                add(Lesson(6, "Литература", "4"))
                add(Lesson(7, "Алгебра", "6"))
            }
            else -> emptyList()
        }
    }

    fun getSubjectEmoji(name: String): String = when {
        name.contains("Химия", true) -> "🧪"
        name.contains("Физика", true) -> "⚛️"
        name.contains("Алгебра", true) || name.contains("ВИС", true) -> "📊"
        name.contains("Геометрия", true) -> "📐"
        name.contains("Биология", true) -> "🧬"
        name.contains("История", true) -> "🏛️"
        name.contains("Информатика", true) -> "💻"
        name.contains("Физ-ра", true) -> "⚽"
        name.contains("География", true) -> "🌍"
        name.contains("Русский", true) || name.contains("Родной", true) -> "✍️"
        name.contains("Литература", true) || name.contains("лит-ра", true) -> "📚"
        name.contains("Ин. яз", true) -> "🌐"
        name.contains("ОБЗР", true) -> "🛡️"
        name.contains("Труд", true) -> "🛠️"
        name.contains("Музыка", true) -> "🎵"
        else -> "📘"
    }

    fun getCurrentStatus(now: LocalDateTime = LocalDateTime.now()): ScheduleStatus {
        val today = now.toLocalDate()
        val time = now.toLocalTime()
        val lessons = getLessonsForDate(today)

        if (lessons.isNotEmpty()) {
            val firstLesson = lessons.first()
            val firstBell = bells.first { it.number == firstLesson.number }
            if (time.isBefore(firstBell.start)) {
                val mins = ChronoUnit.MINUTES.between(time, firstBell.start) + 1
                return ScheduleStatus.BeforeSchool(firstLesson, firstBell, mins, lessons.size)
            }

            for (i in lessons.indices) {
                val lesson = lessons[i]
                val bell = bells.first { it.number == lesson.number }
                val nextLesson = lessons.getOrNull(i + 1)
                val nextBell = nextLesson?.let { nl -> bells.first { it.number == nl.number } }

                if (!time.isBefore(bell.start) && time.isBefore(bell.end)) {
                    val totalSecs = ChronoUnit.SECONDS.between(bell.start, bell.end).coerceAtLeast(1)
                    val passedSecs = ChronoUnit.SECONDS.between(bell.start, time).coerceIn(0, totalSecs)
                    val minsLeft = ChronoUnit.MINUTES.between(time, bell.end) + 1
                    return ScheduleStatus.InClass(
                        current = lesson,
                        bell = bell,
                        minutesLeft = minsLeft,
                        progress = passedSecs.toFloat() / totalSecs.toFloat(),
                        currentIndex = i,
                        totalToday = lessons.size,
                        next = nextLesson,
                        nextBell = nextBell
                    )
                }

                if (nextLesson != null && nextBell != null && !time.isBefore(bell.end) && time.isBefore(nextBell.start)) {
                    val totalSecs = ChronoUnit.SECONDS.between(bell.end, nextBell.start).coerceAtLeast(1)
                    val passedSecs = ChronoUnit.SECONDS.between(bell.end, time).coerceIn(0, totalSecs)
                    val minsLeft = ChronoUnit.MINUTES.between(time, nextBell.start) + 1
                    return ScheduleStatus.Break(
                        minutesLeft = minsLeft,
                        progress = passedSecs.toFloat() / totalSecs.toFloat(),
                        passedCount = i + 1,
                        totalToday = lessons.size,
                        next = nextLesson,
                        nextBell = nextBell
                    )
                }
            }
        }

        var nextDay = today.plusDays(1)
        while (getLessonsForDate(nextDay).isEmpty()) {
            nextDay = nextDay.plusDays(1)
        }
        val nextDayLessons = getLessonsForDate(nextDay)
        val label = if (nextDay == today.plusDays(1)) "Завтра" else "В понедельник"
        return ScheduleStatus.AfterSchool(nextDayLessons.firstOrNull(), label)
    }
}
