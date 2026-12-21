package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.ReleaseApkAsset
import com.example.ui.BinaryDownloadState
import com.example.ui.ReleaseCheckState
import com.example.ui.components.AllDownloadSitesSection
import com.example.ui.components.GlassCard
import com.example.ui.components.InAppUpdateBannerCard
import com.example.ui.components.PompLogo
import com.example.ui.components.TelegramIcon
import com.example.ui.theme.PompColors
import com.example.ui.utils.TelegramUtils

@Composable
fun AboutDialog(
    appReleaseCheckState: ReleaseCheckState = ReleaseCheckState.Idle,
    appBinaryDownloadState: BinaryDownloadState = BinaryDownloadState.Idle,
    hasAppUpdateAvailable: Boolean = false,
    onCheckLatestAppUpdate: (Boolean) -> Unit = {},
    onInstallAppUpdate: (ReleaseApkAsset, String?) -> Unit = { _, _ -> },
    onMarkUpdateCompleted: (String) -> Unit = {},
    onOpenFullUpdater: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = PompColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .heightIn(max = 760.dp)
                .padding(8.dp),
            frostAlpha = 0.88f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PompLogo(
                    size = 70.dp,
                    isGlowing = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "PompNet Mohammad",
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "v2rayNG Engine • Xray-core v26 Native TUN",
                    color = palette.primaryAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    palette.violetAccent.copy(alpha = if (palette.isLight) 0.16f else 0.35f),
                                    palette.primaryAccent.copy(alpha = if (palette.isLight) 0.14f else 0.25f)
                                )
                            )
                        )
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "🚀 ساخت و توسعه اختصاصی تیم پمپ نت محمد (آقا محمد • @NovaTunneli) 💎",
                        color = palette.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "نسخه ${com.example.BuildConfig.VERSION_NAME} • هسته واقعی Xray-core + hev-socks5-tunnel",
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 1. Live In-App Self-Updater ("آپدیت کن داخل اپ")
                InAppUpdateBannerCard(
                    appReleaseCheckState = appReleaseCheckState,
                    appBinaryDownloadState = appBinaryDownloadState,
                    hasAppUpdateAvailable = hasAppUpdateAvailable,
                    onCheckLatestAppUpdate = onCheckLatestAppUpdate,
                    onInstallAppUpdate = onInstallAppUpdate,
                    onMarkUpdateCompleted = onMarkUpdateCompleted,
                    onOpenFullUpdater = onOpenFullUpdater
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 2. ALL Real Download Sites (GitHub APK, GitHub Pages, Live Portals, GoFile Mirrors)
                AllDownloadSitesSection()

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = palette.borderSubtle)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgCardElevated.copy(alpha = 0.72f))
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "مجوز منبع‌باز و انتساب قانونی (GPL-3.0)",
                        color = palette.primaryAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• بر پایه سورس رسمی 2dust/v2rayNG تحت مجوز GNU General Public License v3.0 (GPL-3.0)\n" +
                            "• هسته شبکه: XTLS/Xray-core (MPL-2.0) و 2dust/AndroidLibXrayLite\n" +
                            "• موتور تونل: heiher/hev-socks5-tunnel (MIT)",
                        color = palette.textSecondary,
                        fontSize = 10.sp,
                        lineHeight = 16.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.bgCardElevated.copy(alpha = 0.78f))
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PompNet Mohammad • پمپ نت محمد",
                        color = palette.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "سریع، امن، پایدار • نسخه ${com.example.BuildConfig.VERSION_NAME}",
                        color = palette.primaryAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = { TelegramUtils.openChat(context, "NovaTunneli") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0088CC)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        TelegramIcon(size = 18.dp, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("💬 پشتیبانی رسمی (@NovaTunneli)", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/pompnett"))
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("💬 گپ رسمی مجموعه (@pompnett)", fontSize = 11.sp, color = palette.primaryAccent)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/pompnet"))
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📢 کانال رسمی مجموعه (@pompnet)", fontSize = 11.sp, color = palette.textPrimary)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedButton(
                        onClick = {
                            try {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://pompnet.paroond.ir"))
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("⚡ وب‌سایت رسمی (pompnet.paroond.ir)", fontSize = 11.sp, color = palette.violetAccent, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = { com.example.ui.components.sharePompNetApp(context) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("📤 اشتراک‌گذاری برنامه و لینک سایت‌ها با دوستان", fontSize = 11.5.sp, color = palette.primaryAccent, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.deepAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("بستن", fontSize = 13.sp, color = Color.White)
                }
            }
        }
    }
}
