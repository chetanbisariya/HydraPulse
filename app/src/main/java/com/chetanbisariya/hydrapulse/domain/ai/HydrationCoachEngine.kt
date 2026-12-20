package com.chetanbisariya.hydrapulse.domain.ai

import com.chetanbisariya.hydrapulse.data.local.CustomContainerEntity
import com.chetanbisariya.hydrapulse.data.local.DailyGoalSnapshotEntity
import com.chetanbisariya.hydrapulse.data.local.WaterLogEntity
import com.chetanbisariya.hydrapulse.domain.calculator.HydrationCalculator
import com.chetanbisariya.hydrapulse.domain.model.BeverageType
import com.chetanbisariya.hydrapulse.domain.model.ClimateZone
import com.chetanbisariya.hydrapulse.domain.model.HydraAiAction
import com.chetanbisariya.hydrapulse.domain.model.HydrationPaceStatus
import com.chetanbisariya.hydrapulse.domain.model.HydrationPacingForecast
import com.chetanbisariya.hydrapulse.domain.model.HydrationPatternInsights
import com.chetanbisariya.hydrapulse.domain.model.ReminderSettings
import com.chetanbisariya.hydrapulse.domain.model.SmartReminderRecommendation
import com.chetanbisariya.hydrapulse.domain.model.UnitSystem
import com.chetanbisariya.hydrapulse.domain.model.UserHydrationProfile
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 100% offline, deterministic on-device Hydration Intelligence Engine.
 * Analyzes Room intake history, circadian wake/sleep windows, beverage efficiency,
 * and physiological modifiers without any network dependency or fabricated sensor data.
 */
object HydrationCoachEngine {

    private val availableIntervals = listOf(30, 45, 60, 90, 120)

