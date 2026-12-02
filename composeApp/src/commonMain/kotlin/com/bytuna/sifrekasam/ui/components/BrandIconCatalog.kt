package com.bytuna.sifrekasam.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bytuna.sifrekasam.model.VaultEntry
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import sifrekasam.composeapp.generated.resources.Res
import sifrekasam.composeapp.generated.resources.brand_akbank
import sifrekasam.composeapp.generated.resources.brand_albaraka
import sifrekasam.composeapp.generated.resources.brand_amazon
import sifrekasam.composeapp.generated.resources.brand_apple
import sifrekasam.composeapp.generated.resources.brand_discord
import sifrekasam.composeapp.generated.resources.brand_edevlet
import sifrekasam.composeapp.generated.resources.brand_enpara
import sifrekasam.composeapp.generated.resources.brand_facebook
import sifrekasam.composeapp.generated.resources.brand_garanti
import sifrekasam.composeapp.generated.resources.brand_github
import sifrekasam.composeapp.generated.resources.brand_google
import sifrekasam.composeapp.generated.resources.brand_gspara
import sifrekasam.composeapp.generated.resources.brand_halkbank
import sifrekasam.composeapp.generated.resources.brand_hepsiburada
import sifrekasam.composeapp.generated.resources.brand_instagram
import sifrekasam.composeapp.generated.resources.brand_isbank
import sifrekasam.composeapp.generated.resources.brand_kuveytturk
import sifrekasam.composeapp.generated.resources.brand_linkedin
import sifrekasam.composeapp.generated.resources.brand_microsoft
import sifrekasam.composeapp.generated.resources.brand_netflix
import sifrekasam.composeapp.generated.resources.brand_papara
import sifrekasam.composeapp.generated.resources.brand_qnb
import sifrekasam.composeapp.generated.resources.brand_sahibinden
import sifrekasam.composeapp.generated.resources.brand_spotify
import sifrekasam.composeapp.generated.resources.brand_steam
import sifrekasam.composeapp.generated.resources.brand_teb
import sifrekasam.composeapp.generated.resources.brand_telegram
import sifrekasam.composeapp.generated.resources.brand_tiktok
import sifrekasam.composeapp.generated.resources.brand_trendyol
import sifrekasam.composeapp.generated.resources.brand_turkiyefinans
import sifrekasam.composeapp.generated.resources.brand_vakifbank
import sifrekasam.composeapp.generated.resources.brand_whatsapp
import sifrekasam.composeapp.generated.resources.brand_x
import sifrekasam.composeapp.generated.resources.brand_yapikredi
import sifrekasam.composeapp.generated.resources.brand_youtube
import sifrekasam.composeapp.generated.resources.brand_ziraat

data class BrandSpec(
    val id: String,
    val displayName: String,
    val keywords: List<String>,
    val primaryColor: Color,
    val secondaryColor: Color = primaryColor,
    val badgeText: String,
    val androidPackages: List<String> = emptyList(),
    val fallbackUrl: String = "",
    val drawableRes: DrawableResource? = null
)

