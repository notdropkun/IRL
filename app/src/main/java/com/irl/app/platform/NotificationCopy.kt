package com.irl.app.platform

import com.irl.app.data.AwarenessFeedback
import com.irl.app.data.ChaoticIntensity
import com.irl.app.data.NotificationPersonality

internal enum class MessageEvent {
    SCREEN, EXTENDED, APP_USAGE, APP_RETURN, TASK_CREATED, ELAPSED, FOLLOW_UP,
    TASK_COMPLETED, WEEKLY, ACHIEVEMENT,
}

internal data class NotificationValues(
    val totalMinutes: Int? = null,
    val appName: String? = null,
    val appMinutes: Int? = null,
    val taskName: String? = null,
    val weeklyReductionPercent: Int? = null,
    val reclaimedMinutes: Int? = null,
    val xpEarned: Int? = null,
    val observedAppOpenings: Int? = null,
    val taskMinutesRemaining: Int? = null,
    val recentOpenings: Int? = null,
) {
    fun resolve(token: String): String? = when (token) {
        "total" -> totalMinutes?.toString()
        "app" -> appName
        "appMinutes" -> appMinutes?.toString()
        "task" -> taskName
        "reduction" -> weeklyReductionPercent?.toString()
        "reclaimed" -> reclaimedMinutes?.toString()
        "xp" -> xpEarned?.toString()
        "opens" -> observedAppOpenings?.takeIf { it >= 2 }?.toString()
        "remaining" -> taskMinutesRemaining?.toString()
        "visits" -> recentOpenings?.takeIf { it >= 3 }?.toString()
        else -> null
    }
}

internal object NotificationCopy {
    private val placeholder = Regex("\\{\\{([a-zA-Z]+)\\}\\}")

    data class Selection(val text: String, val template: String, val variantKey: String = "")
    data class RadarSelection(val title: String, val body: String, val variantKey: String)

    fun feedbackWeights(entries: List<AwarenessFeedback>): Map<String, Double> =
        entries.groupBy { it.variantKey }
            .mapValues { (_, items) ->
                (items.sumOf { it.helpful }.toDouble() / items.size.coerceAtLeast(1)).coerceIn(-1.0, 1.0)
            }

    fun message(
        event: MessageEvent,
        personality: NotificationPersonality,
        index: Int,
        values: NotificationValues = NotificationValues(),
        recentMessages: Set<String> = emptySet(),
        intensity: ChaoticIntensity = ChaoticIntensity.UNHINGED,
        feedbackWeights: Map<String, Double> = emptyMap(),
    ): String = select(
        event = event,
        personality = personality,
        index = index,
        values = values,
        recentMessages = recentMessages,
        intensity = intensity,
        feedbackWeights = feedbackWeights,
    ).text

    fun select(
        event: MessageEvent,
        personality: NotificationPersonality,
        index: Int,
        values: NotificationValues,
        recentMessages: Set<String> = emptySet(),
        recentTemplates: Set<String> = emptySet(),
        intensity: ChaoticIntensity = ChaoticIntensity.UNHINGED,
        feedbackWeights: Map<String, Double> = emptyMap(),
    ): Selection {
        val templates = contextualChoices(values, personality, intensity) ?: when {
            personality != NotificationPersonality.CHAOTIC -> choices(event, personality)
            intensity == ChaoticIntensity.MILD -> mild.getValue(event)
            intensity == ChaoticIntensity.MENACE -> menace.getValue(event)
            else -> choices(event, personality)
        }
        val first = Math.floorMod(index, templates.size)
        val indexed = templates.indices.map { offset ->
            val slot = (first + offset) % templates.size
            slot to templates[slot]
        }
        val rendered = indexed.mapNotNull { (slot, template) ->
            if (placeholder.findAll(template).any { values.resolve(it.groupValues[1]) == null }) {
                null
            } else {
                Selection(
                    text = placeholder.replace(template) { values.resolve(it.groupValues[1]).orEmpty() },
                    template = template,
                    variantKey = "${event.name}|${personality.name}|$slot",
                )
            }
        }
        val explore = Math.floorMod(index, 5) == 0 || feedbackWeights.isEmpty()
        val ordered = if (explore) {
            rendered
        } else {
            rendered.sortedByDescending { feedbackWeights[it.variantKey] ?: 0.0 }
        }
        return ordered.firstOrNull { it.text !in recentMessages && it.template !in recentTemplates } ?: ordered.first()
    }