    fun buildPacingForecast(
        profile: UserHydrationProfile,
        targetMl: Int,
        todayEffectiveMl: Int,
        todayLogs: List<WaterLogEntity>,
        containers: List<CustomContainerEntity>,
        reminderSettings: ReminderSettings,
        now: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): HydrationPacingForecast {
        val safeTarget = targetMl.coerceAtLeast(HydrationCalculator.MIN_SAFE_GOAL_ML)
        val unitSystem = profile.unitSystem

        val wakeTime = LocalTime.of(
            reminderSettings.wakeHour.coerceIn(0, 23),
            reminderSettings.wakeMinute.coerceIn(0, 59)
        )
        val sleepTime = LocalTime.of(
            reminderSettings.sleepHour.coerceIn(0, 23),
            reminderSettings.sleepMinute.coerceIn(0, 59)
        )

        val wakeDateTime = LocalDateTime.of(now.toLocalDate(), wakeTime)
        var sleepDateTime = LocalDateTime.of(now.toLocalDate(), sleepTime)
        if (!sleepDateTime.isAfter(wakeDateTime)) {
            sleepDateTime = sleepDateTime.plusDays(1)
        }

        val totalWindowMinutes = Duration.between(wakeDateTime, sleepDateTime).toMinutes().coerceAtLeast(60L)
        val elapsedMinutes = Duration.between(wakeDateTime, now).toMinutes()
        val windowFraction = (elapsedMinutes.toDouble() / totalWindowMinutes.toDouble()).coerceIn(0.0, 1.0)
        val expectedMlByNow = (safeTarget * windowFraction).roundToInt()
        val deltaMl = todayEffectiveMl - expectedMlByNow

        val nowEpoch = now.atZone(zoneId).toInstant().toEpochMilli()
        val latestLogEpoch = todayLogs.maxOfOrNull { it.timestampEpochMs }
        val minutesSinceLast = latestLogEpoch?.let { max(0L, (nowEpoch - it) / 60_000L) }

        val projectedEndOfDayMl = if (windowFraction >= 0.08 && todayEffectiveMl > 0) {
            (todayEffectiveMl / windowFraction).roundToInt().coerceAtMost(safeTarget * 2)
        } else {
            todayEffectiveMl
        }

        val remainingMl = max(0, safeTarget - todayEffectiveMl)
        val isBeforeWake = now.isBefore(wakeDateTime)
        val isAfterSleep = !now.isBefore(sleepDateTime)

        val paceStatus = when {
            remainingMl == 0 -> HydrationPaceStatus.GOAL_MET
            isBeforeWake || isAfterSleep -> HydrationPaceStatus.OUTSIDE_ACTIVE_WINDOW
            deltaMl >= 150 -> HydrationPaceStatus.AHEAD
            deltaMl >= -200 -> HydrationPaceStatus.ON_TRACK
            deltaMl >= -500 -> HydrationPaceStatus.SLIGHTLY_BEHIND
            else -> HydrationPaceStatus.CATCH_UP_NEEDED
        }

        // Momentum score (0..100): blends pace alignment + recency + goal progress
        val rawScore = when (paceStatus) {
            HydrationPaceStatus.GOAL_MET -> 100
            HydrationPaceStatus.OUTSIDE_ACTIVE_WINDOW -> {
                if (isBeforeWake) 88 else ((todayEffectiveMl * 100.0) / safeTarget).roundToInt().coerceIn(25, 98)
            }
            else -> {
                val paceRatio = if (expectedMlByNow > 0) {
                    (todayEffectiveMl.toDouble() / expectedMlByNow.toDouble()).coerceIn(0.2, 1.25)
                } else {
                    1.0
                }
                val baseScore = (paceRatio * 80.0).roundToInt()
                val recencyPenalty = when {
                    minutesSinceLast == null && elapsedMinutes > 90 -> 15
                    minutesSinceLast != null && minutesSinceLast > 150 -> 12
                    minutesSinceLast != null && minutesSinceLast > 90 -> 5
                    else -> 0
                }
                (baseScore - recencyPenalty).coerceIn(20, 98)
            }
        }

        val highHeatOrWorkout = profile.dailyExerciseMinutes >= 45 ||
            profile.climateZone == ClimateZone.HOT_HUMID ||
            (profile.useCustomTemperature && profile.ambientTempC >= 30.0)

        val recentCaffeineRatio = computeBeverageRatio(todayLogs, setOf(BeverageType.COFFEE, BeverageType.SODA))
        val recentElectrolyteCount = todayLogs.count { it.beverageType == BeverageType.ELECTROLYTE.name }

        val recommendedBeverage = when {
            remainingMl == 0 -> BeverageType.HERBAL_TEA
            highHeatOrWorkout && recentElectrolyteCount == 0 && remainingMl >= 250 -> BeverageType.ELECTROLYTE
            recentCaffeineRatio >= 0.4 -> BeverageType.WATER
            else -> BeverageType.WATER
        }

        val idealRawDose = when {
            remainingMl == 0 -> 150
            paceStatus == HydrationPaceStatus.CATCH_UP_NEEDED -> min(500, max(250, remainingMl / 3))
            paceStatus == HydrationPaceStatus.SLIGHTLY_BEHIND -> min(350, max(250, remainingMl / 4))
            else -> min(300, max(200, remainingMl / 5))
        }

        val chosenContainer = pickBestContainer(containers, idealRawDose)
        val recVolumeLabel = HydrationCalculator.formatVolume(chosenContainer.volumeMl, unitSystem)

        val (headline, tip) = when (paceStatus) {
            HydrationPaceStatus.GOAL_MET -> {
                "Daily Goal Reached" to "Your hydration reserves are topped up. Sip lightly if thirsty."
            }
            HydrationPaceStatus.OUTSIDE_ACTIVE_WINDOW -> {
                if (isBeforeWake) {
                    "Morning Kickoff Ready" to "Start your day with ${chosenContainer.name} ($recVolumeLabel) after waking to rehydrate overnight fluid loss."
                } else {
                    "Wind-Down Window" to if (remainingMl > 300) {
                        "Take small sips (${HydrationCalculator.formatVolume(min(150, remainingMl), unitSystem)}) instead of chugging before sleep."
                    } else {
                        "Great finish today—keep evening sips light for uninterrupted sleep."
                    }
                }
            }
            HydrationPaceStatus.AHEAD -> {
                val aheadLabel = HydrationCalculator.formatVolume(deltaMl, unitSystem)
                "Ahead by $aheadLabel" to "Steady cadence! Next maintenance sip: ${chosenContainer.name} ($recVolumeLabel)."
            }
            HydrationPaceStatus.ON_TRACK -> {
                val gapText = if (minutesSinceLast != null && minutesSinceLast >= 60) {
                    "It's been ${minutesSinceLast}m since your last drink."
                } else {
                    "Right on schedule for ${HydrationCalculator.formatVolume(safeTarget, unitSystem)}."
                }
                "On Pace ($rawScore/100)" to "$gapText Try ${chosenContainer.name} ($recVolumeLabel) next."
            }
            HydrationPaceStatus.SLIGHTLY_BEHIND -> {
                val behindLabel = HydrationCalculator.formatVolume(abs(deltaMl), unitSystem)
                "$behindLabel Behind Pace" to if (recommendedBeverage == BeverageType.ELECTROLYTE) {
                    "Heat/exercise increases sodium loss—log ${chosenContainer.name} ($recVolumeLabel) of Electrolyte."
                } else {
                    "Drink ${chosenContainer.name} ($recVolumeLabel) now to rejoin your daily curve."
                }
            }
            HydrationPaceStatus.CATCH_UP_NEEDED -> {
                val behindLabel = HydrationCalculator.formatVolume(abs(deltaMl), unitSystem)
                "Catch-Up Recommended (-$behindLabel)" to "Space out ${chosenContainer.name} ($recVolumeLabel) now and another in 45 min for optimal absorption."
            }
        }

        return HydrationPacingForecast(
            momentumScore = rawScore,
            paceStatus = paceStatus,
            expectedMlByNow = expectedMlByNow,
            deltaMl = deltaMl,
            projectedEndOfDayMl = projectedEndOfDayMl,
            minutesSinceLastDrink = minutesSinceLast,
            recommendedDoseMl = chosenContainer.volumeMl,
            recommendedBeverage = recommendedBeverage,
            recommendedContainerName = chosenContainer.name,
            headline = headline,
            coachTip = tip
        )
    }

