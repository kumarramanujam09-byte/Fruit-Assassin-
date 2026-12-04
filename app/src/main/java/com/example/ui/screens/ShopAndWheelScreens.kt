package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ArenaBackgroundCatalog
import com.example.model.BladeCatalog
import com.example.model.UserProfile
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CyanLaser
import com.example.ui.theme.DojoDarkWood
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.DojoPanelWood
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSand
import com.example.ui.theme.NeonEmerald

@Composable
fun ShopScreen(
    profile: UserProfile,
    initialTab: Int = 0,
    onBuyOrEquipBlade: (String) -> Unit,
    onBuyOrEquipBackground: (String) -> Unit,
    onUnlockPremiumPack: (String) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var pendingCheckout by remember { mutableStateOf<Triple<String, String, String>?>(null) } // id, title, price
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    ScreenHeader("DOJO SHOP", onBack)
                }
                Text("🪙 ${profile.coins}", fontFamily = BungeeFontFamily, color = ImperialGold, fontSize = 15.sp)
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = DojoDarkWood,
                contentColor = ImperialGold
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Blades (18)") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Arenas (10)") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("VIP & Coins") })
            }

            Spacer(Modifier.height(10.dp))

            when (selectedTab) {
                0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(BladeCatalog.allBlades) { blade ->
                        val owned = blade.id in profile.unlockedBlades
                        val equipped = blade.id == profile.equippedBladeId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(DojoDarkWood)
                                .border(
                                    width = if (equipped) 2.dp else 1.dp,
                                    color = if (equipped) NeonEmerald else blade.rarity.badgeColor.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(blade.primaryColor, blade.secondaryColor)))
                                    .border(1.5.dp, blade.glowColor, RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(blade.name, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                    Text(
                                        text = blade.rarity.label,
                                        fontSize = 10.sp,
                                        color = DojoObsidian,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(blade.rarity.badgeColor)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(blade.description, style = MaterialTheme.typography.bodyMedium, color = MutedSand, fontSize = 12.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (blade.usdPrice != null && !owned) {
                                        pendingCheckout = Triple(blade.id, blade.name, blade.usdPrice)
                                    } else {
                                        onBuyOrEquipBlade(blade.id)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = when {
                                        equipped -> NeonEmerald
                                        owned -> BurnishedGold
                                        blade.usdPrice != null -> CyanLaser
                                        else -> ImperialGold
                                    },
                                    contentColor = DojoObsidian
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "EQUIPPED"
                                        owned -> "EQUIP"
                                        blade.usdPrice != null -> blade.usdPrice
                                        else -> "🪙 ${blade.coinPrice}"
                                    },
                                    fontFamily = BungeeFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                1 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ArenaBackgroundCatalog.allBackgrounds) { bg ->
                        val owned = bg.id in profile.unlockedBackgrounds
                        val equipped = bg.id == profile.equippedBackgroundId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(DojoDarkWood)
                                .border(1.5.dp, if (equipped) NeonEmerald else bg.accentColor.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                .padding(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, bg.accentColor, RoundedCornerShape(12.dp))
                            ) {
                                when {
                                    bg.usesWoodTexture -> Image(painterResource(R.drawable.img_wood_arena), bg.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    bg.usesForestTexture -> Image(painterResource(R.drawable.img_forest_arena), bg.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    bg.usesSplashTexture -> Image(painterResource(R.drawable.img_splash_dojo), bg.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else -> Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bg.topColor, bg.bottomColor))))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bg.name, style = MaterialTheme.typography.titleMedium, color = IvoryText)
                                Text(bg.subtitle, style = MaterialTheme.typography.bodyMedium, color = MutedSand, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onBuyOrEquipBackground(bg.id) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (equipped) NeonEmerald else if (owned) BurnishedGold else ImperialGold,
                                    contentColor = DojoObsidian
                                )
                            ) {
                                Text(
                                    text = if (equipped) "EQUIPPED" else if (owned) "EQUIP" else "🪙 ${bg.coinPrice}",
                                    fontFamily = BungeeFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                2 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Image(
                            painter = painterResource(id = R.drawable.img_fruit_showcase),
                            contentDescription = "VIP Premium Showcase",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, ImperialGold, RoundedCornerShape(16.dp))
                        )
                    }
                    val packs = listOf(
                        Triple("ads_free", "Ads-Free VIP Pass (All Ads Removed + Crown)", "$8.99"),
                        Triple("coins_1000", "1,000 Gold Coins Pack", "$9.99"),
                        Triple("coins_2000", "2,000 Gold Coins Pack", "$11.99"),
                        Triple("coins_5000", "Starter Pouch — 5,000 Gold Coins", "$2.99"),
                        Triple("coins_25000", "Mega Dojo Vault — 25,000 Gold Coins", "$4.99")
                    )
                    items(packs) { (id, title, price) ->
                        val active = id == "ads_free" && profile.adsFreeUnlocked
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(DojoPanelWood)
                                .border(1.5.dp, ImperialGold, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = ImperialGold)
                                Text("UPI: kameshkumar9787@okaxis", style = MaterialTheme.typography.bodyMedium, color = MutedSand, fontSize = 12.sp)
                            }
                            Button(
                                onClick = { if (!active) pendingCheckout = Triple(id, title, price) },
                                enabled = !active,
                                colors = ButtonDefaults.buttonColors(containerColor = if (active) NeonEmerald else ImperialGold, contentColor = DojoObsidian)
                            ) {
                                Text(if (active) "ACTIVE" else price, fontFamily = BungeeFontFamily, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingCheckout?.let { (packId, title, price) ->
        AlertDialog(
            onDismissRequest = { pendingCheckout = null },
            containerColor = DojoDarkWood,
            title = { Text(title, color = ImperialGold, fontFamily = CinzelFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Price: $price", color = IvoryText, fontWeight = FontWeight.Bold)
                    Text("Merchant UPI ID: kameshkumar9787@okaxis", color = CyanLaser, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("UPI ID", "kameshkumar9787@okaxis"))
                            onNotify("UPI ID copied: kameshkumar9787@okaxis")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Copy UPI ID", color = ImperialGold)
                    }
                    OutlinedButton(
                        onClick = {
                            val uri = Uri.parse("upi://pay?pa=kameshkumar9787@okaxis&pn=VRP%20Game%20Ltd&tn=${Uri.encode(title)}&cu=INR")
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                .onFailure { onNotify("No UPI app installed on this device.") }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open GPay / UPI App", color = NeonEmerald)
                    }
                    Text(
                        "Preview Note: No automated bank webhook is connected in this AI Studio sandbox. Tap 'Activate Preview Unlock' to test the unlocked item immediately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSand,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUnlockPremiumPack(packId)
                        pendingCheckout = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = DojoObsidian)
                ) {
                    Text("Activate Preview Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCheckout = null }) {
                    Text("Cancel", color = MutedSand)
                }
            }
        )
    }
}
