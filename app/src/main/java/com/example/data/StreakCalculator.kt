package com.example.data

object StreakCalculator {

    private val badgeMilestones = listOf(
        Triple(7, "Week Warrior", "7 lagatar raat padhai"),
        Triple(14, "Fortnight Coder", "14 din ka solid consistency"),
        Triple(30, "Monthly Legend", "30 din unbroken raat focus"),
        Triple(60, "Python Master", "60-day challenge conqueror")
    )

    fun compute(
        logs: List<DailyLog>,
        preferences: UserPreferences?
    ): StreakStats {
        val logMap = logs.associateBy { it.dateKey }
        val today = DateUtils.todayKey()
        val yesterday = DateUtils.offsetDayKey(-1)
        val journeyStart = preferences?.journeyStartDate?.takeIf { it.isNotBlank() } ?: today

        val yesterdayLog = logMap[yesterday]
        val hasPastJourney = journeyStart < today
        val autoMissedYesterday = hasPastJourney && (
            yesterdayLog == null || yesterdayLog.minutesStudied < yesterdayLog.targetMinutes
        )
        val penaltyActive = (preferences?.penaltyTestOverride == true) || autoMissedYesterday
        val todayTarget = if (penaltyActive) 240 else 120
        val todayStudied = (logMap[today]?.minutesStudied ?: 0L).toInt()

        // Completed days (studied >= targetMinutes)
        val completedKeys = logs
            .filter { it.minutesStudied >= it.targetMinutes && it.targetMinutes > 0L }
            .map { it.dateKey }
            .toSet()

        // Current streak (count consecutive days ending today or yesterday if today still in progress)
        var currentStreak = 0
        val startOffset = if (completedKeys.contains(today)) 0 else -1
        var cursor = startOffset
        while (true) {
            val key = DateUtils.offsetDayKey(cursor)
            if (completedKeys.contains(key)) {
                currentStreak++
                cursor--
            } else {
                break
            }
        }

        // Longest streak across all logs sorted ascending
        val sortedCompleted = completedKeys.sorted()
        var longest = 0
        var run = 0
        var prevDaysValue: Int? = null
        for (dateKey in sortedCompleted) {
            val relDays = DateUtils.daysUntil(dateKey)
            if (relDays != null && prevDaysValue != null && relDays - prevDaysValue == 1) {
                run++
            } else {
                run = 1
            }
            if (run > longest) longest = run
            prevDaysValue = relDays
        }

        // Weekly chart (last 7 days including today)
        val weekly = (6 downTo 0).map { daysAgo ->
            val key = DateUtils.offsetDayKey(-daysAgo)
            val entry = logMap[key]
            val isToday = daysAgo == 0
            val effectiveTarget = if (isToday) {
                todayTarget
            } else {
                (entry?.targetMinutes ?: 120L).toInt()
            }
            WeeklyBarPoint(
                dateKey = key,
                dayLabel = DateUtils.shortDayLabel(key),
                minutesStudied = (entry?.minutesStudied ?: 0L).toInt(),
                targetMinutes = effectiveTarget,
                penaltyActive = if (isToday) penaltyActive else (entry?.penaltyActive == true),
                isToday = isToday
            )
        }

        val totalMinutes = logs.sumOf { it.minutesStudied }.toInt()
        val totalSessions = logs.sumOf { it.sessionsCount }.toInt()
        val bestStreak = maxOf(currentStreak, longest)

        val badges = badgeMilestones.map { (days, title, subtitle) ->
            BadgeMilestone(
                days = days,
                title = title,
                subtitle = subtitle,
                unlocked = bestStreak >= days,
                progress = (bestStreak.toFloat() / days.toFloat()).coerceIn(0f, 1f)
            )
        }

        return StreakStats(
            currentStreak = currentStreak,
            longestStreak = bestStreak,
            totalMinutes = totalMinutes,
            totalSessions = totalSessions,
            daysCompletedCount = completedKeys.size,
            missedYesterday = penaltyActive,
            todayTargetMinutes = todayTarget,
            todayStudiedMinutes = todayStudied,
            weeklyPoints = weekly,
            badges = badges
        )
    }

    fun buildShareMessage(
        stats: StreakStats,
        topics: List<StudyTopic>
    ): String {
        val pythonTopics = topics.filter { it.categoryId == "python" }
        val pythonDone = pythonTopics.count { it.completed }
        val totalDone = topics.count { it.completed }
        val unlockedBadges = stats.badges.filter { it.unlocked }.joinToString(", ") { "${it.days} Din" }
            .ifBlank { "First badge loading!" }
        val penaltyLine = if (stats.missedYesterday) {
            "4h Catch-up Mode ON (missed day recovery)"
        } else {
            "2h Night Goal (10 PM - 12 AM)"
        }

        return buildString {
            appendLine("RaatCode Study Progress")
            appendLine("------------------------")
            appendLine("Streak: ${stats.currentStreak} din (Best: ${stats.longestStreak} din)")
            appendLine("Aaj ki padhai: ${DateUtils.formatMinutesCompact(stats.todayStudiedMinutes)} / ${DateUtils.formatMinutesCompact(stats.todayTargetMinutes)}")
            appendLine("Mode: $penaltyLine")
            appendLine("Python 60-Day: $pythonDone/${pythonTopics.size} complete")
            appendLine("Total Topics Done: $totalDone/${topics.size}")
            appendLine("Badges: $unlockedBadges")
            appendLine()
            append("Roz raat 10 se 12, coding non-stop!")
        }
    }
}
