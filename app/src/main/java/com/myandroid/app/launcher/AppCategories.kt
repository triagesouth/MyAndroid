package com.myandroid.app.launcher

import android.content.pm.ApplicationInfo
import androidx.annotation.StringRes
import com.myandroid.app.R

/** Kategorien zum automatischen Sortieren – in dieser Reihenfolge auf dem Startbildschirm. */
enum class AppCategory(@param:StringRes val label: Int) {
    SOCIAL(R.string.cat_social),
    MEDIA(R.string.cat_media),
    PHOTOS(R.string.cat_photos),
    GAMES(R.string.cat_games),
    INTERNET(R.string.cat_internet),
    PRODUCTIVITY(R.string.cat_productivity),
    SCHOOL(R.string.cat_school),
    INFO(R.string.cat_info),
    TOOLS(R.string.cat_tools),
    OTHER(R.string.cat_other),
}

/** Stichwörter im Paketnamen → Kategorie (für Apps, die selbst keine Kategorie angeben). */
private val keywordRules: List<Pair<List<String>, AppCategory>> = listOf(
    listOf("whatsapp", "telegram", "snapchat", "instagram", "facebook", "messenger", "signal", "discord",
        "twitter", "tiktok", "messaging", "contacts", "dialer", "telecom", "phone", "outlook", "gmail", "mail",
        "teams", "tachyon", "threads", "reddit") to AppCategory.SOCIAL,
    listOf("spotify", "netflix", "youtube", "music", "tvplus", "o2tv", "video", "podcast", "twitch", "primevideo",
        "disney", "soundcloud", "radio") to AppCategory.MEDIA,
    listOf("photos", "gallery", "camera", "aremoji", "ardrawing", "snapseed", "picsart") to AppCategory.PHOTOS,
    listOf("supercell", "chess", "game", "roblox", "minecraft", "epicgames") to AppCategory.GAMES,
    listOf("browser", "chrome", "firefox", "brave", "sbrowser", "opera", "chatgpt", "openai", "gemini", "bard",
        "copilot", "duckduckgo") to AppCategory.INTERNET,
    listOf("office", "word", "excel", "powerpoint", "docs", "sheets", "notes", "calendar", "reminder", "keep",
        "drive", "mega", "dropbox", "myfiles", "files", "calculator", "clock", "todo", "notion") to AppCategory.PRODUCTIVITY,
    listOf("schul", "school", "duolingo", "anton", "sofatutor", "classroom", "moodle", "untis") to AppCategory.SCHOOL,
    listOf("maps", "weather", "news", "bahn", "db.", "uber", "booking", "wallet", "spay", "bank", "paypal")
        to AppCategory.INFO,
    listOf("settings", "authenticator", "find", "store", "vending", "o2", "samsung", "google", "sec.android",
        "voc", "kidshome", "myandroid") to AppCategory.TOOLS,
)

/** Findet die Kategorie einer App: zuerst über Stichwörter, dann über die Angabe der App selbst. */
fun categorize(app: LauncherApp): AppCategory {
    val pkg = app.component.packageName.lowercase()
    keywordRules.firstOrNull { (words, _) -> words.any { pkg.contains(it) } }?.let { return it.second }
    return when (app.category) {
        ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
        ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> AppCategory.MEDIA
        ApplicationInfo.CATEGORY_IMAGE -> AppCategory.PHOTOS
        ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
        ApplicationInfo.CATEGORY_NEWS, ApplicationInfo.CATEGORY_MAPS -> AppCategory.INFO
        ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
        else -> AppCategory.OTHER
    }
}
