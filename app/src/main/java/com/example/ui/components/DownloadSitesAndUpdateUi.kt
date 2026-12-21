package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppSelfUpdater
import com.example.core.DownloadSiteEntry
import com.example.core.OfficialDownloadSites
import com.example.core.ReleaseApkAsset
import com.example.ui.BinaryDownloadState
import com.example.ui.ReleaseCheckState
import com.example.ui.theme.PompColors

/**
 * Animated neon update badge that highlights the action icon ONLY when an update is pending
 * and automatically disappears once the app has updated or matches the latest release.
 */
@Composable
fun CoolUpdateBadgeIcon(
    icon: ImageVector,
    contentDescription: String,
    hasUpdate: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp
) {
    if (!hasUpdate) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
        return
    }

    val pulseTransition = rememberInfiniteTransition(label = "cool_update_badge_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.98f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_glow"
    )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(iconSize + 12.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color(0xFF00F5FF).copy(alpha = glowAlpha * 0.42f),
                            Color(0xFFFF2E93).copy(alpha = glowAlpha * 0.22f),
                            Color.Transparent
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF00F5FF), Color(0xFFA855F7), Color(0xFFFACC15))
                    ),
                    shape = CircleShape
                )
        )

        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFF38BDF8),
            modifier = Modifier.size(iconSize)
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 5.dp, y = (-4).dp)
                .scale(pulseScale)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFEC4899), Color(0xFFF59E0B), Color(0xFF06B6D4))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                .testTag("cool_update_active_badge"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "⚡!",
                color = Color.White,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 9.sp
            )
        }
    }
}

/**
 * Real PompNet Mohammad Self-Update Card with GitHub Release check, ABI picker,
 * SHA-256 verification progress, direct in-app APK installer launch, and automatic badge clearing.
 */