    fun selectRadarHint(
        pattern: RadarPattern,
        personality: NotificationPersonality,
        index: Int,
        count: Int,
        minutes: Int,
        appName: String? = null,
        recentMessages: Set<String> = emptySet(),
        feedbackWeights: Map<String, Double> = emptyMap(),
    ): RadarSelection {
        val templates = radarTemplates(pattern, personality)
        val first = Math.floorMod(index, templates.size)
        val options = templates.indices.map { offset ->
            val slot = (first + offset) % templates.size
            val (titleTpl, bodyTpl) = templates[slot]
            val fill: (String) -> String = { raw ->
                raw.replace("{{count}}", count.toString())
                    .replace("{{minutes}}", minutes.toString())
                    .replace("{{app}}", appName ?: "social apps")
            }
            RadarSelection(
                title = fill(titleTpl),
                body = fill(bodyTpl),
                variantKey = "${pattern.name}|${personality.name}|$slot",
            )
        }
        val explore = Math.floorMod(index, 5) == 0 || feedbackWeights.isEmpty()
        val ordered = if (explore) options else options.sortedByDescending { feedbackWeights[it.variantKey] ?: 0.0 }
        return ordered.firstOrNull { it.body !in recentMessages } ?: ordered.first()
    }

    private fun radarTemplates(pattern: RadarPattern, personality: NotificationPersonality): List<Pair<String, String>> =
        when (pattern) {
            RadarPattern.PING_PONG -> when (personality) {
                NotificationPersonality.MINIMAL -> listOf(
                    "App hopping noticed" to "{{count}} switches across social apps in 10 min.",
                    "Frequent switching" to "{{count}} app switches in the last 10 minutes.",
                )
                NotificationPersonality.COZY -> listOf(
                    "Quiet check-in" to "You moved between social apps {{count}} times in 10 minutes. Want to pause for a breath?",
                    "A gentle pause" to "{{count}} quick app switches just passed. Pick one calm task if you are ready.",
                )
                NotificationPersonality.CHAOTIC -> listOf(
                    "Turnstile check-in" to "{{count}} switches between social apps in 10 minutes. Looking for something specific?",
                    "Tab ping-pong" to "That was {{count}} app hops in 10 minutes. You can step out whenever.",
                )
                NotificationPersonality.CASUAL -> listOf(
                    "App hopping" to "You switched between social apps {{count}} times in 10 minutes.",
                    "Quick check-in" to "{{count}} switches in 10 minutes. Ready to set the phone down?",
                )
            }
            RadarPattern.EMPTY_PICKUP -> when (personality) {
                NotificationPersonality.MINIMAL -> listOf(
                    "Quick pickups" to "{{count}} brief unlocks in the past hour.",
                    "Short unlocks" to "{{count}} unlocks under 30 seconds in 60 min.",
                )
                NotificationPersonality.COZY -> listOf(
                    "Restless pocket check" to "That was {{count}} brief pickups in an hour. Take a slow minute if you want.",
                    "Gentle notice" to "You checked the screen {{count}} times in an hour without staying long.",
                )
                NotificationPersonality.CHAOTIC -> listOf(
                    "Ghost check-ins" to "{{count}} brief unlocks in an hour with nothing to show for it.",
                    "Doorbell check" to "You checked the phone {{count}} times this hour just to lock it again.",
                )
                NotificationPersonality.CASUAL -> listOf(
                    "Empty pickups" to "You unlocked your phone {{count}} times briefly in the past hour.",
                    "Check-in" to "{{count}} quick pickups in an hour. Need a 5-minute break from checking?",
                )
            }
            RadarPattern.SCROLL_BOUT -> when (personality) {
                NotificationPersonality.MINIMAL -> listOf(
                    "Scroll bout" to "{{minutes}} min unbroken in {{app}} (bout #{{count}} today).",
                    "Long session" to "{{minutes}} min continuous social scrolling today.",
                )
                NotificationPersonality.COZY -> listOf(
                    "Soft pause" to "You have been in {{app}} for {{minutes}} minutes straight. Stretch your eyes if you can.",
                    "Check-in" to "{{minutes}} unbroken minutes here. Your day is still waiting whenever you step back.",
                )
                NotificationPersonality.CHAOTIC -> listOf(
                    "Deep scroll" to "{{minutes}} unbroken minutes in {{app}} (bout #{{count}} today). Still finding what you came for?",
                    "Time check" to "{{minutes}} straight minutes in {{app}}. The feed has plenty more; your day does not.",
                )
                NotificationPersonality.CASUAL -> listOf(
                    "Scroll bout check-in" to "{{minutes}} unbroken minutes in {{app}} (bout #{{count}} today).",
                    "Take a pause" to "You have spent {{minutes}} minutes straight scrolling {{app}}.",
                )
            }
            RadarPattern.BEDTIME -> when (personality) {
                NotificationPersonality.MINIMAL -> listOf(
                    "Bedtime window" to "{{minutes}} min active during your bedtime hours.",
                    "Late screen time" to "{{minutes}} min recorded past bedtime.",
                )
                NotificationPersonality.COZY -> listOf(
                    "Time to wind down" to "You have been on your phone {{minutes}} minutes into your bedtime hours.",
                    "Evening rest" to "{{minutes}} active minutes during bedtime. Ready to set it aside for the night?",
                )
                NotificationPersonality.CHAOTIC -> listOf(
                    "Past bedtime" to "{{minutes}} active minutes during your bedtime window. Tomorrow will appreciate tonight's pause.",
                    "Late shift" to "Your phone is {{minutes}} minutes into bedtime hours. Wrap up when you can.",
                )
                NotificationPersonality.CASUAL -> listOf(
                    "Bedtime drift" to "You have been active {{minutes}} minutes past your bedtime start.",
                    "Wind down" to "{{minutes}} min recorded during your bedtime window.",
                )
            }
        }