    fun analyzePatterns(
        last30Logs: List<WaterLogEntity>,
        last30Snapshots: List<DailyGoalSnapshotEntity>,
        reminderSettings: ReminderSettings,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): HydrationPatternInsights {
        val activeSnapshots = last30Snapshots.filter { it.achievedMl > 0 }
        val totalDaysTracked = activeSnapshots.size

        var weekdayTotal = 0
        var weekdayMet = 0
        var weekendTotal = 0
        var weekendMet = 0
        activeSnapshots.forEach { snap ->
            val date = runCatching { LocalDate.parse(snap.localDate) }.getOrNull() ?: return@forEach
            val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            if (isWeekend) {
                weekendTotal++
                if (snap.goalMet) weekendMet++
            } else {
                weekdayTotal++
                if (snap.goalMet) weekdayMet++
            }
        }

        val weekdayRate = if (weekdayTotal > 0) ((weekdayMet * 100.0) / weekdayTotal).roundToInt() else 0
        val weekendRate = if (weekendTotal > 0) ((weekendMet * 100.0) / weekendTotal).roundToInt() else 0

        val bucketCounts = mutableMapOf(
            TimeWindow.MORNING to 0,
            TimeWindow.MIDDAY to 0,
            TimeWindow.AFTERNOON to 0,
            TimeWindow.EVENING to 0
        )

        last30Logs.forEach { log ->
            val hour = Instant.ofEpochMilli(log.timestampEpochMs).atZone(zoneId).hour
            val bucket = when (hour) {
                in 5..10 -> TimeWindow.MORNING
                in 11..14 -> TimeWindow.MIDDAY
                in 15..18 -> TimeWindow.AFTERNOON
                else -> TimeWindow.EVENING
            }
            bucketCounts[bucket] = (bucketCounts[bucket] ?: 0) + log.effectiveMl
        }

        val totalLoggedMl = bucketCounts.values.sum()
        val peakBucket = if (totalLoggedMl > 0) bucketCounts.maxByOrNull { it.value }?.key else null
        val activeBuckets = bucketCounts.filterKeys { bucket ->
            when (bucket) {
                TimeWindow.MORNING -> reminderSettings.wakeHour <= 10
                TimeWindow.MIDDAY -> true
                TimeWindow.AFTERNOON -> true
                TimeWindow.EVENING -> reminderSettings.sleepHour >= 19
            }
        }
        val slumpBucket = if (last30Logs.size >= 4) {
            activeBuckets.minByOrNull { it.value }?.key
        } else {
            null
        }

        val caffeineSharePct = (computeBeverageRatio(
            last30Logs,
            setOf(BeverageType.COFFEE, BeverageType.SODA)
        ) * 100).roundToInt()

        val insights = buildList {
            if (last30Logs.isEmpty()) {
                add("Log a few drinks across the day so HydraAI can map your hydration rhythm and detect slump windows.")
            } else {
                if (peakBucket != null && slumpBucket != null && peakBucket != slumpBucket) {
                    val slumpPct = ((bucketCounts[slumpBucket] ?: 0) * 100.0 / totalLoggedMl.coerceAtLeast(1)).roundToInt()
                    add("Peak hydration happens in the ${peakBucket.label}, while ${slumpBucket.label} accounts for only $slumpPct% of intake.")
                } else if (peakBucket != null) {
                    add("Most of your hydration is concentrated in the ${peakBucket.label}.")
                }

                if (weekdayTotal >= 2 && weekendTotal >= 1 && abs(weekdayRate - weekendRate) >= 20) {
                    if (weekendRate < weekdayRate) {
                        add("Weekend goal rate ($weekendRate%) trails weekdays ($weekdayRate%). Keep a bottle nearby on weekends.")
                    } else {
                        add("Strong weekend routine ($weekendRate% goal rate vs $weekdayRate% on weekdays).")
                    }
                }

                if (caffeineSharePct >= 20) {
                    add("$caffeineSharePct% of your recent drinks are coffee or soda. Pair each cup with ~150 mL plain water to offset lower hydration efficiency.")
                } else if (last30Logs.size >= 3) {
                    add("Great beverage quality: ${100 - caffeineSharePct}% of your intake comes from high-efficiency hydrators.")
                }
            }
        }

        return HydrationPatternInsights(
            totalDaysTracked = totalDaysTracked,
            peakWindowLabel = peakBucket?.label,
            slumpWindowLabel = slumpBucket?.label,
            weekdayGoalRatePct = weekdayRate,
            weekendGoalRatePct = weekendRate,
            caffeineAndSodaSharePct = caffeineSharePct,
            insights = insights
        )
    }

