package com.example.data

import com.example.R

/**
 * Original bundled sample catalog and licensed Blender Foundation open-movie streams
 * hosted on Google's official sample media bucket.
 */
object SampleCatalog {

    const val ADMIN_EMAIL = "adityajadhav37545@gmail.com"

    // Open-licensed / authorized demo streaming sources (HTTPS MP4)
    private const val STREAM_SINTEL =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4"
    private const val STREAM_TEARS =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4"
    private const val STREAM_BUNNY =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4"
    private const val STREAM_ELEPHANTS =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4"
    private const val STREAM_BLAZES =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4"
    private const val STREAM_ESCAPES =
        "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4"

    fun drawableForKey(key: String): Int = when (key) {
        "hero_overdrive" -> R.drawable.img_hero_overdrive_1798187126914
        "anime_ronin" -> R.drawable.img_anime_ronin_1798187131154
        "anime_astral" -> R.drawable.img_anime_astral_1798187128996
        "anime_shibuya" -> R.drawable.img_anime_shibuya_1798187129344
        else -> R.drawable.img_hero_overdrive_1798187126914
    }

    val categories: List<AnimeCategory> = listOf(
        AnimeCategory(id = "cat_action", name = "Action", description = "High-octane battles, blades, and relentless momentum.", accentHex = "#FF6A00", sortOrder = 1),
        AnimeCategory(id = "cat_adventure", name = "Adventure", description = "Sweeping journeys across uncharted realms.", accentHex = "#F59E0B", sortOrder = 2),
        AnimeCategory(id = "cat_romance", name = "Romance", description = "Heartfelt bonds under city lights and cherry blossoms.", accentHex = "#FB7185", sortOrder = 3),
        AnimeCategory(id = "cat_comedy", name = "Comedy", description = "Sharp wit, chaos, and feel-good laughs.", accentHex = "#FBBF24", sortOrder = 4),
        AnimeCategory(id = "cat_fantasy", name = "Fantasy", description = "Arcane orders, floating citadels, and mythic lore.", accentHex = "#8B5CF6", sortOrder = 5),
        AnimeCategory(id = "cat_isekai", name = "Isekai", description = "Reborn and summoned into vibrant parallel worlds.", accentHex = "#A78BFA", sortOrder = 6),
        AnimeCategory(id = "cat_horror", name = "Horror", description = "Shadows, folklore curses, and midnight dread.", accentHex = "#EF4444", sortOrder = 7),
        AnimeCategory(id = "cat_thriller", name = "Thriller", description = "Mind games, betrayals, and razor-thin stakes.", accentHex = "#EC4899", sortOrder = 8),
        AnimeCategory(id = "cat_mystery", name = "Mystery", description = "Unravel ciphers, vanished memories, and hidden truths.", accentHex = "#38BDF8", sortOrder = 9),
        AnimeCategory(id = "cat_sports", name = "Sports", description = "Grit, teamwork, and championship fire.", accentHex = "#34D399", sortOrder = 10),
        AnimeCategory(id = "cat_scifi", name = "Sci-Fi", description = "Neon megacities, time loops, and synthetic souls.", accentHex = "#22D3EE", sortOrder = 11),
        AnimeCategory(id = "cat_slice", name = "Slice of Life", description = "Warm everyday moments, cafés, and quiet dreams.", accentHex = "#FDBA74", sortOrder = 12)
    )