    private fun contextualChoices(v: NotificationValues, tone: NotificationPersonality, intensity: ChaoticIntensity): List<String>? {
        if (v.appName == null) return null
        if (tone == NotificationPersonality.CHAOTIC && (v.appMinutes ?: 0) >= 20) {
            return when {
                (v.recentOpenings ?: 0) >= 5 -> listOf(
                    "{{visits}} visits and {{appMinutes}} minutes in {{app}}. the app has stopped pretending this is casual.",
                    "{{app}} has seen you {{visits}} times in ten minutes and still has {{appMinutes}} minutes. bold business model.",
                )
                (v.recentOpenings ?: 0) >= 3 -> listOf(
                    "{{visits}} trips to {{app}} and {{appMinutes}} minutes today. the feed is excellent at keeping the door open.",
                    "{{app}} got {{appMinutes}} minutes and {{visits}} visits. it seems to have a very good lobby.",
                )
                else -> listOf(
                    "{{app}} has had {{appMinutes}} minutes of your attention. did it at least get to the point?",
                    "{{appMinutes}} minutes in {{app}}. the feed has had a very successful meeting with your thumb.",
                )
            }
        }
        if ((v.recentOpenings ?: 0) < 3) return null
        return when (tone) {
            NotificationPersonality.MINIMAL -> listOf("{{app}} · {{visits}} visits in the past ten minutes.")
            NotificationPersonality.CASUAL -> listOf("Back in {{app}}. That’s {{visits}} visits in ten minutes.")
            NotificationPersonality.COZY -> listOf("A small pattern: {{visits}} visits to {{app}} in ten minutes.")
            NotificationPersonality.CHAOTIC -> when (intensity) {
                ChaoticIntensity.MILD -> listOf("{{app}} again? you just had the goodbye scene.", "{{app}}, visit {{visits}}. familiar place?")
                ChaoticIntensity.UNHINGED -> listOf("{{visits}} visits to {{app}} in ten minutes. at this point the door is a turnstile.", "{{app}} again? roll the opening credits. again.")
                ChaoticIntensity.MENACE -> listOf("{{app}} again? after {{visits}} visits it could give you a parking spot.", "{{visits}} trips to {{app}} in ten minutes. the algorithm didn't even have to text first.")
            }
        }
    }