    fun recommendReminderSchedule(
        targetMl: Int,
        containers: List<CustomContainerEntity>,
        reminderSettings: ReminderSettings,
        patterns: HydrationPatternInsights,
        unitSystem: UnitSystem
    ): SmartReminderRecommendation {
        val primaryContainer = containers.firstOrNull { it.volumeMl in 200..400 }
            ?: containers.firstOrNull()
            ?: CustomContainerEntity(name = "Glass", volumeMl = 250, iconKey = "glass", isDefault = true, sortOrder = 0)

        val estimatedRefills = max(3, (targetMl.toDouble() / primaryContainer.volumeMl.coerceAtLeast(100)).roundToInt())

        val wakeTotalMin = reminderSettings.wakeHour * 60 + reminderSettings.wakeMinute
        var sleepTotalMin = reminderSettings.sleepHour * 60 + reminderSettings.sleepMinute
        if (sleepTotalMin <= wakeTotalMin) sleepTotalMin += 24 * 60
        // Leave 45 min wind-down buffer before sleep
        val effectiveWindowMin = (sleepTotalMin - wakeTotalMin - 45).coerceAtLeast(180)

        val idealIntervalRaw = (effectiveWindowMin.toDouble() / estimatedRefills.toDouble()).roundToInt()
        val snappedInterval = availableIntervals.minByOrNull { abs(it - idealIntervalRaw) } ?: 60

        val slotCount = estimatedRefills.coerceIn(4, 10)
        val stepMin = effectiveWindowMin.toDouble() / slotCount.toDouble()
        val customTimes = (0 until slotCount).map { idx ->
            val minuteOfDay = (wakeTotalMin + 15 + (idx * stepMin).roundToInt()) % (24 * 60)
            "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)
        }.distinct().sorted()

        val containerVolText = HydrationCalculator.formatVolume(primaryContainer.volumeMl, unitSystem)
        val slumpSuffix = patterns.slumpWindowLabel?.let {
            " Extra focus recommended during your $it slump."
        } ?: ""

        val rationale = "For ${HydrationCalculator.formatVolume(targetMl, unitSystem)} using ${primaryContainer.name} ($containerVolText), ~$estimatedRefills refills spaced every $snappedInterval min finish 45 min before sleep.$slumpSuffix"

        return SmartReminderRecommendation(
            recommendedIntervalMinutes = snappedInterval,
            recommendedCustomTimes = customTimes,
            estimatedRefillsPerDay = estimatedRefills,
            rationale = rationale
        )
    }

