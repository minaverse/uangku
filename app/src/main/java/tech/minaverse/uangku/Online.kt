package tech.minaverse.uangku

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToLong

// ---------------------------------------------------------------------------
// Online features (manual only, no background work):
//  - update check against GitHub releases for minaverse/uangku
//  - exchange rates for foreign-currency wallets
// Nothing about the user's finances ever leaves the device: the update
// check sends no payload at all, and the rate fetch sends only currency
// codes. Rates and the Canary toggle persist in the meta table.
// ---------------------------------------------------------------------------

/**
 * Channel identity for this tree. When porting:
 *  - Dev:    label "Dev",    prerelease default true
 *  - Canary: label "Canary", prerelease default true
 *  - Stable: label "Stable", prerelease default false
 * The user's toggle (meta [META_INCLUDE_PRERELEASE]) overrides the default.
 */
const val APP_CHANNEL_LABEL = "Stable"
const val APP_UPDATE_INCLUDE_PRERELEASE_DEFAULT = false

const val META_INCLUDE_PRERELEASE = "update_include_prerelease"
const val META_RATES_UPDATED_AT = "online_rates_updated_at"
const val META_RATES_SOURCE = "online_rates_source"

private fun metaRateKey(code: String) = "online_rate_${code.uppercase()}_milli"

/** Open an external link; never crash if no app handles it. */
fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

fun appVersionName(context: Context): String = runCatching {
    @Suppress("DEPRECATION")
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrNull()?.takeIf { it.isNotBlank() } ?: "—"

/** Numeric version parts: "v1.3.0-canary.1" -> [1, 3, 0, 1]. */
private fun versionParts(version: String): List<Int> =
    Regex("""\d+""").findAll(version).map { it.value.toIntOrNull() ?: 0 }.toList()

/** >0 when [candidate] is newer than [current], <0 when older, 0 when equal. */
fun compareVersions(candidate: String, current: String): Int {
    val a = versionParts(candidate)
    val b = versionParts(current)
    for (i in 0 until maxOf(a.size, b.size)) {
        val diff = (a.getOrElse(i) { 0 }) - (b.getOrElse(i) { 0 })
        if (diff != 0) return diff
    }
    return 0
}

private fun httpGetText(url: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "UangKu-Android")
        connection.setRequestProperty("Accept", "application/json")
        val code = connection.responseCode
        if (code !in 200..299) throw IllegalStateException("HTTP $code")
        return connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
            val out = StringBuilder()
            val buffer = CharArray(8192)
            while (true) {
                val read = reader.read(buffer)
                if (read < 0) break
                out.append(buffer, 0, read)
                if (out.length > 2_000_000) throw IllegalStateException("response too large")
            }
            out.toString()
        }
    } finally {
        connection.disconnect()
    }
}

// ------------------------------- update check -------------------------------

data class ReleaseInfo(val tag: String, val htmlUrl: String, val prerelease: Boolean) {
    /** Display label with a leading v: "v1.4.0". */
    val versionLabel: String get() = if (tag.startsWith("v")) tag else "v$tag"
}

private fun releaseFromJson(obj: JSONObject): ReleaseInfo? {
    if (obj.optBoolean("draft", false)) return null
    val tag = obj.optString("tag_name").takeIf { it.isNotBlank() } ?: return null
    val url = obj.optString("html_url").takeIf { it.startsWith("https://github.com/") }
        ?: return null
    return ReleaseInfo(tag, url, obj.optBoolean("prerelease", false))
}

/**
 * Latest release for the channel. [includePrerelease] on = newest release
 * overall (Canary included); off = newest stable release only, via
 * GitHub's /releases/latest which already excludes prereleases and drafts.
 * Blocking: call off the main thread.
 */
fun fetchLatestRelease(includePrerelease: Boolean): ReleaseInfo {
    return if (includePrerelease) {
        val array = JSONArray(
            httpGetText("https://api.github.com/repos/minaverse/uangku/releases?per_page=20")
        )
        (0 until array.length())
            .mapNotNull { array.optJSONObject(it)?.let(::releaseFromJson) }
            .firstOrNull()
            ?: throw IllegalStateException("no release found")
    } else {
        releaseFromJson(
            JSONObject(
                httpGetText("https://api.github.com/repos/minaverse/uangku/releases/latest")
            )
        ) ?: throw IllegalStateException("no release found")
    }
}