    private val mild = mapOf(
        MessageEvent.SCREEN to listOf("{{total}} minutes. good time to see what's next.", "the feed can hold your place.",
            "your 'one second' has excellent stamina.", "{{total}} minutes. shall we leave the tab open?"),
        MessageEvent.EXTENDED to listOf("{{total}} minutes so far. intermission?", "your phone can cover its own break.",
            "even the screen might fancy a stretch.", "{{total}} minutes. your next stop is up to you."),
        MessageEvent.APP_USAGE to listOf("{{appMinutes}} minutes in {{app}}. still finding what you wanted?", "a quick check from the sidelines.",
            "{{app}} saved you a seat. no obligation to stay.", "{{appMinutes}} minutes here. anything else on today?"),
        MessageEvent.APP_RETURN to listOf("back to {{app}}. familiar scenery?", "welcome back. still a good time?"),
        MessageEvent.TASK_CREATED to listOf("{{task}} has a spot on the calendar.", "a little room for your own plans."),
        MessageEvent.ELAPSED to listOf("time for {{task}} is up. how'd it go?", "the timer finished its part."),
        MessageEvent.FOLLOW_UP to listOf("{{task}} is still on the list.", "one small check-in from the timer."),
        MessageEvent.TASK_COMPLETED to listOf("{{task}} is done. neat.", "that's one you get to cross off."),
        MessageEvent.WEEKLY to listOf("{{reclaimed}} minutes back. nicely played.", "your weekly numbers are ready."),
        MessageEvent.ACHIEVEMENT to listOf("{{xp}} XP. a little souvenir.", "you earned this one."),
    )

    private val menace = mapOf(
        MessageEvent.SCREEN to listOf("{{total}} minutes. the feed's invoicing you for the privilege of working here.", "the algorithm would love another unpaid shift.",
            "{{total}} minutes. somehow the phone signed itself up as a hobby.", "there's no prize at the bottom. suspiciously, there's also no bottom."),
        MessageEvent.EXTENDED to listOf("{{total}} minutes. the algorithm should be putting you on payroll.", "the feed has mistaken your thumb for a renewable resource.",
            "{{total}} minutes. at this point the end credits owe you a speaking role.", "the feed could at least have made lunch."),
        MessageEvent.APP_USAGE to listOf("{{app}} got {{appMinutes}} minutes. impressive for a tenant paying zero rent.", "the feed looks very pleased with itself.",
            "{{app}} is taking a victory lap with your {{appMinutes}} minutes.", "the app's got a retention chart somewhere with a little party hat on it."),
        MessageEvent.APP_RETURN to listOf("{{app}} kept the door open. almost like that was the business model.", "the sequel nobody had to advertise."),
        MessageEvent.TASK_CREATED to listOf("{{remaining}} minutes left for {{task}}. the feed can book an appointment.", "a task with an actual ending. what a concept."),
        MessageEvent.ELAPSED to listOf("{{task}} got its time. the clock has no further jurisdiction.", "timer fired. only you get a vote on done."),
        MessageEvent.FOLLOW_UP to listOf("{{task}} called dibs earlier.", "the task is still here. the feed will cope."),
        MessageEvent.TASK_COMPLETED to listOf("{{task}}: done. the algorithm wasn't invited.", "the feed lost that round on points."),
        MessageEvent.WEEKLY to listOf("{{reclaimed}} minutes back. the algorithm can file an appeal.", "your week has receipts. the feed has excuses."),
        MessageEvent.ACHIEVEMENT to listOf("{{xp}} XP. the algorithm's least favourite statistic.", "the badge is yours. the feed may sulk."),
    )