    fun respondToQuery(
        query: String,
        profile: UserHydrationProfile,
        targetMl: Int,
        todayEffectiveMl: Int,
        todayLogs: List<WaterLogEntity>,
        containers: List<CustomContainerEntity>,
        reminderSettings: ReminderSettings,
        forecast: HydrationPacingForecast,
        patterns: HydrationPatternInsights,
        smartReminder: SmartReminderRecommendation,
        now: LocalDateTime = LocalDateTime.now()
    ): Pair<String, HydraAiAction?> {
        val normalized = query.trim().lowercase()
        val unitSystem = profile.unitSystem

        // 1. Check natural-language drink logging intent first
        val parsedLog = parseNaturalDrinkCommand(normalized, containers, unitSystem)
        if (parsedLog != null) {
            val (rawMl, bev, containerName) = parsedLog
            val effective = HydrationCalculator.effectiveHydrationMl(rawMl, bev)
            val volLabel = HydrationCalculator.formatVolume(rawMl, unitSystem)
            val effLabel = HydrationCalculator.formatVolume(effective, unitSystem)
            return "Ready to log $volLabel of ${bev.displayName()} ($effLabel effective hydration)." to
                HydraAiAction.LogDrink(
                    rawMl = rawMl,
                    beverageType = bev,
                    containerName = containerName,
                    label = "Log $containerName ($volLabel) • ${bev.displayName()}"
                )
        }

        // 2. Workout / running / gym / heat query
        if (containsAny(normalized, "workout", "run", "ran", "gym", "exercise", "sweat", "cardio", "cycle", "sport", "heat", "hot")) {
            val mins = Regex("(\\d{1,3})\\s*(min|minute|minutes|hr|hour|hours)")
                .find(normalized)
                ?.let { match ->
                    val n = match.groupValues[1].toIntOrNull() ?: 30
                    if (match.groupValues[2].startsWith("h")) n * 60 else n
                }?.coerceIn(10, 240) ?: 45

            val extraMl = ((mins / 30.0) * 400.0).roundToInt()
            val doseMl = extraMl.coerceIn(250, 750)
            val bev = if (mins >= 45 || normalized.contains("hot") || normalized.contains("sweat")) {
                BeverageType.ELECTROLYTE
            } else {
                BeverageType.WATER
            }
            val container = pickBestContainer(containers, doseMl)
            val extraLabel = HydrationCalculator.formatVolume(extraMl, unitSystem)
            val doseLabel = HydrationCalculator.formatVolume(container.volumeMl, unitSystem)

            return "A ~$mins-min session increases fluid loss by about $extraLabel. " +
                (if (bev == BeverageType.ELECTROLYTE) "Because longer/hotter sessions deplete sodium, replenish with ${bev.displayName()}."
                else "Rehydrate steadily over the next 30–45 minutes.") to
                HydraAiAction.LogDrink(
                    rawMl = container.volumeMl,
                    beverageType = bev,
                    containerName = container.name,
                    label = "Log ${container.name} ($doseLabel) • ${bev.displayName()}"
                )
        }

        // 3. Coffee / caffeine / tea / soda balance
        if (containsAny(normalized, "coffee", "caffeine", "espresso", "latte", "soda", "cola")) {
            val container = pickBestContainer(containers, 250)
            val doseLabel = HydrationCalculator.formatVolume(container.volumeMl, unitSystem)
            return "Coffee (80% efficiency) and soda (75% efficiency) count toward fluids, but pairing each cup with $doseLabel of plain water keeps cellular hydration balanced and prevents afternoon dips." to
                HydraAiAction.LogDrink(
                    rawMl = container.volumeMl,
                    beverageType = BeverageType.WATER,
                    containerName = container.name,
                    label = "Pair with ${container.name} ($doseLabel Water)"
                )
        }

        // 4. Symptoms (tired, fatigue, headache, dry mouth, dizzy, thirsty)
        if (containsAny(normalized, "headache", "tired", "fatigue", "dizzy", "dry", "cramp", "thirst", "symptom", "dehydrat")) {
            val container = pickBestContainer(containers, 350)
            val doseLabel = HydrationCalculator.formatVolume(container.volumeMl, unitSystem)
            val bev = if (normalized.contains("cramp") || normalized.contains("dizzy")) {
                BeverageType.ELECTROLYTE
            } else {
                BeverageType.WATER
            }
            return "Mild dehydration often shows up as fatigue, dry lips, or a dull headache. Sip $doseLabel of ${bev.displayName()} over 10–15 minutes rather than gulping. (General wellness guidance only—seek medical care for severe dizziness or persistent symptoms.)" to
                HydraAiAction.LogDrink(
                    rawMl = container.volumeMl,
                    beverageType = bev,
                    containerName = container.name,
                    label = "Sip ${container.name} ($doseLabel) • ${bev.displayName()}"
                )
        }

        // 5. Before bed / sleep timing check
        if (containsAny(normalized, "bed", "sleep", "night", "evening")) {
            val sleepTime = LocalTime.of(reminderSettings.sleepHour.coerceIn(0, 23), reminderSettings.sleepMinute.coerceIn(0, 59))
            var sleepDt = LocalDateTime.of(now.toLocalDate(), sleepTime)
            if (sleepDt.isBefore(now)) sleepDt = sleepDt.plusDays(1)
            val minsToSleep = Duration.between(now, sleepDt).toMinutes()
            val remainingMl = max(0, targetMl - todayEffectiveMl)
            val safePreSleepMl = min(remainingMl, 200).coerceAtLeast(100)
            val safeLabel = HydrationCalculator.formatVolume(safePreSleepMl, unitSystem)

            return if (remainingMl == 0) {
                "You've already met your daily goal! Keep late-evening sips small before ${"%02d:%02d".format(sleepTime.hour, sleepTime.minute)} to protect deep sleep." to null
            } else if (minsToSleep <= 90) {
                "Sleep is ~${minsToSleep}m away with ${HydrationCalculator.formatVolume(remainingMl, unitSystem)} remaining. Take a light $safeLabel sip now and save the rest for tomorrow morning so your sleep isn't interrupted." to
                    HydraAiAction.LogDrink(
                        rawMl = safePreSleepMl,
                        beverageType = BeverageType.HERBAL_TEA,
                        containerName = "Evening Sip",
                        label = "Log $safeLabel Herbal Tea"
                    )
            } else {
                val hoursLeft = (minsToSleep / 60.0).coerceAtLeast(1.0)
                val perHour = (remainingMl / hoursLeft).roundToInt()
                "You have ~${minsToSleep / 60}h ${minsToSleep % 60}m before bedtime. Pace ~${HydrationCalculator.formatVolume(perHour, unitSystem)}/hour and taper down 45 min before sleep." to
                    HydraAiAction.LogDrink(
                        rawMl = forecast.recommendedDoseMl,
                        beverageType = BeverageType.WATER,
                        containerName = forecast.recommendedContainerName,
                        label = "Log ${forecast.recommendedContainerName} (${HydrationCalculator.formatVolume(forecast.recommendedDoseMl, unitSystem)})"
                    )
            }
        }

        // 6. Reminder cadence / schedule optimization
        if (containsAny(normalized, "remind", "schedule", "interval", "alarm", "notify", "notification")) {
            return smartReminder.rationale to HydraAiAction.ApplySmartInterval(
                intervalMinutes = smartReminder.recommendedIntervalMinutes,
                label = "Apply ${smartReminder.recommendedIntervalMinutes}-min Smart Interval"
            )
        }

        // 7. 30-day habits / history / pattern analysis
        if (containsAny(normalized, "habit", "pattern", "history", "30", "trend", "slump", "insight", "week")) {
            val summary = if (patterns.insights.isEmpty()) {
                "Keep logging for a few days so HydraAI can analyze your time-of-day peaks and weekday vs weekend consistency."
            } else {
                patterns.insights.joinToString(" ")
            }
            return summary to null
        }

        // 8. Default / pace check / "what should I drink next?"
        val remainingMl = max(0, targetMl - todayEffectiveMl)
        val recLabel = HydrationCalculator.formatVolume(forecast.recommendedDoseMl, unitSystem)
        val achievedLabel = HydrationCalculator.formatVolume(todayEffectiveMl, unitSystem)
        val targetLabel = HydrationCalculator.formatVolume(targetMl, unitSystem)
        val expectedLabel = HydrationCalculator.formatVolume(forecast.expectedMlByNow, unitSystem)
        val drinksCountText = if (todayLogs.size == 1) "1 drink" else "${todayLogs.size} drinks"

        val reply = if (remainingMl == 0) {
            "You're at $achievedLabel / $targetLabel across $drinksCountText — goal complete! Your Hydration Momentum is ${forecast.momentumScore}/100."
        } else {
            "Momentum ${forecast.momentumScore}/100 ($drinksCountText logged): You're at $achievedLabel vs $expectedLabel expected right now (${HydrationCalculator.formatVolume(remainingMl, unitSystem)} left to hit $targetLabel). ${forecast.coachTip}"
        }

        val action = if (remainingMl > 0) {
            HydraAiAction.LogDrink(
                rawMl = forecast.recommendedDoseMl,
                beverageType = forecast.recommendedBeverage,
                containerName = forecast.recommendedContainerName,
                label = "Log ${forecast.recommendedContainerName} ($recLabel) • ${forecast.recommendedBeverage.displayName()}"
            )
        } else {
            null
        }
        return reply to action
    }