    val animeList: List<AnimeSeries> = listOf(
        AnimeSeries(
            id = "chrono_blade_overdrive",
            titleEn = "Chrono Blade: Overdrive",
            titleJp = "クロノブレード：オーバードライブ",
            synopsis = "In rain-soaked Neo-Shinjuku, rogue time-courier Ren Kurogane uncovers a stolen plasma katana capable of rewriting a single second of causality. Hunted by corporate syndicates and clockwork assassins, he races to stop the Zero Hour cascade before the skyline fractures forever.",
            genres = listOf("Action", "Sci-Fi", "Thriller"),
            characters = listOf("Ren Kurogane", "Sora Tachibana", "Vex Arisaka", "Mina Hoshino"),
            releaseYear = 2026L,
            totalEpisodes = 12L,
            seasonsCount = 2L,
            rating = 9.4,
            studio = "Studio Kinetik",
            status = "Airing",
            posterKey = "hero_overdrive",
            bannerKey = "hero_overdrive",
            featured = true,
            trendingRank = 1L,
            popularityScore = 9920L,
            watchCount = 418500L
        ),
        AnimeSeries(
            id = "ashen_ronin",
            titleEn = "Ashen Ronin",
            titleJp = "灰燼の浪人",
            synopsis = "Bound by an ember-forged scarf that burns whenever demons draw near, disgraced swordsman Daichi wanders shattered mountain shrines to recover seven stolen bells before the eclipse awakens the Crimson Shogun.",
            genres = listOf("Action", "Fantasy", "Horror"),
            characters = listOf("Daichi Mori", "Kaguya Sen", "General Akuma", "Taro Fujii"),
            releaseYear = 2025L,
            totalEpisodes = 24L,
            seasonsCount = 1L,
            rating = 9.2,
            studio = "Inkframe Pictures",
            status = "Completed",
            posterKey = "anime_ronin",
            bannerKey = "anime_ronin",
            featured = true,
            trendingRank = 2L,
            popularityScore = 9640L,
            watchCount = 382900L
        ),
        AnimeSeries(
            id = "astral_chronicle",
            titleEn = "Astral Chronicle",
            titleJp = "星界クロニクル",
            synopsis = "Pulled through a fractured planetarium lens, apprentice cartographer Lyra lands on a boundless archipelago of sky-islands tethered by golden gravity rings. With an exiled airship crew, she charts the legendary Tenth Horizon.",
            genres = listOf("Isekai", "Adventure", "Fantasy"),
            characters = listOf("Lyra Amano", "Captain Orin", "Nia Vael", "Zephyr"),
            releaseYear = 2026L,
            totalEpisodes = 16L,
            seasonsCount = 1L,
            rating = 8.9,
            studio = "Solstice Works",
            status = "Airing",
            posterKey = "anime_astral",
            bannerKey = "anime_astral",
            featured = true,
            trendingRank = 3L,
            popularityScore = 9210L,
            watchCount = 294300L
        ),
        AnimeSeries(
            id = "echoes_at_shibuya",
            titleEn = "Echoes at Shibuya",
            titleJp = "渋谷の残響",
            synopsis = "Every time spring rain hits the scramble crossing at 18:14, two strangers hear the same vanished radio melody—and swap one fleeting memory from tomorrow. A luminous tale of longing, timing, and unspoken promises.",
            genres = listOf("Romance", "Slice of Life", "Mystery"),
            characters = listOf("Hana Sakurai", "Haruto Sato", "Mei Suzuki", "Kenji Takahashi"),
            releaseYear = 2025L,
            totalEpisodes = 12L,
            seasonsCount = 1L,
            rating = 9.1,
            studio = "Twilight Atelier",
            status = "Completed",
            posterKey = "anime_shibuya",
            bannerKey = "anime_shibuya",
            featured = false,
            trendingRank = 4L,
            popularityScore = 8890L,
            watchCount = 264100L
        ),
        AnimeSeries(
            id = "volt_sprinters",
            titleEn = "Volt Sprinters",
            titleJp = "ボルト・スプリンターズ",
            synopsis = "An underdog night-relay track club from Yokohama challenges national champions using radical bio-rhythm training and electric camaraderie under the stadium floodlights.",
            genres = listOf("Sports", "Comedy", "Slice of Life"),
            characters = listOf("Kaito Endo", "Riku Nakamura", "Yui Watanabe"),
            releaseYear = 2026L,
            totalEpisodes = 13L,
            seasonsCount = 1L,
            rating = 8.6,
            studio = "Momentum Lab",
            status = "Airing",
            posterKey = "hero_overdrive",
            bannerKey = "hero_overdrive",
            featured = false,
            trendingRank = 5L,
            popularityScore = 8100L,
            watchCount = 178200L
        ),
        AnimeSeries(
            id = "glass_labyrinth",
            titleEn = "Glass Labyrinth",
            titleJp = "硝子の迷宮",
            synopsis = "When a locked-room broadcast exposes seven unsolved cases across Tokyo, a sleepless archivist and a skeptical detective follow cryptic paper cranes left in rainy alleyways.",
            genres = listOf("Mystery", "Thriller", "Horror"),
            characters = listOf("Aoi Kurosawa", "Shinji Takeda", "Noa"),
            releaseYear = 2024L,
            totalEpisodes = 12L,
            seasonsCount = 2L,
            rating = 8.8,
            studio = "Monolith Studio",
            status = "Completed",
            posterKey = "anime_shibuya",
            bannerKey = "anime_shibuya",
            featured = false,
            trendingRank = 6L,
            popularityScore = 7950L,
            watchCount = 165400L
        ),
        AnimeSeries(
            id = "guild_of_misfits",
            titleEn = "Guild of Misfits",
            titleJp = "はぐれギルド記",
            synopsis = "Reincarnated as a zero-combat tavern baker in a world obsessed with dragon-slayers, Souta accidentally builds the kingdom's strongest party solely by serving midnight ramen and terrible puns.",
            genres = listOf("Comedy", "Isekai", "Fantasy"),
            characters = listOf("Souta Hayashi", "Pip", "Lady Freya"),
            releaseYear = 2025L,
            totalEpisodes = 24L,
            seasonsCount = 1L,
            rating = 8.5,
            studio = "Sunnyvale Anime",
            status = "Completed",
            posterKey = "anime_astral",
            bannerKey = "anime_astral",
            featured = false,
            trendingRank = 7L,
            popularityScore = 7680L,
            watchCount = 152000L
        ),
        AnimeSeries(
            id = "crimson_horizon",
            titleEn = "Crimson Horizon",
            titleJp = "紅のホライゾン",
            synopsis = "Long-range rail-pilots traverse an endless twilight wasteland haunted by colossi forged from old-world satellites. Next season premieres this winter.",
            genres = listOf("Action", "Sci-Fi", "Adventure"),
            characters = listOf("Jiro Kazama", "Emi Vance", "Commander Ray"),
            releaseYear = 2027L,
            totalEpisodes = 12L,
            seasonsCount = 1L,
            rating = 9.0,
            studio = "Studio Kinetik",
            status = "Upcoming",
            posterKey = "anime_ronin",
            bannerKey = "hero_overdrive",
            featured = false,
            trendingRank = 8L,
            popularityScore = 8420L,
            watchCount = 91000L
        ),
        AnimeSeries(
            id = "midnight_lanterns",
            titleEn = "Midnight Lanterns",
            titleJp = "真夜中の提灯",
            synopsis = "A wandering apothecary opens her wooden stall only after the final train departs, trading cures for regrets inside a haunted mountain town.",
            genres = listOf("Horror", "Mystery", "Fantasy"),
            characters = listOf("Suzu", "Kuro", "Elder Jin"),
            releaseYear = 2027L,
            totalEpisodes = 10L,
            seasonsCount = 1L,
            rating = 8.7,
            studio = "Inkframe Pictures",
            status = "Upcoming",
            posterKey = "anime_ronin",
            bannerKey = "anime_ronin",
            featured = false,
            trendingRank = 9L,
            popularityScore = 7310L,
            watchCount = 64000L
        ),
        AnimeSeries(
            id = "starlight_bakery",
            titleEn = "Starlight Bakery",
            titleJp = "星あかりベーカリー",
            synopsis = "Beneath a quiet skybridge in Kyoto, four friends juggle night-school exams, flaky croissants, and unexpected first crushes while keeping their rooftop café alive.",
            genres = listOf("Slice of Life", "Romance", "Comedy"),
            characters = listOf("Koharu", "Toma", "Rina", "Daiki"),
            releaseYear = 2024L,
            totalEpisodes = 12L,
            seasonsCount = 1L,
            rating = 8.4,
            studio = "Twilight Atelier",
            status = "Completed",
            posterKey = "anime_shibuya",
            bannerKey = "anime_shibuya",
            featured = false,
            trendingRank = 10L,
            popularityScore = 6990L,
            watchCount = 112000L
        ),
        AnimeSeries(
            id = "apex_rally_zero",
            titleEn = "Apex Rally Zero",
            titleJp = "エイペックス・ラリー・ゼロ",
            synopsis = "Mountain drift prodigies battle through fog-drenched switchbacks in custom hybrid coupes where a tenth of a second separates glory from the guardrail.",
            genres = listOf("Sports", "Action", "Thriller"),
            characters = listOf("Akira Shin", "Lena Novak", "Takumi Ono"),
            releaseYear = 2026L,
            totalEpisodes = 12L,
            seasonsCount = 1L,
            rating = 8.9,
            studio = "Momentum Lab",
            status = "Airing",
            posterKey = "hero_overdrive",
            bannerKey = "hero_overdrive",
            featured = false,
            trendingRank = 11L,
            popularityScore = 8250L,
            watchCount = 198400L
        ),
        AnimeSeries(
            id = "cloudbound_alchemist",
            titleEn = "Cloudbound Alchemist",
            titleJp = "雲海の錬金術師",
            synopsis = "Banished from the royal spire, young tinkerer Milo rescues a dormant weather-golem and sets sail across the endless cloud sea to restore the fallen sky kingdoms.",
            genres = listOf("Adventure", "Isekai", "Sci-Fi"),
            characters = listOf("Milo", "Atlas-09", "Sera"),
            releaseYear = 2027L,
            totalEpisodes = 16L,
            seasonsCount = 1L,
            rating = 8.6,
            studio = "Solstice Works",
            status = "Upcoming",
            posterKey = "anime_astral",
            bannerKey = "anime_astral",
            featured = false,
            trendingRank = 12L,
            popularityScore = 7150L,
            watchCount = 53200L
        )
    )