    fun choices(event: MessageEvent, personality: NotificationPersonality): List<String> {
        return when (personality) {
            NotificationPersonality.CHAOTIC -> chaotic.getValue(event)
            NotificationPersonality.CASUAL -> casual.getValue(event)
            NotificationPersonality.MINIMAL -> minimal.getValue(event)
            NotificationPersonality.COZY -> cozy.getValue(event)
        }
    }

    private val chaotic = mapOf(
        MessageEvent.SCREEN to listOf(
            "{{total}} minutes. the algorithm better be sending you a payslip.",
            "hey. how long did you mean to be here?",
            "{{total}} minutes in and the phone still hasn't offered to pay rent.",
            "quick check. are we still doing the thing we opened the phone for?",
            "you and this rectangle are getting suspiciously close.",
            "we can put the phone down whenever. that's technically allowed.",
            "{{total}} minutes with the screen on. your thumbs have clocked in.",
            "give the feed a minute to miss you.",
            "the little rectangle won this round. rematch optional.",
            "if this is a break, who's giving the break a break?",
            "okay, check-in. is this still fun or are we just here?",
            "you can bail right here. the phone will survive the breakup.",
        ),
        MessageEvent.EXTENDED to listOf(
            "{{total}} minutes. at this point the algorithm owes you a salary.",
            "okay, was this the plan or did the plan get left on read?",
            "{{total}} minutes with the screen on. we've entered bonus content.",
            "you've been here long enough for the phone to ask for a spare key.",
            "we're gonna need an intermission and a guy selling popcorn.",
            "{{total}} minutes. i would like to see the rectangle's receipts.",
            "the phone is getting very comfortable with this arrangement.",
            "we've reached the part where the credits thank your thumbs.",
            "i say we leave before the algorithm asks us to help it move.",
            "this is a lot of quality time with an object that needs charging.",
            "even the loading spinner takes breaks. just putting that out there.",
            "quick vibe check. would you pick up the phone again if it were already down?",
        ),
        MessageEvent.APP_USAGE to listOf(
            "{{app}} got {{appMinutes}} minutes. did it at least say thank you?",
            "{{app}} has had {{appMinutes}} minutes to make its case. verdict?",
            "{{app}} has been very successfully keeping you company.",
            "you've made {{opens}} visits to {{app}}. they should at least validate parking.",
            "{{appMinutes}} minutes in {{app}}. at what point does it start paying you?",
            "how's the visit going? you're allowed to leave without a goodbye.",
            "{{app}} is looking very relaxed for someone borrowing your time.",
            "{{appMinutes}} minutes here. are we getting what we came for?",
            "this app has the confidence of a friend who never brings snacks.",
            "{{app}} has your attention. what's it doing with it?",
            "look at us, spending minutes like they come with free refills.",
            "hey, are you here on purpose? sincere question, unserious messenger.",
        ),
        MessageEvent.APP_RETURN to listOf(
            "{{app}} again? huge plot twist.",
            "back in {{app}}. you opened that like you had unfinished business.",
            "that's {{opens}} trips to {{app}}. i think we have enough footage.",
            "{{app}} really did get a second audition.",
            "back here after {{appMinutes}} minutes in this app. was the first act good?",
            "{{app}} kept your seat. rude of it to be that confident.",
            "you came back like you left the stove on in here.",
            "oh, we are back back.",
            "another visit? the plot has excellent benefits.",
            "{{opens}} visits to {{app}}. our documentary has footage.",
            "{{app}} called. kidding. it knew you'd be here.",
            "back already. should i pretend to be surprised?",
        ),
        MessageEvent.TASK_CREATED to listOf(
            "{{task}}. small mission, main character treatment.",
            "{{remaining}} min left for {{task}}. the phone can wait in the lobby.",
            "we named the side quest. that's a surprisingly good start.",
            "{{task}} is on the board. nobody tell the feed.",
            "{{remaining}} min for this one. the rectangle will be okay.",
            "okay, we've got a thing to do. plot unlocked.",
            "step one was giving it a name. look at us, organized.",
            "{{task}}. i see the vision.",
            "one task. the phone can have a supporting role.",
            "the task made it out of your head and onto a list. pretty clean move.",
            "this is where i would cue the little mission-start sound.",
            "{{task}} gets a turn. the rectangle has had plenty.",
        ),
        MessageEvent.ELAPSED to listOf(
            "timer's up. did {{task}} get its moment?",
            "okay, time. if you finished, hit done and get your flowers.",
            "the clock clocked out. {{task}} is still on the list.",
            "the timer ran out. the verdict is yours.",
            "your countdown just left the group chat.",
            "how'd that go? mark it done if it's done.",
            "that was the timer, not a judge's gavel.",
            "{{task}} just hit the end of its allotted screen time.",
            "time's up. no need for a dramatic courtroom scene.",
            "the timer can confirm exactly one thing: time passed.",
            "countdown complete. actual task status is your department.",
            "this is the part where you tell the timer how it went.",
        ),
        MessageEvent.FOLLOW_UP to listOf(
            "{{task}} is still waiting btw. very polite about it.",
            "hey, remember {{task}}? consider this its tiny wave.",
            "quick nudge. the task is still where we left it.",
            "{{task}} has declined to do itself. fair, i guess.",
            "the task is still open. pick it up if now works.",
            "your task has the patience of a saint and the typing speed of a rock.",
            "tiny loose end check. is {{task}} still on?",
            "the task would like a word whenever you're free.",
            "{{task}} is available for a second take. you decide.",
            "still there. i checked. that's the whole message.",
            "your task hasn't packed up and moved away. rude commitment.",
            "i'm tapping the sign. the sign says {{task}}.",
        ),
        MessageEvent.TASK_COMPLETED to listOf(
            "you actually finished {{task}}. okay, character development.",
            "done? look at you quietly making the plot move.",
            "{{task}} is done. put that in the trailer.",
            "wait, we got an actual ending? that's rare around here.",
            "you checked it off. the feed doesn't know what to do with that.",
            "{{task}} finished. nobody move, i need to frame this.",
            "task done. go ahead and be a little smug.",
            "look who actually got closure.",
            "one less thing parked in your head. beautiful parking enforcement.",
            "okay, an actual win. i was ready with a tiny air horn.",
            "{{task}} is officially no longer your problem.",
            "you did the thing. extremely inconvenient for my sarcasm.",
        ),
        MessageEvent.WEEKLY to listOf(
            "{{reclaimed}} minutes back this week. the algorithm is checking the contract.",
            "{{reduction}}% less this week. the rectangle got outplayed.",
            "weekly recap's in. your phone is welcome to appeal.",
            "{{reclaimed}} minutes back. that's yours to spend on literally whatever.",
            "the week has receipts. no dramatic reenactment required.",
            "your weekly recap just pulled up with the numbers.",
            "{{reduction}}% down. the feed might need a minute.",
            "the week finally did its paperwork.",
            "weekly numbers are in. the phone declined to comment.",
            "{{reclaimed}} minutes reclaimed. the word reclaimed is doing a lot of work.",
            "recap's ready. yes, somebody actually counted.",
            "your week has entered the chat with receipts.",
        ),
        MessageEvent.ACHIEVEMENT to listOf(
            "{{xp}} xp. the game apparently rewards leaving the game.",
            "new badge. go on, act like you meant to do that.",
            "okay, that one's yours. be a little obnoxious about it.",
            "achievement unlocked. the algorithm was busy looking elsewhere.",
            "{{xp}} xp. i checked. it does say that.",
            "a badge, in this economy?",
            "you got the badge. let it go to your head for a minute.",
            "someone found the win condition. awkward for the rectangle.",
            "new badge. optional victory lap around the kitchen.",
            "achievement unlocked. yes, we're counting that as a win.",
            "okay, that deserves at least a chair spin.",
            "the badge is real. the tiny ceremony in my head is also real.",
        ),
    )

