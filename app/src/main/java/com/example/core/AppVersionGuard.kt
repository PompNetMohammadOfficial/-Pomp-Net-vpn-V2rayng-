package com.example.core

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SecurityUpdateWarning
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.ui.components.PompLogo
import com.example.ui.theme.PompColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AppVersionPolicyState(
    val minVersionCode: Int = AppVersionGuard.MIN_SUPPORTED_VERSION_CODE,
    val minVersionName: String = AppVersionGuard.MIN_SUPPORTED_VERSION_NAME,
    val latestVersion: String = BuildConfig.VERSION_NAME,
    val forceUpdate: Boolean = true,
    val downloadUrl: String = OfficialDownloadSites.OFFICIAL_WEBSITE_URL,
    val githubUrl: String = OfficialDownloadSites.GITHUB_APK_ALL_ANDROID,
    val messageFa: String = "نسخه قبلی برنامه غیرفعال شده است. لطفاً نسخه جدید ۵.۱ پمپ نت محمد را نصب کنید.",
    val isChecking: Boolean = false,
    val isBlocked: Boolean = BuildConfig.VERSION_CODE < AppVersionGuard.MIN_SUPPORTED_VERSION_CODE
)

/**
 * Hard version kill-switch guard.
 * Blocks outdated APK builds both offline (embedded minimum versionCode 510)
 * and dynamically via /api/app-policy so older releases cannot stay connected.
 */
object AppVersionGuard {
    const val MIN_SUPPORTED_VERSION_CODE = 510
    const val MIN_SUPPORTED_VERSION_NAME = "5.1"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(IranResilientDns)
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val _policyState = MutableStateFlow(AppVersionPolicyState())
    val policyState: StateFlow<AppVersionPolicyState> = _policyState.asStateFlow()

    fun isVersionAllowed(
        installedVersionCode: Int,
        minVersionCode: Int,
        forceUpdate: Boolean
    ): Boolean {
        if (!forceUpdate) return true
        return installedVersionCode >= minVersionCode
    }

    suspend fun refreshPolicy(): AppVersionPolicyState = withContext(Dispatchers.IO) {
        val current = _policyState.value
        _policyState.value = current.copy(isChecking = true)

        val endpoints = buildList {
            addAll(OfficialDownloadSites.INTERNAL_TELEMETRY_URLS)
        }

        for (baseUrl in endpoints) {
            val fetched = runCatching {
                val req = Request.Builder()
                    .url("${baseUrl.trimEnd('/')}/api/app-policy")
                    .header("Accept", "application/json")
                    .header("User-Agent", "PompNet-Mohammad-Android/${BuildConfig.VERSION_NAME}")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string().orEmpty()
                    val obj = JSONObject(body)
                    val minCode = maxOf(
                        MIN_SUPPORTED_VERSION_CODE,
                        obj.optInt("minVersionCode", MIN_SUPPORTED_VERSION_CODE)
                    )
                    val minName = obj.optString("minVersionName", MIN_SUPPORTED_VERSION_NAME)
                        .ifBlank { MIN_SUPPORTED_VERSION_NAME }
                    val latest = obj.optString("latestVersion", BuildConfig.VERSION_NAME)
                        .ifBlank { BuildConfig.VERSION_NAME }
                    val force = obj.optBoolean("forceUpdate", true)
                    val dlUrl = obj.optString("downloadUrl", OfficialDownloadSites.OFFICIAL_WEBSITE_URL)
                        .ifBlank { OfficialDownloadSites.OFFICIAL_WEBSITE_URL }
                    val ghUrl = obj.optString("githubUrl", OfficialDownloadSites.GITHUB_APK_ALL_ANDROID)
                        .ifBlank { OfficialDownloadSites.GITHUB_APK_ALL_ANDROID }
                    val msg = obj.optString(
                        "messageFa",
                        "نسخه قبلی برنامه غیرفعال شده است. لطفاً نسخه جدید $latest پمپ نت محمد را نصب کنید."
                    )
                    AppVersionPolicyState(
                        minVersionCode = minCode,
                        minVersionName = minName,
                        latestVersion = latest,
                        forceUpdate = force,
                        downloadUrl = dlUrl,
                        githubUrl = ghUrl,
                        messageFa = msg,
                        isChecking = false,
                        isBlocked = !isVersionAllowed(BuildConfig.VERSION_CODE, minCode, force)
                    )
                }
            }.getOrNull()

            if (fetched != null) {
                _policyState.value = fetched
                return@withContext fetched
            }
        }

        val fallback = current.copy(
            isChecking = false,
            isBlocked = !isVersionAllowed(
                BuildConfig.VERSION_CODE,
                current.minVersionCode.coerceAtLeast(MIN_SUPPORTED_VERSION_CODE),
                true
            )
        )
        _policyState.value = fallback
        fallback
    }
}

@Composable
fun ForceUpdateBlockedScreen(
    policy: AppVersionPolicyState,
    onRetryCheck: () -> Unit
) {
    val context = LocalContext.current
    val palette = PompColors.current
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A0618),
                        Color(0xFF140826),
                        Color(0xFF090412)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.bgCardElevated.copy(alpha = 0.92f))
                .border(1.2.dp, Color(0xFFFF1744).copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PompLogo(size = 84.dp, isGlowing = true)
            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF1744).copy(alpha = 0.16f))
                    .border(1.dp, Color(0xFFFF1744).copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SecurityUpdateWarning,
                    contentDescription = "نیاز به آپدیت اجباری",
                    tint = Color(0xFFFF5252),
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "PompNet Mohammad • پمپ نت محمد",
                color = palette.primaryAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "نسخه قبلی غیرفعال شده است",
                color = palette.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = policy.messageFa,
                color = palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "نسخه فعلی: ${BuildConfig.VERSION_NAME}",
                    color = Color(0xFFFF5252),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "نسخه الزامی: ${policy.minVersionName}",
                    color = palette.accentSuccess,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = { openUrl(policy.downloadUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primaryAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("force_update_website_button")
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("دانلود از pompnet.paroond.ir", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = { openUrl(policy.githubUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.violetAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("force_update_github_button")
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("دانلود مستقیم نسخه ${policy.latestVersion} (گیت‌هاب)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { openUrl(OfficialDownloadSites.GOFILE_ALL_ANDROID) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("force_update_gofile_button")
            ) {
                Text("دانلود پرسرعت از GoFile", color = palette.primaryAccent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onRetryCheck,
                enabled = !policy.isChecking,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("force_update_retry_button")
            ) {
                if (policy.isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.primaryAccent)
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text("بررسی مجدد وضعیت نسخه", color = palette.textPrimary, fontSize = 12.sp)
            }
        }
    }
}