    fun episodesFor(anime: AnimeSeries): List<Episode> {
        val streamPool = listOf(STREAM_SINTEL, STREAM_TEARS, STREAM_BUNNY, STREAM_ELEPHANTS, STREAM_BLAZES, STREAM_ESCAPES)
        val baseIndex = animeList.indexOfFirst { it.id == anime.id }.coerceAtLeast(0)
        val titles = listOf(
            "Signal Zero",
            "Fractured Skyline",
            "Embers After Rain",
            "The Quiet Crossing",
            "Beyond the Tenth Ring",
            "Edge of Midnight"
        )
        val synopses = listOf(
            "An unexpected encounter sparks the journey and reshapes the stakes across the city.",
            "Old alliances crack under pressure as a hidden truth surfaces at twilight.",
            "A desperate gamble forces every member to confront what they left behind.",
            "Beneath glowing lanterns, a fragile clue points toward the true mastermind.",
            "Racing against the clock, the crew enters forbidden territory for the first time.",
            "Season climax — blades clash beneath a storm of sparks and broken memories."
        )
        val count = anime.totalEpisodes.toInt().coerceIn(4, 6)
        return (1..count).map { ep ->
            val stream = streamPool[(baseIndex + ep - 1) % streamPool.size]
            val sdStream = STREAM_BLAZES
            val fhdStream = stream
            Episode(
                id = "${anime.id}_s1_e$ep",
                animeId = anime.id,
                seasonNumber = 1L,
                episodeNumber = ep.toLong(),
                title = titles[(ep - 1) % titles.size],
                synopsis = synopses[(ep - 1) % synopses.size],
                durationSeconds = if (ep % 2 == 0) 734L else 888L,
                introStartSec = 5L,
                introEndSec = 30L,
                thumbnailKey = if (ep % 2 == 0) anime.bannerKey else anime.posterKey,
                videoUrlHd = stream,
                videoUrlFhd = fhdStream,
                videoUrlSd = sdStream,
                subtitleEn = "Licensed Open-Movie Preview • English CC Active",
                subtitleJp = "公式ライセンス・デモストリーム • 日本語字幕",
                published = true
            )
        }
    }
}
