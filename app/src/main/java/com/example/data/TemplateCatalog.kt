package com.example.data

object TemplateCatalog {
    val categories = listOf(
        "All", "Reels", "Birthdays", "Travel", "Aesthetic", "Business",
        "Beatsync", "Festival", "Slideshow", "Vlog", "Cinematic", "Minimal"
    )

    private val categoryMeta = mapOf(
        "Reels" to listOf("9:16", "Cyber Neon", "Beat Flash", "Energetic", "neon"),
        "Birthdays" to listOf("9:16", "Golden Hour", "Zoom Pull", "Happy", "portrait"),
        "Travel" to listOf("9:16", "Teal & Amber", "Whip Slide", "Travel", "sunset"),
        "Aesthetic" to listOf("9:16", "Soft Pastel", "Dissolve", "Calm", "portrait"),
        "Business" to listOf("16:9", "Crisp HDR", "Blur Fade", "Professional", "hero"),
        "Beatsync" to listOf("9:16", "Cyber Neon", "Glitch", "Party", "neon"),
        "Festival" to listOf("9:16", "Golden Hour", "Beat Flash", "Energetic", "sunset"),
        "Slideshow" to listOf("1:1", "Vintage 90s", "Dissolve", "Nostalgic", "portrait"),
        "Vlog" to listOf("16:9", "Cinema Warm", "Hard Cut", "Upbeat", "sunset"),
        "Cinematic" to listOf("16:9", "Moody Noir", "Blur Fade", "Emotional", "hero"),
        "Minimal" to listOf("1:1", "Original", "Dissolve", "Calm", "hero")
    )

    private val namePrefixes = mapOf(
        "Reels" to listOf("Viral Drop", "Quick Hook", "Street Pulse", "Pop Reveal", "Zoom Trend", "Fast Cut", "Flash Beat", "Mirror Flip", "Glow Up", "Snap Sync"),
        "Birthdays" to listOf("Golden 21", "Cake Reveal", "Wish Reel", "Confetti Pop", "Memory Cake", "Milestone Glow", "Candlelight", "Cheers Montage", "Party Spark", "Best Year"),
        "Travel" to listOf("Coastal Drift", "Passport Cut", "Sunset Escape", "Aero Vlog", "Island Hop", "Roadtrip Gold", "Mountain Air", "City Postcard", "Wanderlust", "Hidden Gem"),
        "Aesthetic" to listOf("Film Grain", "Morning Latte", "Soft Diary", "Pastel Haze", "Dreamy Bloom", "Vinyl Calm", "Polaroid Note", "Sunbeam Loop", "Cozy Sunday", "Velvet Mist"),
        "Business" to listOf("Launch Deck", "Product Hero", "Founder Story", "KPI Highlight", "Brand Teaser", "Studio Pitch", "Client Win", "Promo Pulse", "Clean Demo", "Summit Recap"),
        "Beatsync" to listOf("128 BPM Hit", "Bass Drop", "Strobe Cut", "Drum Rush", "Neon Stutter", "Club Flash", "Tempo Surge", "Rhythm Snap", "Drop Zone", "Synth Sync"),
        "Festival" to listOf("Diwali Glow", "Holiday Lights", "Summer Fest", "Firework Cut", "Lantern Night", "New Year Pop", "Stage Fever", "Carnival Beat", "Sparkle Night", "Celebration"),
        "Slideshow" to listOf("Scrapbook", "Year Recap", "Couple Story", "Family Album", "Graduation", "Throwback", "Weekend Grid", "Friendship", "Moments", "Timeline Card"),
        "Vlog" to listOf("Day In Life", "GRWM Cut", "Cafe Hop", "Studio Tour", "Mini Doc", "Weekend Edit", "Desk Setup", "Morning Routine", "City Walk", "Behind Scenes"),
        "Cinematic" to listOf("Anamorphic", "Noir Trailer", "Horizon Film", "Slow Burn", "Color Grade", "Director Cut", "Teaser Frame", "Drama Fade", "Night Rain", "Epic Opening"),
        "Minimal" to listOf("Pure Frame", "White Space", "Mono Line", "Swiss Grid", "Subtle Fade", "Quiet Type", "Clean Split", "Editorial", "Zen Loop", "Soft Edge")
    )

    private val thumbCycle = listOf("sunset", "neon", "portrait", "hero")

    /**
     * Generates 110 free, categorized ready-to-use templates across all 11 studio categories.
     */
    val allTemplates: List<StudioTemplate> by lazy {
        val list = mutableListOf<StudioTemplate>()
        var idx = 1
        namePrefixes.forEach { (category, names) ->
            val meta = categoryMeta[category] ?: listOf("9:16", "Cinema Warm", "Dissolve", "Upbeat", "hero")
            names.forEachIndexed { nIdx, title ->
                val ratio = when {
                    nIdx % 5 == 0 -> "16:9"
                    nIdx % 4 == 0 -> "1:1"
                    else -> meta[0]
                }
                val thumb = if (nIdx % 3 == 0) meta[4] else thumbCycle[(idx + nIdx) % thumbCycle.size]
                list.add(
                    StudioTemplate(
                        id = "tpl_${category.lowercase()}_${nIdx + 1}",
                        name = title,
                        category = category,
                        aspectRatio = ratio,
                        durationSeconds = 10 + ((idx * 3) % 25),
                        filterPreset = meta[1],
                        transitionStyle = meta[2],
                        musicMood = meta[3],
                        thumbnailKey = thumb,
                        clipCount = 3 + (nIdx % 6),
                        isCustom = false
                    )
                )
                idx++
            }
        }
        list
    }
}