    internal fun parseNaturalDrinkCommand(
        normalizedQuery: String,
        containers: List<CustomContainerEntity>,
        unitSystem: UnitSystem
    ): Triple<Int, BeverageType, String>? {
        if (normalizedQuery.contains("?") ||
            containsAny(normalizedQuery, "balance", "should", "offset", "how", "why", "help", "what", "when", "advice", "tip")
        ) {
            return null
        }

        val hasExplicitCommandVerb = containsAny(normalizedQuery, "log", "add", "drank", "record", "sip")
        val hasConversationalVerb = containsAny(normalizedQuery, "had", "drink")
        if (!hasExplicitCommandVerb && !hasConversationalVerb) return null

        val bev = when {
            normalizedQuery.contains("electrolyte") || normalizedQuery.contains("isotonic") || normalizedQuery.contains("ors") -> BeverageType.ELECTROLYTE
            normalizedQuery.contains("herbal") || normalizedQuery.contains("chamomile") || normalizedQuery.contains("peppermint") -> BeverageType.HERBAL_TEA
            normalizedQuery.contains("milk") -> BeverageType.MILK
            normalizedQuery.contains("tea") || normalizedQuery.contains("chai") || normalizedQuery.contains("matcha") -> BeverageType.TEA
            normalizedQuery.contains("juice") -> BeverageType.JUICE
            normalizedQuery.contains("coffee") || normalizedQuery.contains("espresso") || normalizedQuery.contains("latte") -> BeverageType.COFFEE
            normalizedQuery.contains("soda") || normalizedQuery.contains("cola") -> BeverageType.SODA
            else -> BeverageType.WATER
        }

        val volumeMatch = Regex("(\\d+(?:\\.\\d+)?)\\s*(ml|mL|oz|fl\\s*oz|l|liter|litre)s?\\b", RegexOption.IGNORE_CASE)
            .find(normalizedQuery)

        if (volumeMatch != null) {
            val number = volumeMatch.groupValues[1].toDoubleOrNull() ?: return null
            val unit = volumeMatch.groupValues[2].lowercase().replace(" ", "")
            val rawMl = when {
                unit == "oz" || unit == "floz" -> HydrationCalculator.flOzToMl(number)
                unit == "l" || unit.startsWith("liter") || unit.startsWith("litre") -> (number * 1000.0).roundToInt()
                else -> number.roundToInt()
            }.coerceIn(25, 2500)
            return Triple(rawMl, bev, "HydraAI")
        }

        // Check if user referenced one of their saved container names (e.g. "log a bottle", "drank glass")
        val matchedContainer = containers.firstOrNull { normalizedQuery.contains(it.name.lowercase()) }
        if (matchedContainer != null) {
            return Triple(matchedContainer.volumeMl, bev, matchedContainer.name)
        }

        // If explicit command verb + specific beverage without number, use sensible default (250 mL or 8 oz)
        if (hasExplicitCommandVerb && containsAny(normalizedQuery, "water", "tea", "coffee", "milk", "juice", "soda", "electrolyte")) {
            val defaultMl = if (unitSystem == UnitSystem.IMPERIAL) HydrationCalculator.flOzToMl(8.0) else 250
            return Triple(defaultMl, bev, "HydraAI")
        }
        return null
    }

