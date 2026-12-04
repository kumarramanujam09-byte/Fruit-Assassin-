package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.campaign.CampaignCatalog
import com.example.model.LevelProgress
import com.example.ui.theme.BungeeFontFamily
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.CrimsonBlade
import com.example.ui.theme.DojoDarkWood
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedSand
import com.example.ui.theme.NeonEmerald

@Composable
fun ChaptersScreen(
    highestUnlockedLevel: Int,
    onSelectChapter: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            ScreenHeader("15 CAMPAIGN CHAPTERS", onBack)
            Spacer(Modifier.height(10.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(CampaignCatalog.chapters) { chap ->
                    val unlocked = highestUnlockedLevel >= chap.startLevel
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Brush.horizontalGradient(listOf(chap.secondaryColor, DojoDarkWood)))
                            .border(1.5.dp, if (unlocked) chap.primaryColor else MutedSand.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                            .clickable(enabled = unlocked) { onSelectChapter(chap.chapterNumber) }
                            .padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CHAPTER ${chap.chapterNumber}: ${chap.title.uppercase()}",
                                fontFamily = CinzelFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (unlocked) chap.primaryColor else MutedSand,
                                fontSize = 15.sp
                            )
                            Text(chap.subtitle, style = MaterialTheme.typography.bodyMedium, color = IvoryText.copy(alpha = 0.85f))
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Levels ${chap.startLevel}–${chap.endLevel} • Final Boss: ${chap.chapterFinalBossName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ImperialGold.copy(alpha = 0.9f),
                                fontSize = 11.sp
                            )
                        }
                        if (!unlocked) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedSand)
                        } else {
                            Text("OPEN →", fontFamily = BungeeFontFamily, fontSize = 12.sp, color = NeonEmerald)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LevelMapScreen(
    initialChapter: Int,
    highestUnlockedLevel: Int,
    levelProgress: Map<Int, LevelProgress>,
    onPlayLevel: (Int) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    var selectedChapter by remember(initialChapter) { mutableIntStateOf(initialChapter.coerceIn(1, 15)) }
    val chapter = CampaignCatalog.getChapter(selectedChapter)
    val levelsInChapter = remember(selectedChapter) {
        (chapter.startLevel..chapter.endLevel).toList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DojoObsidian)
            .safeDrawingPadding()
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            ScreenHeader("LEVEL MAP (1–1500)", onBack)

            // Premium Fruit Cutting Picture above 1500-level grid as requested
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, BurnishedGold, RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_fruit_showcase),
                    contentDescription = "1500 Levels Fruit Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Text(
                        text = "Ch.${chapter.chapterNumber}: ${chapter.title} (Levels ${chapter.startLevel}–${chapter.endLevel})",
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = ImperialGold,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(CampaignCatalog.chapters) { ch ->
                    FilterChip(
                        selected = ch.chapterNumber == selectedChapter,
                        onClick = { selectedChapter = ch.chapterNumber },
                        label = { Text("Ch.${ch.chapterNumber}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ImperialGold,
                            selectedLabelColor = DojoObsidian
                        )
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 68.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(levelsInChapter) { lvl ->
                    val unlocked = lvl <= highestUnlockedLevel
                    val isBoss = lvl % 10 == 0
                    val isFinal = lvl % 100 == 0
                    val stars = levelProgress[lvl]?.stars?.toInt() ?: 0

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .height(74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    isFinal && unlocked -> Color(0xFF4A1220)
                                    isBoss && unlocked -> Color(0xFF3A1C0A)
                                    unlocked -> DojoDarkWood
                                    else -> Color(0xFF171210)
                                }
                            )
                            .border(
                                width = if (isBoss) 2.dp else 1.2.dp,
                                color = when {
                                    !unlocked -> MutedSand.copy(alpha = 0.2f)
                                    isFinal -> CrimsonBlade
                                    isBoss -> ImperialGold
                                    else -> BurnishedGold.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = unlocked) { onPlayLevel(lvl) }
                            .padding(4.dp)
                    ) {
                        if (!unlocked) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedSand.copy(alpha = 0.45f), modifier = Modifier.size(16.dp))
                            Text("$lvl", fontSize = 11.sp, color = MutedSand.copy(alpha = 0.5f))
                        } else {
                            Text(
                                text = if (isFinal) "👑 $lvl" else if (isBoss) "👹 $lvl" else "$lvl",
                                fontFamily = BungeeFontFamily,
                                fontSize = 13.sp,
                                color = if (isBoss) ImperialGold else IvoryText,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                for (s in 1..3) {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (s <= stars) ImperialGold else MutedSand.copy(alpha = 0.22f),
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ImperialGold)
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = title,
            fontFamily = CinzelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = ImperialGold
        )
    }
}