// ------------------------------ exchange rates ------------------------------

/** IDR per 1 unit of each code, x1000 (same unit as Wallet.manualRateMilli). */
data class OnlineRates(
    val ratesMilli: Map<String, Long>,
    val updatedAt: Long,
    val source: String
)

private fun ratesFromUsdBase(
    codes: List<String>, rates: JSONObject, source: String
): OnlineRates {
    val idrPerUsd = rates.optDouble("IDR", Double.NaN)
    require(idrPerUsd.isFinite() && idrPerUsd > 0.0) { "IDR rate missing" }
    val out = mutableMapOf<String, Long>()
    for (code in codes) {
        val idrPerUnit = if (code == "USD") {
            idrPerUsd
        } else {
            val perUsd = rates.optDouble(code, Double.NaN)
            require(perUsd.isFinite() && perUsd > 0.0) { "$code rate missing" }
            idrPerUsd / perUsd
        }
        val milli = (idrPerUnit * 1000.0).roundToLong()
        require(milli in 1L..1_000_000_000_000L) { "$code rate out of range" }
        out[code] = milli
    }
    return OnlineRates(out, System.currentTimeMillis(), source)
}

/**
 * Fetch IDR rates for [codes] (foreign currencies only). Frankfurter
 * (ECB reference rates, no key) first, ExchangeRate-API open endpoint as
 * fallback. Only currency codes are sent. Blocking: call off main thread.
 */
fun fetchOnlineRates(codes: Collection<String>): OnlineRates {
    val wanted = codes.map { it.uppercase() }.filter { it != "IDR" }.distinct()
    require(wanted.isNotEmpty()) { "no foreign currency" }
    val frankfurterError = try {
        val symbols = (listOf("IDR") + wanted.filter { it != "USD" }).joinToString(",")
        val json = JSONObject(
            httpGetText("https://api.frankfurter.dev/v1/latest?base=USD&symbols=$symbols")
        )
        return ratesFromUsdBase(wanted, json.getJSONObject("rates"), "Frankfurter")
    } catch (e: Exception) {
        e
    }
    try {
        val json = JSONObject(httpGetText("https://open.er-api.com/v6/latest/USD"))
        if (json.optString("result") != "success") {
            throw IllegalStateException("ExchangeRate-API result not success")
        }
        return ratesFromUsdBase(wanted, json.getJSONObject("rates"), "ExchangeRate-API")
    } catch (e: Exception) {
        e.addSuppressed(frankfurterError)
        throw e
    }
}

/** Stored online rate (milli) for [code], or null if never fetched. */
fun storedOnlineRateMilli(store: Store, code: String): Long? =
    store.getMeta(metaRateKey(code))?.toLongOrNull()?.takeIf { it > 0L }

fun storedOnlineRates(store: Store, codes: Collection<String>): Map<String, Long> =
    codes.map { it.uppercase() }.distinct()
        .mapNotNull { code -> storedOnlineRateMilli(store, code)?.let { code to it } }
        .toMap()

/** Persist fetched rates + timestamp + source in meta. */
fun saveOnlineRates(store: Store, rates: OnlineRates) {
    rates.ratesMilli.forEach { (code, milli) ->
        store.setMeta(metaRateKey(code), milli.toString())
    }
    store.setMeta(META_RATES_UPDATED_AT, rates.updatedAt.toString())
    store.setMeta(META_RATES_SOURCE, rates.source)
}

/**
 * Explicit "Perbarui Kurs Online": overwrite the rate of every foreign
 * wallet with the fetched online rate. Manual edits are only overwritten
 * by this explicit action, never automatically.
 */
fun applyOnlineRatesToWallets(store: Store, wallets: List<Wallet>, rates: OnlineRates) {
    wallets.forEach { wallet ->
        val milli = rates.ratesMilli[wallet.currency.uppercase()] ?: return@forEach
        if (wallet.manualRateMilli != milli) {
            store.updateWallet(
                wallet.id, wallet.name, wallet.icon, wallet.initialBalance,
                wallet.currency, milli
            )
        }
    }
}