    private fun pickBestContainer(
        containers: List<CustomContainerEntity>,
        targetDoseMl: Int
    ): CustomContainerEntity {
        return containers.minByOrNull { abs(it.volumeMl - targetDoseMl) }
            ?: CustomContainerEntity(
                name = "Glass",
                volumeMl = targetDoseMl.coerceIn(100, 750),
                iconKey = "glass",
                isDefault = true,
                sortOrder = 0
            )
    }

    private fun computeBeverageRatio(
        logs: List<WaterLogEntity>,
        targets: Set<BeverageType>
    ): Double {
        if (logs.isEmpty()) return 0.0
        val matching = logs.count { log ->
            runCatching { BeverageType.valueOf(log.beverageType) }.getOrNull() in targets
        }
        return matching.toDouble() / logs.size.toDouble()
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }

    private fun BeverageType.displayName(): String = when (this) {
        BeverageType.WATER -> "Water"
        BeverageType.ELECTROLYTE -> "Electrolyte"
        BeverageType.MILK -> "Milk"
        BeverageType.HERBAL_TEA -> "Herbal Tea"
        BeverageType.TEA -> "Tea"
        BeverageType.JUICE -> "Juice"
        BeverageType.COFFEE -> "Coffee"
        BeverageType.SODA -> "Soda"
    }

    private enum class TimeWindow(val label: String) {
        MORNING("Morning (05:00–11:00)"),
        MIDDAY("Midday (11:00–15:00)"),
        AFTERNOON("Afternoon (15:00–19:00)"),
        EVENING("Evening (19:00+)")
    }
}
