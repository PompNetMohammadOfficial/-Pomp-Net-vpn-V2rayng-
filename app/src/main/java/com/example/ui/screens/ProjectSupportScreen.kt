package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.OfficialDownloadSites
import com.example.ui.components.GlassCard
import com.example.ui.components.PompLogo
import com.example.ui.components.TelegramIcon
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.PompColors
import com.example.ui.utils.TelegramUtils
import kotlinx.coroutines.delay

@Composable
fun ProjectSupportScreen(
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val palette = PompColors.current
    val isEn = LocalAppLanguage.current == AppLanguage.EN

    var showContent by remember { mutableStateOf(false) }
    var copiedCard by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    LaunchedEffect(Unit) {
        showContent = true
    }

    LaunchedEffect(copiedCard) {
        if (copiedCard) {
            delay(2600L)
            copiedCard = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "support_pulse")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_scale"
    )

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("project_support_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = showContent,
            enter = fadeIn(tween(320)) + slideInVertically(tween(360)) { it / 6 }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Crest with real PompNet Mohammad logo + glowing crimson heart badge
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    borderColor = palette.violetAccent.copy(alpha = 0.72f),
                    borderWidth = 1.4.dp,
                    frostAlpha = 0.94f
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            PompLogo(size = 86.dp, isGlowing = true)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .scale(heartScale)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF1744))
                                    .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = "حمایت از پروژه",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (isEn) "Support PompNet Mohammad" else "حمایت از پروژه پمپ نت محمد",
                            color = palette.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isEn)
                                "PompNet Mohammad v${BuildConfig.VERSION_NAME} • Keep servers fast & ad-free"
                            else
                                "نسخه ${BuildConfig.VERSION_NAME} • همراهی شما باعث پایداری سرورها و توسعه مداوم است",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Premium Bank Card Widget (copyable 16-digit card number)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF1F1240),
                                    Color(0xFF311B69),
                                    Color(0xFF18224A)
                                )
                            )
                        )
                        .border(
                            1.5.dp,
                            Brush.horizontalGradient(
                                listOf(palette.cyberGlow, palette.violetAccent, palette.primaryAccent)
                            ),
                            RoundedCornerShape(22.dp)
                        )
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) "OFFICIAL SUPPORT CARD" else "کارت رسمی حمایت از پروژه",
                                color = palette.cyberGlow,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFFF1744),
                                modifier = Modifier
                                    .size(20.dp)
                                    .scale(heartScale)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = OfficialDownloadSites.SUPPORT_CARD_FORMATTED,
                                color = Color.White,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("support_card_number_text")
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (isEn) "Card Holder" else "به نام",
                                    color = Color.White.copy(alpha = 0.65f),
                                    fontSize = 10.sp
                                )
                                Text(
                                    text = OfficialDownloadSites.SUPPORT_CARD_HOLDER_FA,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    clipboard.setText(AnnotatedString(OfficialDownloadSites.SUPPORT_CARD_RAW))
                                    copiedCard = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (copiedCard) palette.accentSuccess else palette.primaryAccent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("copy_support_card_button")
                            ) {
                                Icon(
                                    imageVector = if (copiedCard) Icons.Rounded.CheckCircle else Icons.Rounded.ContentCopy,
                                    contentDescription = if (isEn) "Copy card number" else "کپی شماره کارت",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (copiedCard) {
                                        if (isEn) "Copied" else "کپی شد"
                                    } else {
                                        if (isEn) "Copy Card" else "کپی شماره کارت"
                                    },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Official Website Card (pompnet.paroond.ir & www.pompnet.paroond.ir)
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    borderColor = palette.primaryAccent.copy(alpha = 0.55f),
                    frostAlpha = 0.92f
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.primaryAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = palette.primaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "New Official Website" else "وب‌سایت جدید پمپ نت ⚡",
                                    color = palette.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "${OfficialDownloadSites.OFFICIAL_WEBSITE_DISPLAY}  •  ${OfficialDownloadSites.OFFICIAL_WEBSITE_WWW_DISPLAY}",
                                    color = palette.primaryAccent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = { openUrl(OfficialDownloadSites.OFFICIAL_WEBSITE_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("support_open_website_button")
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isEn) "Open pompnet.paroond.ir" else "ورود به pompnet.paroond.ir",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Official Telegram Community & Support Links
                Text(
                    text = if (isEn) "Official Telegram Links" else "راه‌های ارتباطی و تلگرام رسمی",
                    color = palette.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                )

                SupportLinkTile(
                    icon = Icons.Rounded.SupportAgent,
                    title = if (isEn) "Official Support" else "آیدی پشتیبانی رسمی",
                    handle = OfficialDownloadSites.TELEGRAM_SUPPORT_HANDLE,
                    accent = Color(0xFF0088CC),
                    testTag = "support_telegram_admin_button",
                    onClick = { TelegramUtils.openChat(context, "NovaTunneli") }
                )

                Spacer(modifier = Modifier.height(8.dp))

                SupportLinkTile(
                    icon = Icons.Rounded.Forum,
                    title = if (isEn) "Official Group" else "گپ رسمی پمپ نت",
                    handle = OfficialDownloadSites.TELEGRAM_GROUP_HANDLE,
                    accent = palette.violetAccent,
                    testTag = "support_telegram_group_button",
                    onClick = { openUrl("https://t.me/pompnett") }
                )

                Spacer(modifier = Modifier.height(8.dp))

                SupportLinkTile(
                    icon = Icons.Rounded.Campaign,
                    title = if (isEn) "Official Channel" else "کانال رسمی پمپ نت",
                    handle = OfficialDownloadSites.TELEGRAM_CHANNEL_HANDLE,
                    accent = palette.accentSuccess,
                    testTag = "support_telegram_channel_button",
                    onClick = { openUrl("https://t.me/pompnet") }
                )

                Spacer(modifier = Modifier.height(88.dp))
            }
        }
    }
}

@Composable
private fun SupportLinkTile(
    icon: ImageVector,
    title: String,
    handle: String,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = PompColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.bgCardElevated.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    text = handle,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        TelegramIcon(size = 20.dp, tint = accent)
    }
}