    private val casual = mapOf(
        MessageEvent.SCREEN to listOf("A quick screen-time check-in.", "Here’s where your screen time stands.", "{{total}} minutes recorded so far."),
        MessageEvent.EXTENDED to listOf("You’ve been on your phone a while.", "A pause is here if you want it.", "Check in with how this session feels."),
        MessageEvent.APP_USAGE to listOf("A little check-in for this app.", "Here’s your time in this app.", "{{appMinutes}} minutes in {{app}} so far."),
        MessageEvent.APP_RETURN to listOf("You’re back in this app.", "A quick check-in as you return.", "Welcome back to {{app}}."),
        MessageEvent.TASK_CREATED to listOf("Your task is ready.", "Here’s a little time for your next step.", "{{task}} is on your list."),
        MessageEvent.ELAPSED to listOf("Your timer ended. Finished or need a little longer?", "Time to check in on your task.", "The timer for {{task}} ended."),
        MessageEvent.FOLLOW_UP to listOf("Your task is here when you’re ready.", "A gentle check-in on your task.", "{{task}} is still on your list."),
        MessageEvent.TASK_COMPLETED to listOf("You made time for this.", "One task finished.", "{{task}} is complete."),
        MessageEvent.WEEKLY to listOf("Your weekly recap is ready.", "A moment to notice your progress.", "You reclaimed {{reclaimed}} minutes."),
        MessageEvent.ACHIEVEMENT to listOf("You unlocked a new achievement.", "Take a moment to enjoy this one.", "You earned {{xp}} XP."),
    )