// ------------------------------ About sheet ---------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutUangKuSheet(controller: Controller, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val s = LocalStrings.current
    val context = LocalContext.current
    val version = remember { appVersionName(context) }
    var includePrerelease by remember {
        mutableStateOf(
            when (controller.store.getMeta(META_INCLUDE_PRERELEASE)) {
                "1" -> true
                "0" -> false
                else -> APP_UPDATE_INCLUDE_PRERELEASE_DEFAULT
            }
        )
    }
    var checking by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var release by remember { mutableStateOf<ReleaseInfo?>(null) }
    var checkNonce by remember { mutableIntStateOf(0) }

    // Auto-check on open and whenever the Canary toggle flips / retry taps.
    LaunchedEffect(includePrerelease, checkNonce) {
        val requestedPrerelease = includePrerelease
        val requestedNonce = checkNonce
        checking = true
        failed = false
        Thread {
            val result = runCatching { fetchLatestRelease(requestedPrerelease) }
            Handler(Looper.getMainLooper()).post {
                // Ignore stale answers if the toggle moved on meanwhile.
                if (includePrerelease == requestedPrerelease && checkNonce == requestedNonce) {
                    checking = false
                    release = result.getOrNull()
                    failed = result.isFailure
                }
            }
        }.start()
    }

    val update = release?.takeIf { compareVersions(it.tag, version) > 0 }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = p.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(p.textMuted.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = sheetMaxHeight())
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 18.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(PrimaryGradient),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.uangku_icon_foreground),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.size(84.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "UangKu", fontSize = 25.sp, fontWeight = FontWeight.ExtraBold,
                color = p.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "$version · $APP_CHANNEL_LABEL",
                color = p.textSecondary, fontSize = 14.sp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                s.aboutDescription,
                color = p.textSecondary, fontSize = 14.sp, lineHeight = 21.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            when {
                checking -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = p.primary, strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(s.checkingUpdate, color = p.textSecondary, fontSize = 14.sp)
                }
                failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        s.updateCheckFailed, color = p.danger, fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    GradientButton(
                        s.checkUpdate, icon = AppIcons.Refresh,
                        onClick = { checkNonce++ }
                    )
                }
                update != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(p.successSoft)
                            .border(1.dp, p.success.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            s.updateAvailable(update.versionLabel),
                            color = p.success, fontWeight = FontWeight.Bold, fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        s.downloadVersion(update.versionLabel),
                        icon = AppIcons.Download,
                        onClick = { openExternalUrl(context, update.htmlUrl) }
                    )
                }
                else -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(p.successSoft)
                        .border(1.dp, p.success.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable { checkNonce++ }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Check, contentDescription = null,
                        tint = p.success, modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        s.upToDate, color = p.success,
                        fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = AppIcons.Refresh, contentDescription = s.checkUpdate,
                        tint = p.success, modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.surfaceVariant)
                    .border(1.dp, p.border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        s.includeCanary, fontWeight = FontWeight.Bold,
                        color = p.textPrimary, fontSize = 14.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        s.includeCanaryHint, color = p.textSecondary,
                        fontSize = 12.sp, lineHeight = 17.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = includePrerelease,
                    onCheckedChange = { enabled ->
                        includePrerelease = enabled
                        controller.store.setMeta(
                            META_INCLUDE_PRERELEASE, if (enabled) "1" else "0"
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = p.primary
                    )
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                AboutLinkButton(
                    icon = AppIcons.Github, iconTint = p.textPrimary,
                    label = s.githubLabel, modifier = Modifier.weight(1f)
                ) { openExternalUrl(context, "https://github.com/minaverse/uangku") }
                AboutLinkButton(
                    icon = AppIcons.Globe, iconTint = p.primary,
                    label = s.websiteLabel, modifier = Modifier.weight(1f)
                ) { openExternalUrl(context, "https://minaverse.tech") }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "github.com/minaverse/uangku · minaverse.tech",
                color = p.textMuted, fontSize = 12.sp, textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AboutLinkButton(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Row(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(p.surfaceVariant)
            .border(1.dp, p.border, RoundedCornerShape(17.dp))
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon, contentDescription = null,
            tint = iconTint, modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.Bold, color = p.textPrimary, fontSize = 15.sp)
    }
}
