package com.irl.app.data

enum class RioCosmetic(
    val id: String,
    val title: String,
    val description: String,
    val requirementLabel: String,
) {
    CLASSIC(
        id = "classic",
        title = "Classic Rio",
        description = "Brushed pearl casing with cool mint visor glow.",
        requirementLabel = "Included from the start",
    ),
    SAGE_VISOR(
        id = "sage_visor",
        title = "Sage Visor",
        description = "Soft botanical sage visor glow with olive alloy trim.",
        requirementLabel = "Complete 1 offline task",
    ),
    DESK_LAMP(
        id = "desk_lamp",
        title = "Desk Lamp",
        description = "Warm amber antenna beacon and soft lamp glow.",
        requirementLabel = "Trigger a physical anchor",
    ),
    STARLIGHT_VISOR(
        id = "starlight_visor",
        title = "Starlight Visor",
        description = "Deep sapphire visor glass with starlight glints.",
        requirementLabel = "Finish 1 comparable week",
    ),
    LEGEND_HALO(
        id = "legend_halo",
        title = "Legend Halo",
        description = "Luminous silver halo hovering above Rio's visor.",
        requirementLabel = "Reach Silver rank or 5 rank points",
    );

    companion object {
        fun fromId(id: String?): RioCosmetic =
            entries.firstOrNull { it.id == id?.trim()?.lowercase() } ?: CLASSIC
    }
}

object RioMilestones {
    fun resolveUnlocked(
        existing: Set<String>,
        completedTasks: Int,
        anchorTriggers: Int,
        completeWeeks: Int,
        rankPoints: Int,
    ): Set<String> = buildSet {
        existing.forEach { id ->
            val known = RioCosmetic.fromId(id)
            if (known != RioCosmetic.CLASSIC || id == RioCosmetic.CLASSIC.id) add(known.id)
        }
        add(RioCosmetic.CLASSIC.id)
        if (completedTasks >= 1) add(RioCosmetic.SAGE_VISOR.id)
        if (anchorTriggers >= 1) add(RioCosmetic.DESK_LAMP.id)
        if (completeWeeks >= 1) add(RioCosmetic.STARLIGHT_VISOR.id)
        if (rankPoints >= 5) add(RioCosmetic.LEGEND_HALO.id)
    }

    fun isUnlocked(id: String, unlockedMilestones: Set<String>): Boolean {
        val normalized = RioCosmetic.fromId(id)
        return normalized == RioCosmetic.CLASSIC || normalized.id in unlockedMilestones
    }

    fun newlyUnlocked(previous: Set<String>, current: Set<String>): List<RioCosmetic> =
        RioCosmetic.entries.filter { it != RioCosmetic.CLASSIC && it.id in current && it.id !in previous }
}
