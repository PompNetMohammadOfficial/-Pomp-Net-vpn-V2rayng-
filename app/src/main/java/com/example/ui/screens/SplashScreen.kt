package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.core.XrayNativeBridge
import com.example.ui.components.CyberAnimatedBackground
import com.example.ui.components.GlassCard
import com.example.ui.theme.PompColors
import com.example.ui.theme.PompFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class BrandSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val accent: Color,
    val icon: ImageVector
)

private val HeartCrimson = Color(0xFFFF1744)
private val HeartGlow = Color(0xFFFF5252)

/**
 * Animated v5.1 Entrance Screen for PompNet Mohammad:
 * - Vivid red beating Lub-Dub heart at top with crimson halo
 * - Stage 0: Core Engine check first
 * - 3 animated brand showcase slides cycling smoothly over a few seconds
 * - Live ECG heartbeat waveform Canvas integrated right above the glowing loading bar
 * - Crisp user-uploaded PompNet Mohammad logo + instant enter button
 */
@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    enforceMinDurationMs: Long? = null
) {
    val context = LocalContext.current
    val palette = PompColors.current
    val logoScale = remember { Animatable(0.90f) }
    val progressAnim = remember { Animatable(0f) }

    var stageLabel by remember { mutableStateOf("در حال بررسی هسته Xray-core v26…") }
    var activeSlideIndex by remember { mutableIntStateOf(0) } // 0 = Core init, 1..3 = 3 Brand slides
    var navigatedAway by remember { mutableStateOf(false) }

    val brandSlides = remember(palette) {
        listOf(
            BrandSlide(
                badge = "هسته اختصاصی • گام ۰",
                title = "راه‌اندازی موتور قدرتمند PompNet Mohammad",
                subtitle = "بررسی هسته بومی Xray-core v26 و تونل پرسرعت بدون اعلان مزاحم",
                accent = palette.primaryAccent,
                icon = Icons.Default.Verified
            ),
            BrandSlide(
                badge = "برند اول • PompNet Mohammad",
                title = "پمپ نت محمد | نسخه ${BuildConfig.VERSION_NAME}",
                subtitle = "سریع‌ترین کلاینت اختصاصی با ظاهر شیشه‌ای و لوگوی رسمی پمپ نت محمد",
                accent = palette.violetAccent,
                icon = Icons.Default.Bolt
            ),
            BrandSlide(
                badge = "برند دوم • توربو سرعت هوشمند",
                title = "انتخاب خودکار کم‌پینگ‌ترین سرور پولی",
                subtitle = "حالت Turbo Speed حتی در ضعیف‌ترین اینترنت‌ها سرعت اتصال را تقویت می‌کند",
                accent = Color(0xFF00E5FF),
                icon = Icons.Default.Speed
            ),
            BrandSlide(
                badge = "برند سوم • امنیت و شفافیت کامل",
                title = "تفکیک پولی و رایگان • بدون تبلیغ مزاحم",
                subtitle = "وب‌سایت رسمی: pompnet.paroond.ir • پشتیبانی: @NovaTunneli",
                accent = HeartGlow,
                icon = Icons.Default.Shield
            )
        )
    }

    fun triggerFinish() {
        if (!navigatedAway) {
            navigatedAway = true
            onSplashFinished()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_loop")

    // Realistic double-beat Lub-Dub heart animation phase [0..1]
    val heartPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heart_phase"
    )
    val heartScale = when {
        heartPhase < 0.14f -> 1f + (heartPhase / 0.14f) * 0.24f
        heartPhase < 0.28f -> 1.24f - ((heartPhase - 0.14f) / 0.14f) * 0.16f
        heartPhase < 0.40f -> 1.08f + ((heartPhase - 0.28f) / 0.12f) * 0.18f
        heartPhase < 0.62f -> 1.26f - ((heartPhase - 0.40f) / 0.22f) * 0.26f
        else -> 1f
    }

    val pulseGlowState = infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    val dragonFloatState = infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dragon_breath"
    )

    val spinAngleState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_spin"
    )

    val ecgOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ecg_scroll"
    )

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
        }
        val startedAtMs = System.currentTimeMillis()
        val bootPrefs = withContext(Dispatchers.IO) {
            context.applicationContext.getSharedPreferences("pompnet_boot_prefs", Context.MODE_PRIVATE)
        }
        val isFirstLaunch = !bootPrefs.getBoolean("pomp_v51_boot_done", false)
        val totalTargetMs = enforceMinDurationMs ?: if (isFirstLaunch) 5400L else 3800L

        // Stage 0: Core Engine verification
        activeSlideIndex = 0
        stageLabel = "بررسی و آماده‌سازی هسته پمپ نت محمد…"
        launch {
            withContext(Dispatchers.IO) {
                coroutineScope {
                    val prefsJob = async {
                        context.applicationContext.getSharedPreferences("pompnet_prefs", Context.MODE_PRIVATE).all
                        true
                    }
                    val xrayJob = async {
                        runCatching { XrayNativeBridge.ensureInitialized(context) }.getOrDefault(false)
                    }
                    val assetJob = async {
                        java.io.File(context.applicationContext.filesDir, "xray_assets").exists()
                    }
                    val permJob = async {
                        runCatching { VpnService.prepare(context) == null }.getOrDefault(true)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                        }
                        true
                    }
                    awaitAll(prefsJob, assetJob, permJob)
                    xrayJob.await()
                }
            }
        }
        progressAnim.animateTo(22f, animationSpec = tween((totalTargetMs * 0.22f).toInt(), easing = FastOutSlowInEasing))

        // Slide 1: Brand Showcase #1
        activeSlideIndex = 1
        stageLabel = "PompNet Mohammad • پمپ نت محمد v${BuildConfig.VERSION_NAME}"
        progressAnim.animateTo(48f, animationSpec = tween((totalTargetMs * 0.26f).toInt(), easing = FastOutSlowInEasing))

        // Slide 2: Brand Showcase #2
        activeSlideIndex = 2
        stageLabel = "بهینه‌سازی توربو سرعت برای اتصال‌های ضعیف…"
        progressAnim.animateTo(76f, animationSpec = tween((totalTargetMs * 0.26f).toInt(), easing = FastOutSlowInEasing))

        // Slide 3: Brand Showcase #3
        activeSlideIndex = 3
        stageLabel = "آماده‌سازی بخش کانفیگ‌های پولی و رایگان…"
        val elapsedSoFar = System.currentTimeMillis() - startedAtMs
        val remainingMs = (totalTargetMs - elapsedSoFar).coerceAtLeast(350L)
        progressAnim.animateTo(98f, animationSpec = tween(remainingMs.toInt(), easing = FastOutSlowInEasing))

        stageLabel = "ورود به داشبورد پمپ نت محمد ⚡"
        withContext(Dispatchers.IO) {
            bootPrefs.edit().putBoolean("pomp_v51_boot_done", true).apply()
        }
        progressAnim.animateTo(100f, animationSpec = tween(140))
        delay(80L)
        triggerFinish()
    }

    val percentInt = progressAnim.value.toInt().coerceIn(0, 100)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgDark)
            .testTag("pomp_splash_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Upper atmospheric backdrop
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_pomp_splash_art),
                contentDescription = "PompNet Mohammad Backdrop",
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragonFloatState.value.dp.toPx()
                        scaleX = 1.03f
                        scaleY = 1.03f
                    }
                    .alpha(if (palette.isLight) 0.25f else 0.92f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                0.50f to Color.Transparent,
                                0.82f to palette.bgDark.copy(alpha = 0.85f),
                                1.00f to palette.bgDark
                            )
                        )
                    )
            )
        }

        CyberAnimatedBackground(alpha = 0.34f)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            // Top Beating Red Heart + Signature Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.bgCard.copy(alpha = 0.92f))
                    .border(
                        1.4.dp,
                        Brush.horizontalGradient(listOf(HeartCrimson, palette.violetAccent, HeartCrimson)),
                        RoundedCornerShape(24.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp)
                    .testTag("splash_beating_heart_header")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .scale(heartScale * 1.15f)
                            .clip(CircleShape)
                            .background(HeartCrimson.copy(alpha = 0.28f))
                    )
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "قلب تپنده پمپ نت محمد",
                        tint = HeartCrimson,
                        modifier = Modifier
                            .size(20.dp)
                            .scale(heartScale)
                            .testTag("splash_top_red_heart")
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "PompNet Mohammad • پمپ نت محمد",
                    color = palette.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Glowing Official Logo Crest
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .scale(logoScale.value),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .graphicsLayer {
                            val p = pulseGlowState.value
                            scaleX = p
                            scaleY = p
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    palette.secondaryAccent.copy(alpha = 0.56f),
                                    HeartCrimson.copy(alpha = 0.20f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(98.dp)
                        .graphicsLayer { rotationZ = spinAngleState.value }
                        .border(
                            width = 2.4.dp,
                            brush = Brush.sweepGradient(
                                listOf(
                                    palette.violetAccent,
                                    palette.cyberGlow,
                                    HeartCrimson,
                                    Color.Transparent,
                                    palette.violetAccent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Image(
                    painter = painterResource(id = R.drawable.img_pomp_app_logo),
                    contentDescription = "PompNet Mohammad Official Logo",
                    modifier = Modifier
                        .size(86.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF010008))
                        .border(
                            2.dp,
                            Brush.linearGradient(listOf(palette.violetAccent, palette.cyberGlow)),
                            RoundedCornerShape(20.dp)
                        ),
                    contentScale = ContentScale.Fit
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "PompNet Mohammad",
                color = palette.textPrimary,
                fontFamily = PompFonts.displayCyber,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "نسخه ${BuildConfig.VERSION_NAME} • هسته پرسرعت Xray-core v26",
                color = palette.primaryGlow,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Animated 3-Brand Showcase Card (after Step 0 Core Check)
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .testTag("splash_brand_showcase_card"),
                shape = RoundedCornerShape(22.dp),
                borderColor = brandSlides[activeSlideIndex].accent.copy(alpha = 0.82f),
                borderWidth = 1.5.dp,
                frostAlpha = 0.96f
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    AnimatedContent(
                        targetState = brandSlides[activeSlideIndex],
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInHorizontally(tween(300)) { it / 4 }) togetherWith
                                (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 4 })
                        },
                        label = "brand_slide_anim"
                    ) { slide ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(slide.accent.copy(alpha = 0.16f))
                                    .border(1.dp, slide.accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = slide.icon,
                                    contentDescription = null,
                                    tint = slide.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = slide.badge,
                                    color = slide.accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = slide.title,
                                color = palette.textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = slide.subtitle,
                                color = palette.textSecondary,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Slide Indicator Dots (Step 0 + 3 Brand Slides)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(brandSlides.size) { idx ->
                            val isCurrent = idx == activeSlideIndex
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (isCurrent) 22.dp else 7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (isCurrent) brandSlides[idx].accent
                                        else palette.borderSubtle
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ECG Heartbeat Waveform + Glowing Neon Progress Bar
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                borderColor = HeartCrimson.copy(alpha = 0.65f),
                borderWidth = 1.4.dp,
                frostAlpha = 0.96f
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Favorite,
                                contentDescription = null,
                                tint = HeartCrimson,
                                modifier = Modifier
                                    .size(16.dp)
                                    .scale(heartScale)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stageLabel,
                                color = palette.textPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$percentInt%",
                            color = HeartGlow,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.testTag("splash_progress_percent")
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Animated Live ECG Heartbeat Line Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .testTag("splash_ecg_waveform")
                    ) {
                        val w = size.width
                        val h = size.height
                        val midY = h * 0.56f
                        val path = Path()
                        val steps = 80
                        for (i in 0..steps) {
                            val xNorm = i.toFloat() / steps
                            val phase = (xNorm * 2.2f - ecgOffset) % 1f
                            val p = if (phase < 0f) phase + 1f else phase
                            val amp = when {
                                p in 0.10f..0.18f -> -0.14f * kotlin.math.sin(((p - 0.10f) / 0.08f) * Math.PI).toFloat()
                                p in 0.25f..0.29f -> 0.18f * ((p - 0.25f) / 0.04f)
                                p in 0.29f..0.34f -> 0.18f - 0.62f * ((p - 0.29f) / 0.05f)
                                p in 0.34f..0.40f -> -0.44f + 0.72f * ((p - 0.34f) / 0.06f)
                                p in 0.40f..0.45f -> 0.28f - 0.28f * ((p - 0.40f) / 0.05f)
                                p in 0.56f..0.68f -> -0.18f * kotlin.math.sin(((p - 0.56f) / 0.12f) * Math.PI).toFloat()
                                else -> 0f
                            }
                            val x = xNorm * w
                            val y = midY + amp * h
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = HeartCrimson.copy(alpha = 0.28f),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(
                                listOf(palette.violetAccent, HeartCrimson, HeartGlow, palette.cyberGlow)
                            ),
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val fraction = (progressAnim.value / 100f).coerceIn(0.02f, 1f)
                    val auraBrush = remember(palette) {
                        Brush.horizontalGradient(
                            listOf(HeartCrimson.copy(alpha = 0.45f), palette.cyberGlow.copy(alpha = 0.45f))
                        )
                    }
                    val fillBrush = remember(palette) {
                        Brush.horizontalGradient(
                            listOf(HeartCrimson, palette.violetAccent, palette.cyberGlow)
                        )
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    ) {
                        val barY = size.height / 2f
                        val trackH = 5.dp.toPx()
                        drawRoundRect(
                            color = palette.bgDark,
                            topLeft = Offset(0f, barY - trackH / 2f),
                            size = Size(size.width, trackH),
                            cornerRadius = CornerRadius(trackH, trackH)
                        )
                        val fillW = (size.width * fraction).coerceAtLeast(trackH)
                        drawRoundRect(
                            brush = auraBrush,
                            topLeft = Offset(0f, barY - trackH),
                            size = Size(fillW, trackH * 2f),
                            cornerRadius = CornerRadius(trackH * 2f, trackH * 2f)
                        )
                        drawRoundRect(
                            brush = fillBrush,
                            topLeft = Offset(0f, barY - trackH / 2f),
                            size = Size(fillW, trackH),
                            cornerRadius = CornerRadius(trackH, trackH)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.5.dp.toPx(),
                            center = Offset(fillW.coerceAtMost(size.width - 3.dp.toPx()), barY)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Instant Enter Button
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.deepAccent, palette.secondaryAccent, palette.violetAccent, HeartCrimson.copy(alpha = 0.85f))
                        )
                    )
                    .border(
                        1.5.dp,
                        Brush.horizontalGradient(listOf(palette.cyberGlow, Color.White.copy(alpha = 0.85f), HeartGlow)),
                        RoundedCornerShape(24.dp)
                    )
                    .clickable { triggerFinish() }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("splash_enter_now_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = palette.cyberGlow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = Color(0xFFFACC15),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "ورود فوری به پمپ نت محمد ⚡",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = palette.cyberGlow,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