    private val minimal = mapOf(
        MessageEvent.SCREEN to listOf("Screen time update.", "Usage updated.", "{{total}} min recorded."),
        MessageEvent.EXTENDED to listOf("Current session update.", "Active session continues."),
        MessageEvent.APP_USAGE to listOf("App usage update.", "App time recorded.", "{{app}}: {{appMinutes}} min."),
        MessageEvent.APP_RETURN to listOf("App reopened.", "Return to app.", "Returned to {{app}}."),
        MessageEvent.TASK_CREATED to listOf("Task created.", "Task ready."),
        MessageEvent.ELAPSED to listOf("Time elapsed.", "Timer ended."),
        MessageEvent.FOLLOW_UP to listOf("Task follow-up.", "Task still active."),
        MessageEvent.TASK_COMPLETED to listOf("Task completed.", "Marked done."),
        MessageEvent.WEEKLY to listOf("Weekly results available.", "Weekly usage recap.", "Weekly reduction: {{reduction}}%."),
        MessageEvent.ACHIEVEMENT to listOf("Achievement unlocked.", "New badge.", "{{xp}} XP earned."),
    )

    private val cozy = mapOf(
        MessageEvent.SCREEN to listOf("A quiet moment to notice your time.", "A breath between things."),
        MessageEvent.EXTENDED to listOf("Make a little space for yourself.", "You can take a soft pause whenever you like."),
        MessageEvent.APP_USAGE to listOf("A gentle app-time check-in.", "Here’s a little look at your time here."),
        MessageEvent.APP_RETURN to listOf("Back here, at your own pace.", "A small pause as you return."),
        MessageEvent.TASK_CREATED to listOf("A little space for something you chose.", "Your next small step is ready."),
        MessageEvent.ELAPSED to listOf("That’s time. Take more if you need it.", "A moment to see how it went."),
        MessageEvent.FOLLOW_UP to listOf("A soft reminder, at your pace.", "Pick up where you left off whenever you like."),
        MessageEvent.TASK_COMPLETED to listOf("Look what you made time for.", "Give yourself a small moment to enjoy being done."),
        MessageEvent.WEEKLY to listOf("A little reflection for your week.", "A new week, at your pace."),
        MessageEvent.ACHIEVEMENT to listOf("A little something to keep.", "A quiet celebration for you."),
    )
}