@Composable
fun InAppUpdateBannerCard(
    appReleaseCheckState: ReleaseCheckState,
    appBinaryDownloadState: BinaryDownloadState,
    hasAppUpdateAvailable: Boolean,
    onCheckLatestAppUpdate: (Boolean) -> Unit,
    onInstallAppUpdate: (ReleaseApkAsset, String?) -> Unit,
    onMarkUpdateCompleted: (String) -> Unit,
    onOpenFullUpdater: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val palette = PompColors.current
    var selectedAssetName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onCheckLatestAppUpdate(false)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (hasAppUpdateAvailable) {
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0E1B3A).copy(alpha = 0.94f),
                            palette.bgCardElevated.copy(alpha = 0.96f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            palette.bgCardElevated.copy(alpha = 0.92f),
                            palette.bgCard.copy(alpha = 0.95f)
                        )
                    )
                }
            )
            .border(
                width = if (hasAppUpdateAvailable) 1.6.dp else 1.1.dp,
                brush = Brush.horizontalGradient(
                    if (hasAppUpdateAvailable) {
                        listOf(Color(0xFF00F5FF), Color(0xFFA855F7), Color(0xFFEC4899))
                    } else {
                        listOf(palette.accentSuccess.copy(alpha = 0.55f), palette.borderSubtle)
                    }
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(13.dp)
            .testTag("in_app_self_update_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = { onCheckLatestAppUpdate(true) },
                modifier = Modifier
                    .size(34.dp)
                    .testTag("refresh_app_self_update_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "بررسی نسخه جدید PompNet Mohammad",
                    tint = palette.primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = if (hasAppUpdateAvailable) {
                        "🚀 آپدیت جدید PompNet Mohammad آماده نصب!"
                    } else {
                        "🛡️ بروزرسانی خودکار PompNet Mohammad"
                    },
                    color = if (hasAppUpdateAvailable) Color(0xFF67E8F9) else palette.accentSuccess,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (hasAppUpdateAvailable) Icons.Default.RocketLaunch else Icons.Default.Verified,
                    contentDescription = null,
                    tint = if (hasAppUpdateAvailable) Color(0xFFFACC15) else palette.accentSuccess,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "نسخه نصب‌شده روی گوشی: ${AppSelfUpdater.currentInstalledTag()} (v${com.example.BuildConfig.VERSION_NAME})",
            color = palette.textMuted,
            fontSize = 10.5.sp,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )

        Spacer(modifier = Modifier.height(8.dp))

        when (appReleaseCheckState) {
            is ReleaseCheckState.Idle,
            is ReleaseCheckState.Loading -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = palette.primaryAccent,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "در حال بررسی آخرین نسخه رسمی از GitHub...",
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            is ReleaseCheckState.Error -> {
                Text(
                    text = "⚠️ ${appReleaseCheckState.message}",
                    color = palette.accentError,
                    fontSize = 10.5.sp,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { onCheckLatestAppUpdate(true) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("تلاش مجدد برای بررسی آپدیت", color = palette.primaryAccent, fontSize = 11.sp)
                }
            }

            is ReleaseCheckState.Loaded -> {
                val info = appReleaseCheckState.info
                val apkList = info.availableApks
                val selectedAsset = apkList.firstOrNull { it.name == selectedAssetName }
                    ?: info.preferredApk
                    ?: apkList.firstOrNull()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                (if (hasAppUpdateAvailable) Color(0xFF00F5FF) else palette.accentSuccess)
                                    .copy(alpha = 0.16f)
                            )
                            .border(
                                1.dp,
                                (if (hasAppUpdateAvailable) Color(0xFF00F5FF) else palette.accentSuccess)
                                    .copy(alpha = 0.55f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (hasAppUpdateAvailable) {
                                "نسخه جدید: ${info.versionTag}"
                            } else {
                                "آخرین نسخه: ${info.versionTag} ✓"
                            },
                            color = if (hasAppUpdateAvailable) Color(0xFF67E8F9) else palette.accentSuccess,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = info.publishedAt.take(10).ifBlank { "GitHub Release" },
                        color = palette.textMuted,
                        fontSize = 10.sp
                    )
                }

                if (!hasAppUpdateAvailable) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.accentSuccess.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("app_up_to_date_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "برنامه شما کاملاً بروز است و نشان آپدیت پاک شد ✓",
                            color = palette.accentSuccess,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = palette.accentSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                if (apkList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        apkList.forEach { asset ->
                            val isSelected = asset.name == selectedAsset?.name
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) palette.primaryAccent.copy(alpha = 0.22f) else palette.bgCard)
                                    .border(
                                        1.dp,
                                        if (isSelected) palette.primaryAccent else palette.borderSubtle,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedAssetName = asset.name }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${asset.abi} (${asset.sizeMegabytes})",
                                    color = if (isSelected) palette.primaryAccent else palette.textSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }

                when (appBinaryDownloadState) {
                    is BinaryDownloadState.Downloading -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { appBinaryDownloadState.percent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = Color(0xFF00F5FF),
                            trackColor = palette.borderSubtle
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "در حال دانلود مستقیم نسخه جدید و بررسی SHA-256: ${appBinaryDownloadState.percent}%",
                            color = Color(0xFF67E8F9),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    is BinaryDownloadState.Verified -> {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val res = AppSelfUpdater.launchApkInstaller(context, appBinaryDownloadState.file)
                                if (res.isSuccess) {
                                    onMarkUpdateCompleted(info.versionTag)
                                } else {
                                    AppSelfUpdater.openUnknownSourcesSettings(context)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accentSuccess),
                            modifier = Modifier.fillMaxWidth().testTag("relaunch_apk_installer_btn"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نصب مجدد فایل دانلودشده (${appBinaryDownloadState.file.name})", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    is BinaryDownloadState.Error -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = appBinaryDownloadState.message,
                            color = palette.accentError,
                            fontSize = 10.sp,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    }

                    is BinaryDownloadState.Idle -> Unit
                }

                if (selectedAsset != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onInstallAppUpdate(selectedAsset, info.versionTag) },
                        enabled = appBinaryDownloadState !is BinaryDownloadState.Downloading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasAppUpdateAvailable) Color(0xFF0EA5E9) else palette.deepAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("in_app_self_update_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = if (hasAppUpdateAvailable) Icons.Default.AutoAwesome else Icons.Default.CloudDownload,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (hasAppUpdateAvailable) {
                                "⚡ آپدیت کن (دانلود و نصب نسخه ${info.versionTag} روی اپ)"
                            } else {
                                "📥 دانلود و نصب مجدد (${selectedAsset.abi})"
                            },
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    if (hasAppUpdateAvailable) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedAsset.downloadUrl)))
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("مرورگر (GitHub)", color = palette.primaryAccent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    onMarkUpdateCompleted(info.versionTag)
                                    Toast.makeText(context, "نشان آپدیت جدید برای ${info.versionTag} پاک شد ✓", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("clear_update_badge_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("آپدیت کردم (حذف نشان)", color = palette.accentSuccess, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (onOpenFullUpdater != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onOpenFullUpdater,
                modifier = Modifier.fillMaxWidth().testTag("open_full_updater_dialog_btn"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = palette.cyberGlow, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("مدیریت هسته v2rayNG و راهنمای Google Play", color = palette.cyberGlow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Displays every real verified download site (GitHub Releases Direct APKs, GitHub Pages website,
 * Official Web Portals, and GoFile Mirrors) with both Open-in-Browser and Copy-URL controls.
 */
@Composable
fun AllDownloadSitesSection(
    sites: List<DownloadSiteEntry> = OfficialDownloadSites.allDownloadSites(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = PompColors.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.bgCardElevated.copy(alpha = 0.86f))
            .border(1.1.dp, palette.primaryAccent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("all_download_sites_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accentSuccess.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "${sites.size} سایت واقعی ✓",
                    color = palette.accentSuccess,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "🌐 تمام سایت‌ها و لینک‌های دانلود رسمی",
                color = palette.textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black
            )
        }

        sites.forEach { site ->
            DownloadSiteItemRow(
                site = site,
                onOpen = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(site.url)))
                    }.onFailure {
                        Toast.makeText(context, "خطا در باز کردن لینک", Toast.LENGTH_SHORT).show()
                    }
                },
                onCopy = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText(site.titleFa, site.url))
                    Toast.makeText(context, "لینک کپی شد ✓", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun DownloadSiteItemRow(
    site: DownloadSiteEntry,
    onOpen: () -> Unit,
    onCopy: () -> Unit
) {
    val palette = PompColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgDarkSurface.copy(alpha = 0.88f))
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
            .clickable { onOpen() }
            .padding(horizontal = 10.dp, vertical = 9.dp)
            .testTag("download_site_row_${site.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.16f))
                        .clickable { onCopy() }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "کپی لینک ${site.titleFa}",
                        tint = palette.primaryAccent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(palette.deepAccent.copy(alpha = 0.85f))
                        .clickable { onOpen() }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = "باز کردن ${site.titleFa}",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "باز کردن",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = site.titleFa,
                    color = palette.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
                Text(
                    text = site.subtitleFa,
                    color = palette.textMuted,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = site.url,
            color = palette.cyberGlow.copy(alpha = 0.85f),
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