object BrandIconCatalog {
    val brands: List<BrandSpec> = listOf(
        // --- Türk Bankaları ve Fintek ---
        BrandSpec(
            id = "garanti",
            displayName = "Garanti BBVA",
            keywords = listOf("garanti", "bbva", "garantibbva", "cepsubesi"),
            primaryColor = Color(0xFF00854A),
            secondaryColor = Color(0xFF64A70B),
            badgeText = "G",
            androidPackages = listOf("com.garanti.cepsubesi"),
            fallbackUrl = "https://www.garantibbva.com.tr",
            drawableRes = Res.drawable.brand_garanti
        ),
        BrandSpec(
            id = "ziraat",
            displayName = "Ziraat Bankası",
            keywords = listOf("ziraat", "ziraatbank", "ziraatmobil"),
            primaryColor = Color(0xFFE30613),
            secondaryColor = Color(0xFFB3000B),
            badgeText = "Z",
            androidPackages = listOf("com.ziraat.ziraatmobil"),
            fallbackUrl = "https://bireysel.ziraatbank.com.tr",
            drawableRes = Res.drawable.brand_ziraat
        ),
        BrandSpec(
            id = "isbank",
            displayName = "İş Bankası",
            keywords = listOf("isbank", "is bankasi", "iscep", "isbankasi"),
            primaryColor = Color(0xFF003B7E),
            secondaryColor = Color(0xFF005EB8),
            badgeText = "İŞ",
            androidPackages = listOf("com.pozitron.iscep", "com.pozitif.isbankasi"),
            fallbackUrl = "https://www.isbank.com.tr",
            drawableRes = Res.drawable.brand_isbank
        ),
        BrandSpec(
            id = "yapikredi",
            displayName = "Yapı Kredi",
            keywords = listOf("yapikredi", "yapi kredi", "ykb", "worldcard"),
            primaryColor = Color(0xFF004990),
            secondaryColor = Color(0xFF0072CE),
            badgeText = "YK",
            androidPackages = listOf("com.ykb.android"),
            fallbackUrl = "https://www.yapikredi.com.tr",
            drawableRes = Res.drawable.brand_yapikredi
        ),
        BrandSpec(
            id = "akbank",
            displayName = "Akbank",
            keywords = listOf("akbank", "axess", "tosla"),
            primaryColor = Color(0xFFDC0005),
            secondaryColor = Color(0xFF9E0004),
            badgeText = "A",
            androidPackages = listOf("com.akbank.android.apps.akbank_direkt"),
            fallbackUrl = "https://www.akbank.com",
            drawableRes = Res.drawable.brand_akbank
        ),
        BrandSpec(
            id = "halkbank",
            displayName = "Halkbank",
            keywords = listOf("halkbank", "halk bank", "paraf"),
            primaryColor = Color(0xFF005BAA),
            secondaryColor = Color(0xFF008FD5),
            badgeText = "HB",
            androidPackages = listOf("com.tmobtech.halkbank"),
            fallbackUrl = "https://www.halkbank.com.tr",
            drawableRes = Res.drawable.brand_halkbank
        ),
        BrandSpec(
            id = "vakifbank",
            displayName = "VakıfBank",
            keywords = listOf("vakifbank", "vakif bank", "vakif"),
            primaryColor = Color(0xFFE5A100),
            secondaryColor = Color(0xFF1F2937),
            badgeText = "VB",
            androidPackages = listOf("com.vakifbank.mobile"),
            fallbackUrl = "https://www.vakifbank.com.tr",
            drawableRes = Res.drawable.brand_vakifbank
        ),
        BrandSpec(
            id = "qnb",
            displayName = "QNB Finansbank",
            keywords = listOf("qnb", "qnbfinansbank", "qnb finans", "finansbank", "cardfinans"),
            primaryColor = Color(0xFF5C068C),
            secondaryColor = Color(0xFF8C1D82),
            badgeText = "QNB",
            androidPackages = listOf("com.qnbfinansbank.gsbanking", "com.finansbank.mobile.cepsube"),
            fallbackUrl = "https://www.qnb.com.tr",
            drawableRes = Res.drawable.brand_qnb
        ),
        BrandSpec(
            id = "enpara",
            displayName = "Enpara",
            keywords = listOf("enpara"),
            primaryColor = Color(0xFF8E24AA),
            secondaryColor = Color(0xFFD81B60),
            badgeText = "EN",
            androidPackages = listOf("com.finansbank.enpara"),
            fallbackUrl = "https://www.enpara.com",
            drawableRes = Res.drawable.brand_enpara
        ),
        BrandSpec(
            id = "denizbank",
            displayName = "DenizBank",
            keywords = listOf("denizbank", "deniz bank", "mobildeniz"),
            primaryColor = Color(0xFF00529B),
            secondaryColor = Color(0xFF0088CE),
            badgeText = "DB",
            androidPackages = listOf("com.intertech.mobilemoneytransfer.activity", "com.denizbank.mobildeniz"),
            fallbackUrl = "https://www.denizbank.com"
        ),
        BrandSpec(
            id = "teb",
            displayName = "TEB",
            keywords = listOf("teb", "cepteteb"),
            primaryColor = Color(0xFF007A33),
            secondaryColor = Color(0xFF00A651),
            badgeText = "TEB",
            androidPackages = listOf("com.teb"),
            fallbackUrl = "https://www.teb.com.tr",
            drawableRes = Res.drawable.brand_teb
        ),
        BrandSpec(
            id = "kuveytturk",
            displayName = "Kuveyt Türk",
            keywords = listOf("kuveytturk", "kuveyt turk", "kuveyt"),
            primaryColor = Color(0xFF006847),
            secondaryColor = Color(0xFF009A66),
            badgeText = "KT",
            androidPackages = listOf("com.kuveytturk.mobil"),
            fallbackUrl = "https://www.kuveytturk.com.tr",
            drawableRes = Res.drawable.brand_kuveytturk
        ),
        BrandSpec(
            id = "albaraka",
            displayName = "Albaraka Türk",
            keywords = listOf("albaraka"),
            primaryColor = Color(0xFFEA5B0C),
            secondaryColor = Color(0xFFB93E00),
            badgeText = "AB",
            androidPackages = listOf("com.albarakaturk.mobil"),
            fallbackUrl = "https://www.albaraka.com.tr",
            drawableRes = Res.drawable.brand_albaraka
        ),
        BrandSpec(
            id = "turkiyefinans",
            displayName = "Türkiye Finans",
            keywords = listOf("turkiyefinans", "turkiye finans"),
            primaryColor = Color(0xFF00829B),
            secondaryColor = Color(0xFF005B70),
            badgeText = "TF",
            androidPackages = listOf("com.turkiyefinans.mobil"),
            fallbackUrl = "https://www.turkiyefinans.com.tr",
            drawableRes = Res.drawable.brand_turkiyefinans
        ),
        BrandSpec(
            id = "papara",
            displayName = "Papara",
            keywords = listOf("papara"),
            primaryColor = Color(0xFF1E1E24),
            secondaryColor = Color(0xFF7C3AED),
            badgeText = "P",
            androidPackages = listOf("com.mobillium.papara"),
            fallbackUrl = "https://www.papara.com",
            drawableRes = Res.drawable.brand_papara
        ),
        BrandSpec(
            id = "gspara",
            displayName = "GS Para",
            keywords = listOf("gs para", "gspara", "gsplus", "gs plus", "galatasaray"),
            primaryColor = Color(0xFFA90432),
            secondaryColor = Color(0xFFFDB912),
            badgeText = "GS",
            androidPackages = listOf("com.gsplus.GSPlus"),
            fallbackUrl = "https://www.gspara.com.tr",
            drawableRes = Res.drawable.brand_gspara
        ),

        // --- Sosyal Medya & İletişim ---
        BrandSpec(
            id = "instagram",
            displayName = "Instagram",
            keywords = listOf("instagram", "insta"),
            primaryColor = Color(0xFFE1306C),
            secondaryColor = Color(0xFFF77737),
            badgeText = "IG",
            androidPackages = listOf("com.instagram.android"),
            fallbackUrl = "https://www.instagram.com",
            drawableRes = Res.drawable.brand_instagram
        ),
        BrandSpec(
            id = "x",
            displayName = "X (Twitter)",
            keywords = listOf("twitter", "x.com", " x "),
            primaryColor = Color(0xFF111827),
            secondaryColor = Color(0xFF374151),
            badgeText = "X",
            androidPackages = listOf("com.twitter.android"),
            fallbackUrl = "https://x.com",
            drawableRes = Res.drawable.brand_x
        ),
        BrandSpec(
            id = "youtube",
            displayName = "YouTube",
            keywords = listOf("youtube", "youtu.be"),
            primaryColor = Color(0xFFFF0000),
            secondaryColor = Color(0xFFCC0000),
            badgeText = "YT",
            androidPackages = listOf("com.google.android.youtube"),
            fallbackUrl = "https://www.youtube.com",
            drawableRes = Res.drawable.brand_youtube
        ),
        BrandSpec(
            id = "facebook",
            displayName = "Facebook",
            keywords = listOf("facebook", "fb.com"),
            primaryColor = Color(0xFF1877F2),
            secondaryColor = Color(0xFF0E5AC0),
            badgeText = "f",
            androidPackages = listOf("com.facebook.katana"),
            fallbackUrl = "https://www.facebook.com",
            drawableRes = Res.drawable.brand_facebook
        ),
        BrandSpec(
            id = "linkedin",
            displayName = "LinkedIn",
            keywords = listOf("linkedin"),
            primaryColor = Color(0xFF0A66C2),
            secondaryColor = Color(0xFF004182),
            badgeText = "in",
            androidPackages = listOf("com.linkedin.android"),
            fallbackUrl = "https://www.linkedin.com",
            drawableRes = Res.drawable.brand_linkedin
        ),
        BrandSpec(
            id = "tiktok",
            displayName = "TikTok",
            keywords = listOf("tiktok"),
            primaryColor = Color(0xFF111827),
            secondaryColor = Color(0xFFEE1D52),
            badgeText = "TT",
            androidPackages = listOf("com.zhiliaoapp.musically"),
            fallbackUrl = "https://www.tiktok.com",
            drawableRes = Res.drawable.brand_tiktok
        ),
        BrandSpec(
            id = "whatsapp",
            displayName = "WhatsApp",
            keywords = listOf("whatsapp"),
            primaryColor = Color(0xFF25D366),
            secondaryColor = Color(0xFF128C7E),
            badgeText = "WA",
            androidPackages = listOf("com.whatsapp"),
            fallbackUrl = "https://web.whatsapp.com",
            drawableRes = Res.drawable.brand_whatsapp
        ),
        BrandSpec(
            id = "telegram",
            displayName = "Telegram",
            keywords = listOf("telegram", "t.me"),
            primaryColor = Color(0xFF0088CC),
            secondaryColor = Color(0xFF229ED9),
            badgeText = "TG",
            androidPackages = listOf("org.telegram.messenger"),
            fallbackUrl = "https://web.telegram.org",
            drawableRes = Res.drawable.brand_telegram
        ),
        BrandSpec(
            id = "discord",
            displayName = "Discord",
            keywords = listOf("discord"),
            primaryColor = Color(0xFF5865F2),
            secondaryColor = Color(0xFF404EED),
            badgeText = "DC",
            androidPackages = listOf("com.discord"),
            fallbackUrl = "https://discord.com",
            drawableRes = Res.drawable.brand_discord
        ),

        // --- Popüler Siteler ve Servisler ---
        BrandSpec(
            id = "google",
            displayName = "Google / Gmail",
            keywords = listOf("google", "gmail"),
            primaryColor = Color(0xFF4285F4),
            secondaryColor = Color(0xFFEA4335),
            badgeText = "G",
            androidPackages = listOf("com.google.android.gm"),
            fallbackUrl = "https://accounts.google.com",
            drawableRes = Res.drawable.brand_google
        ),
        BrandSpec(
            id = "github",
            displayName = "GitHub",
            keywords = listOf("github"),
            primaryColor = Color(0xFF24292F),
            secondaryColor = Color(0xFF4B5563),
            badgeText = "GH",
            androidPackages = listOf("com.github.android"),
            fallbackUrl = "https://github.com",
            drawableRes = Res.drawable.brand_github
        ),
        BrandSpec(
            id = "microsoft",
            displayName = "Microsoft",
            keywords = listOf("microsoft", "outlook", "hotmail", "live.com", "office"),
            primaryColor = Color(0xFF0078D4),
            secondaryColor = Color(0xFF005A9E),
            badgeText = "MS",
            androidPackages = listOf("com.microsoft.office.outlook"),
            fallbackUrl = "https://login.live.com",
            drawableRes = Res.drawable.brand_microsoft
        ),
        BrandSpec(
            id = "apple",
            displayName = "Apple / iCloud",
            keywords = listOf("apple", "icloud"),
            primaryColor = Color(0xFF1F2937),
            secondaryColor = Color(0xFF4B5563),
            badgeText = "AP",
            fallbackUrl = "https://www.icloud.com",
            drawableRes = Res.drawable.brand_apple
        ),
        BrandSpec(
            id = "netflix",
            displayName = "Netflix",
            keywords = listOf("netflix"),
            primaryColor = Color(0xFFE50914),
            secondaryColor = Color(0xFFB20710),
            badgeText = "N",
            androidPackages = listOf("com.netflix.mediaclient"),
            fallbackUrl = "https://www.netflix.com",
            drawableRes = Res.drawable.brand_netflix
        ),
        BrandSpec(
            id = "spotify",
            displayName = "Spotify",
            keywords = listOf("spotify"),
            primaryColor = Color(0xFF1DB954),
            secondaryColor = Color(0xFF15883E),
            badgeText = "SP",
            androidPackages = listOf("com.spotify.music"),
            fallbackUrl = "https://open.spotify.com",
            drawableRes = Res.drawable.brand_spotify
        ),
        BrandSpec(
            id = "steam",
            displayName = "Steam",
            keywords = listOf("steam", "steampowered"),
            primaryColor = Color(0xFF1B2838),
            secondaryColor = Color(0xFF2A475E),
            badgeText = "ST",
            androidPackages = listOf("com.valvesoftware.android.steam.community"),
            fallbackUrl = "https://store.steampowered.com",
            drawableRes = Res.drawable.brand_steam
        ),
        BrandSpec(
            id = "amazon",
            displayName = "Amazon",
            keywords = listOf("amazon", "aws"),
            primaryColor = Color(0xFFFF9900),
            secondaryColor = Color(0xFF232F3E),
            badgeText = "AZ",
            androidPackages = listOf("com.amazon.mShop.android.shopping"),
            fallbackUrl = "https://www.amazon.com.tr",
            drawableRes = Res.drawable.brand_amazon
        ),
        BrandSpec(
            id = "edevlet",
            displayName = "e-Devlet",
            keywords = listOf("edevlet", "e-devlet", "turkiye.gov"),
            primaryColor = Color(0xFFE30A17),
            secondaryColor = Color(0xFFB8000B),
            badgeText = "eD",
            androidPackages = listOf("tr.gov.turkiye.edevlet.kapisi"),
            fallbackUrl = "https://giris.turkiye.gov.tr",
            drawableRes = Res.drawable.brand_edevlet
        ),
        BrandSpec(
            id = "trendyol",
            displayName = "Trendyol",
            keywords = listOf("trendyol"),
            primaryColor = Color(0xFFF27A1A),
            secondaryColor = Color(0xFFD95E00),
            badgeText = "TY",
            androidPackages = listOf("trendyol.com"),
            fallbackUrl = "https://www.trendyol.com",
            drawableRes = Res.drawable.brand_trendyol
        ),
        BrandSpec(
            id = "hepsiburada",
            displayName = "Hepsiburada",
            keywords = listOf("hepsiburada"),
            primaryColor = Color(0xFFFF6000),
            secondaryColor = Color(0xFFD64F00),
            badgeText = "HB",
            androidPackages = listOf("com.pozitron.hepsiburada"),
            fallbackUrl = "https://www.hepsiburada.com",
            drawableRes = Res.drawable.brand_hepsiburada
        ),
        BrandSpec(
            id = "sahibinden",
            displayName = "Sahibinden",
            keywords = listOf("sahibinden"),
            primaryColor = Color(0xFFFFE800),
            secondaryColor = Color(0xFF1F2937),
            badgeText = "S",
            androidPackages = listOf("com.sahibinden"),
            fallbackUrl = "https://www.sahibinden.com",
            drawableRes = Res.drawable.brand_sahibinden
        )
    )

