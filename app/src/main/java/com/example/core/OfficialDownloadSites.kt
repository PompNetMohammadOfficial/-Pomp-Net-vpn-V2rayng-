package com.example.core

import com.example.BuildConfig

data class DownloadSiteEntry(
    val id: String,
    val badgeFa: String,
    val badgeEn: String,
    val titleFa: String,
    val titleEn: String,
    val subtitleFa: String,
    val subtitleEn: String,
    val url: String
)

/**
 * Single source of truth for all verified PompNet Mohammad download sites,
 * GitHub direct APK releases, GitHub Pages website, web portals, and GoFile mirrors.
 */
object OfficialDownloadSites {

    const val GITHUB_OWNER = "PompNetMohammadOfficial"
    const val GITHUB_REPO = "-Pomp-Net-vpn-V2rayng-"
    const val GITHUB_REPO_URL = "https://github.com/$GITHUB_OWNER/$GITHUB_REPO"
    const val GITHUB_RELEASES_LATEST_URL = "$GITHUB_REPO_URL/releases/latest"
    const val GITHUB_API_LATEST_RELEASE_URL = "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val GITHUB_DOWNLOAD_PREFIX = "$GITHUB_REPO_URL/releases/download/"

    const val GITHUB_APK_ALL_ANDROID = "$GITHUB_REPO_URL/releases/latest/download/Mohammad-V2RayNG-All-Android.apk"
    const val GITHUB_APK_ARM64 = "$GITHUB_REPO_URL/releases/latest/download/Mohammad-V2RayNG-arm64.apk"
    const val GITHUB_APK_ARMV7 = "$GITHUB_REPO_URL/releases/latest/download/Mohammad-V2RayNG-armv7.apk"
    const val GITHUB_APK_UNIVERSAL = "$GITHUB_REPO_URL/releases/latest/download/Mohammad-V2RayNG.apk"
    const val GITHUB_AAB_PLAY = "$GITHUB_REPO_URL/releases/latest/download/Mohammad-V2RayNG.aab"

    const val OFFICIAL_WEBSITE_URL = "https://pompnet.paroond.ir"
    const val OFFICIAL_WEBSITE_DISPLAY = "pompnet.paroond.ir"
    const val OFFICIAL_WEBSITE_WWW_DISPLAY = "www.pompnet.paroond.ir"

    const val GITHUB_PAGES_URL = "https://PompNetMohammadOfficial.github.io/-Pomp-Net-vpn-V2rayng-/"

    // Internal telemetry & policy backend endpoints (never shown in download site cards)
    internal val INTERNAL_TELEMETRY_URLS = listOf(
        "https://ais-pre-y5tbattlzmc5t4jeo5b5l7-591879487657.europe-west1.run.app",
        "https://ais-dev-y5tbattlzmc5t4jeo5b5l7-591879487657.europe-west1.run.app"
    )

    const val GOFILE_ALL_ANDROID = "https://gofile.io/d/ORxdVQVA"
    const val GOFILE_ARM64 = "https://gofile.io/d/dWiYMExa"
    const val GOFILE_ARMV7 = "https://gofile.io/d/Wc2SFHBO"
    const val GOFILE_UNIVERSAL = "https://gofile.io/d/jXFgMlRq"

    const val SUPPORT_CARD_RAW = "6280231311605819"
    const val SUPPORT_CARD_FORMATTED = "6280 - 2313 - 1160 - 5819"
    const val SUPPORT_CARD_HOLDER_FA = "آقای محمدی"
    const val TELEGRAM_SUPPORT_HANDLE = "@NovaTunneli"
    const val TELEGRAM_GROUP_HANDLE = "@pompnett"
    const val TELEGRAM_CHANNEL_HANDLE = "@pompnet"