    fun resolve(entry: VaultEntry): BrandSpec? {
        val raw = "${entry.title} ${entry.bankName} ${entry.url}"
        val haystack = normalizeForMatch(raw)
        if (haystack.isBlank()) return null

        val tokens = haystack.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

        var bestBrand: BrandSpec? = null
        var bestScore = 0

        for (spec in brands) {
            var specScore = 0
            for (kw in spec.keywords) {
                val normKw = normalizeForMatch(kw).trim()
                if (normKw.isEmpty()) continue

                val score = when {
                    !normKw.contains(" ") && tokens.any { it == normKw } -> 100 + normKw.length
                    Regex("(^|[^a-z0-9])${Regex.escape(normKw)}([^a-z0-9]|$)").containsMatchIn(haystack) ->
                        90 + normKw.length
                    normKw.length >= 4 && haystack.contains(normKw) -> 50 + normKw.length
                    else -> 0
                }
                if (score > specScore) specScore = score
            }
            if (specScore > bestScore) {
                bestScore = specScore
                bestBrand = spec
            }
        }
        return bestBrand
    }

    private fun normalizeForMatch(input: String): String = input.lowercase()
        .replace('ı', 'i')
        .replace('ğ', 'g')
        .replace('ü', 'u')
        .replace('ş', 's')
        .replace('ö', 'o')
        .replace('ç', 'c')
}

@Composable
fun BrandAvatar(
    entry: VaultEntry,
    fallbackIcon: ImageVector,
    fallbackTint: Color,
    modifier: Modifier = Modifier
) {
    val brand = BrandIconCatalog.resolve(entry)
    if (brand == null) {
        Box(
            modifier = modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(fallbackTint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(fallbackIcon, contentDescription = null, tint = fallbackTint)
        }
        return
    }

    val res = brand.drawableRes
    if (res != null) {
        Box(
            modifier = modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.96f))
                .border(1.5.dp, brand.primaryColor.copy(alpha = 0.45f), CircleShape)
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(res),
                contentDescription = brand.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        val bgBrush = Brush.linearGradient(listOf(brand.primaryColor, brand.secondaryColor))
        Box(
            modifier = modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(bgBrush)
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = brand.badgeText,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (brand.badgeText.length >= 3) 12.sp else 15.sp,
                letterSpacing = (-0.5).sp
            )
        }
    }
}