    fun allDownloadSites(): List<DownloadSiteEntry> = listOf(
        DownloadSiteEntry(
            id = "official_website",
            badgeFa = "وب‌سایت رسمی",
            badgeEn = "Official Site",
            titleFa = "⚡ وب‌سایت جدید پمپ نت محمد (pompnet.paroond.ir)",
            titleEn = "⚡ Official PompNet Website (pompnet.paroond.ir)",
            subtitleFa = "دامنه رسمی: pompnet.paroond.ir • www.pompnet.paroond.ir",
            subtitleEn = "Official portal: pompnet.paroond.ir • www.pompnet.paroond.ir",
            url = OFFICIAL_WEBSITE_URL
        ),
        DownloadSiteEntry(
            id = "github_apk_all",
            badgeFa = "مستقیم گیت‌هاب",
            badgeEn = "GitHub Direct",
            titleFa = "🐙 دانلود مستقیم نسخه همه‌کاره APK از گیت‌هاب",
            titleEn = "🐙 GitHub Direct All-Android APK",
            subtitleFa = "نصب مستقیم و رسمی روی تمام گوشی‌ها (Android 7 تا 16)",
            subtitleEn = "Direct official APK release for all 32-bit & 64-bit phones",
            url = GITHUB_APK_ALL_ANDROID
        ),
        DownloadSiteEntry(
            id = "github_pages",
            badgeFa = "سایت گیت‌هاب",
            badgeEn = "GitHub Pages",
            titleFa = "🪐 سایت رسمی PompNet Mohammad (GitHub Pages)",
            titleEn = "🪐 Official GitHub Pages Website",
            subtitleFa = "وب‌سایت دائمی و بدون فیلتر با لینک تمام معماری‌ها",
            subtitleEn = "Permanent dark-theme official portal hosted on GitHub Pages",
            url = GITHUB_PAGES_URL
        ),
        DownloadSiteEntry(
            id = "gofile_all",
            badgeFa = "GoFile همه‌کاره",
            badgeEn = "GoFile Mirror",
            titleFa = "⚡ سرور پرسرعت GoFile (نسخه همه‌کاره)",
            titleEn = "⚡ High-Speed GoFile Mirror (All-Android)",
            subtitleFa = "لینک مستقیم و بدون فیلتر ویژه موبایل و دانلود منیجر",
            subtitleEn = "Unfiltered fast GoFile mirror for All-Android APK",
            url = GOFILE_ALL_ANDROID
        ),
        DownloadSiteEntry(
            id = "gofile_arm64",
            badgeFa = "GoFile arm64",
            badgeEn = "GoFile arm64",
            titleFa = "💎 سرور GoFile نسخه سبک (arm64-v8a)",
            titleEn = "💎 GoFile Lightweight arm64 Mirror",
            subtitleFa = "مخصوص گوشی‌های مدرن ۶۴ بیتی با حجم کمتر",
            subtitleEn = "Lightweight build for modern 64-bit Android devices",
            url = GOFILE_ARM64
        ),
        DownloadSiteEntry(
            id = "github_releases",
            badgeFa = "همه فایل‌ها",
            badgeEn = "All Releases",
            titleFa = "📦 صفحه انتشارهای رسمی GitHub (Releases + AAB)",
            titleEn = "📦 GitHub Releases Archive (All ABIs + AAB)",
            subtitleFa = "مشاهده یادداشت نسخه، فایل‌ها و هش امنیتی SHA-256",
            subtitleEn = "All APKs, arm64/armv7 splits, Play AAB & SHA-256 sums",
            url = GITHUB_RELEASES_LATEST_URL
        )
    )

    fun buildShareMessage(): String = buildString {
        appendLine("⚡ PompNet Mohammad v${BuildConfig.VERSION_NAME} | پمپ نت محمد")
        appendLine("کلاینت فوق‌سریع Xray-core v26 • بدون اعلان مزاحم")
        appendLine("• تفکیک کامل کانفیگ‌های پولی/اختصاصی و رایگان")
        appendLine("• انتخاب هوشمند سریع‌ترین سرور پولی + حالت توربو سرعت")
        appendLine("• پشتیبانی کامل از VLESS Reality، Hysteria2، VMess، Trojan، WireGuard")
        appendLine()
        appendLine("🌐 وب‌سایت رسمی جدید:")
        appendLine(OFFICIAL_WEBSITE_URL)
        appendLine(OFFICIAL_WEBSITE_WWW_DISPLAY)
        appendLine()
        appendLine("🐙 دانلود مستقیم APK از گیت‌هاب:")
        appendLine(GITHUB_APK_ALL_ANDROID)
        appendLine()
        appendLine("🪐 سایت رسمی GitHub Pages:")
        appendLine(GITHUB_PAGES_URL)
        appendLine()
        appendLine("⚡ لینک پرسرعت GoFile:")
        appendLine(GOFILE_ALL_ANDROID)
        appendLine()
        appendLine("📢 کانال رسمی: $TELEGRAM_CHANNEL_HANDLE")
        appendLine("💬 گپ رسمی: $TELEGRAM_GROUP_HANDLE")
        append("🛠 پشتیبانی: $TELEGRAM_SUPPORT_HANDLE")
    }
}
