package com.example

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.GameAudioEngine
import com.example.data.GameRepository
import com.example.data.LocalProgressStore
import com.example.data.SettingsRepository
import com.example.model.UserProfile
import com.example.ui.auth.signOutUser
import com.example.ui.game.GamePlayScreen
import com.example.ui.game.SplitScreenMultiplayerScreen
import com.example.ui.home.AppRoute
import com.example.ui.home.HomeScreen
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.AchievementsAndBadgesScreen
import com.example.ui.screens.ChaptersScreen
import com.example.ui.screens.DailyBonusAndChallengeScreen
import com.example.ui.screens.DailyLuckyWheelScreen
import com.example.ui.screens.GlobalLeaderboardScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.splash.AnimatedSplashScreen
import com.example.ui.theme.CrimsonBlade
import com.example.ui.theme.DojoDarkWood
import com.example.ui.theme.DojoObsidian
import com.example.ui.theme.FruitAssassinTheme
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.IvoryText
import com.example.ui.theme.NeonEmerald
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FruitAssassinTheme {
                FruitAssassinRoot()
            }
        }
    }
}

@Composable
fun FruitAssassinRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioEngine = remember { GameAudioEngine() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!showSplash && audioEngine.bgmEnabled) audioEngine.startBgm()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> audioEngine.stopBgm()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            audioEngine.stopBgm()
        }
    }

    if (showSplash) {
        AnimatedSplashScreen(
            onPrepareAssets = {},
            onEnterGame = {
                audioEngine.playLevelFanfare(true)
                showSplash = false
            }
        )
    } else {
        val user = currentUser
        key(user?.uid ?: "guest") {
            FruitAssassinMainApp(
                currentUserId = user?.uid,
                initialDisplayName = user?.displayName,
                audioEngine = audioEngine,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onSignOut = {
                    audioEngine.stopBgm()
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
private fun FruitAssassinMainApp(
    currentUserId: String?,
    initialDisplayName: String?,
    audioEngine: GameAudioEngine,
    onAuthSuccess: () -> Unit,
    onSignOut: () -> Unit
) {
    val vm: GameViewModel = viewModel(
        key = currentUserId ?: "guest",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GameViewModel(
                    gameRepository = GameRepository(db),
                    localProgressStore = LocalProgressStore(app),
                    settingsRepository = SettingsRepository(app),
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName
                )
            }
        }
    )

    val settings by vm.settings.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val levelProgress by vm.levelProgressState.collectAsStateWithLifecycle()
    val spinHistory by vm.spinHistoryState.collectAsStateWithLifecycle()
    val splitMatches by vm.splitMatchesState.collectAsStateWithLifecycle()
    val leaderboard by vm.globalLeaderboardState.collectAsStateWithLifecycle()
    val toastMsg by vm.toastMessage.collectAsStateWithLifecycle()

    LaunchedEffect(settings.sfxEnabled, settings.bgmEnabled) {
        audioEngine.sfxEnabled = settings.sfxEnabled
        audioEngine.setMusicEnabled(settings.bgmEnabled)
    }

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2400L)
            vm.clearToast()
        }
    }

    // Apply selected app language dynamically to Compose Resources
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current
    val localizedPair = remember(settings.language, baseContext, baseConfig) {
        val locale = Locale.forLanguageTag(settings.language.code)
        Locale.setDefault(locale)
        val cfg = Configuration(baseConfig).apply { setLocale(locale) }
        val ctx: Context = baseContext.createConfigurationContext(cfg)
        cfg to ctx
    }

    var route by remember { mutableStateOf(AppRoute.HOME) }
    var activeLevel by remember { mutableIntStateOf(1) }
    var selectedChapter by remember { mutableIntStateOf(1) }
    var shopInitialTab by remember { mutableIntStateOf(0) }

    CompositionLocalProvider(
        LocalConfiguration provides localizedPair.first,
        LocalContext provides localizedPair.second
    ) {
        Box(modifier = Modifier.fillMaxSize().background(DojoObsidian)) {
            when (val state = profileState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ImperialGold)
                            Spacer(Modifier.height(12.dp))
                            Text("Syncing Dojo Profile...", color = IvoryText)
                        }
                    }
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Unable to sync profile: ${state.message}", color = CrimsonBlade)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onSignOut,
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = DojoObsidian)
                            ) {
                                Text("Continue in Local Mode")
                            }
                        }
                    }
                }
                is UiState.Success<UserProfile> -> {
                    val profile = state.data
                    when (route) {
                        AppRoute.HOME -> HomeScreen(
                            profile = profile,
                            todayKey = vm.todayKey(),
                            onNavigate = { next ->
                                if (next == AppRoute.SHOP) shopInitialTab = 0
                                route = next
                            },
                            onPlayCurrentLevel = { lvl ->
                                activeLevel = lvl
                                route = AppRoute.PLAY_LEVEL
                            },
                            onOpenVipShop = {
                                shopInitialTab = 2
                                route = AppRoute.SHOP
                            }
                        )

                        AppRoute.PLAY_LEVEL -> GamePlayScreen(
                            levelNumber = activeLevel,
                            equippedBladeId = profile.equippedBladeId,
                            equippedBackgroundId = profile.equippedBackgroundId,
                            settings = settings,
                            audioEngine = audioEngine,
                            onMatchFinished = { victory, score, acc, speed, combo, sliced, gold, crit, bossDef, secs ->
                                vm.recordCampaignMatch(activeLevel, victory, score, acc, speed, combo, sliced, gold, crit, bossDef, secs)
                            },
                            onNavigateBack = { route = AppRoute.HOME },
                            onPlayLevel = { nextLvl ->
                                activeLevel = nextLvl
                            }
                        )

                        AppRoute.ENDLESS_DOJO -> GamePlayScreen(
                            levelNumber = null,
                            equippedBladeId = profile.equippedBladeId,
                            equippedBackgroundId = profile.equippedBackgroundId,
                            settings = settings,
                            audioEngine = audioEngine,
                            onMatchFinished = { _, score, acc, speed, combo, sliced, _, crit, _, secs ->
                                vm.recordEndlessMatch(score, acc, speed, combo, sliced, crit, secs)
                            },
                            onNavigateBack = { route = AppRoute.HOME },
                            onPlayLevel = {}
                        )

                        AppRoute.SPLIT_SCREEN -> SplitScreenMultiplayerScreen(
                            equippedBladeId = profile.equippedBladeId,
                            equippedBackgroundId = profile.equippedBackgroundId,
                            matchHistory = splitMatches,
                            audioEngine = audioEngine,
                            onSaveMatch = vm::saveSplitMatch,
                            onNavigateBack = { route = AppRoute.HOME }
                        )

                        AppRoute.CHAPTERS -> ChaptersScreen(
                            highestUnlockedLevel = profile.highestUnlockedLevel.toInt(),
                            onSelectChapter = { ch ->
                                selectedChapter = ch
                                route = AppRoute.LEVEL_MAP
                            },
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.LEVEL_MAP -> LevelMapScreen(
                            initialChapter = selectedChapter,
                            highestUnlockedLevel = profile.highestUnlockedLevel.toInt(),
                            levelProgress = levelProgress,
                            onPlayLevel = { lvl ->
                                activeLevel = lvl
                                route = AppRoute.PLAY_LEVEL
                            },
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.SHOP -> ShopScreen(
                            profile = profile,
                            initialTab = shopInitialTab,
                            onBuyOrEquipBlade = { id ->
                                audioEngine.playCoinChime()
                                vm.buyOrEquipBlade(id)
                            },
                            onBuyOrEquipBackground = { id ->
                                audioEngine.playCoinChime()
                                vm.buyOrEquipBackground(id)
                            },
                            onUnlockPremiumPack = { id ->
                                audioEngine.playCoinChime()
                                vm.unlockPremiumItemDemo(id)
                            },
                            onNotify = vm::showNotice,
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.LUCKY_WHEEL -> DailyLuckyWheelScreen(
                            profile = profile,
                            spinHistory = spinHistory,
                            soundEnabled = settings.sfxEnabled && settings.bgmEnabled,
                            audioEngine = audioEngine,
                            onToggleSound = { enabled ->
                                vm.setSfx(enabled)
                                vm.setBgm(enabled)
                            },
                            onSpinStarted = vm::markLuckySpinStarted,
                            onCollectReward = vm::collectLuckyWheelReward,
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.LEADERBOARD -> GlobalLeaderboardScreen(
                            profile = profile,
                            liveEntries = leaderboard,
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.PROFILE -> ProfileScreen(
                            profile = profile,
                            isSignedIn = currentUserId != null,
                            onUpdateUsername = vm::updateUsername,
                            onBuyOrEquipAvatar = vm::buyOrEquipAvatar,
                            onBuyOrEquipTheme = vm::buyOrEquipProfileTheme,
                            onEquipCosmetic = vm::equipProfileCosmetic,
                            onAuthSuccess = onAuthSuccess,
                            onSignOut = onSignOut,
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.BADGES -> AchievementsAndBadgesScreen("BADGES & ACHIEVEMENTS", profile) { route = AppRoute.HOME }
                        AppRoute.MISSIONS -> AchievementsAndBadgesScreen("NINJA MISSIONS", profile) { route = AppRoute.HOME }

                        AppRoute.DAILY_BONUS -> DailyBonusAndChallengeScreen(
                            isDailyBonus = true,
                            profile = profile,
                            todayKey = vm.todayKey(),
                            onClaimDailyBonus = {
                                audioEngine.playCoinChime()
                                vm.claimDailyBonus()
                            },
                            onPlayChallengeLevel = {},
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.DAILY_CHALLENGE -> DailyBonusAndChallengeScreen(
                            isDailyBonus = false,
                            profile = profile,
                            todayKey = vm.todayKey(),
                            onClaimDailyBonus = {},
                            onPlayChallengeLevel = { lvl ->
                                activeLevel = lvl
                                route = AppRoute.PLAY_LEVEL
                            },
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onSfxChange = vm::setSfx,
                            onBgmChange = vm::setBgm,
                            onHapticsChange = vm::setHaptics,
                            onGraphicsChange = vm::setGraphics,
                            onDifficultyChange = vm::setDifficulty,
                            onLanguageChange = vm::setLanguage,
                            onBack = { route = AppRoute.HOME }
                        )

                        AppRoute.ABOUT_US -> AboutUsScreen(onBack = { route = AppRoute.HOME })
                    }
                }
            }

            // Floating Toast Banner
            toastMsg?.let { msg ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .safeDrawingPadding()
                        .padding(bottom = 24.dp, start = 20.dp, end = 20.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(DojoDarkWood.copy(alpha = 0.95f))
                        .border(1.5.dp, NeonEmerald, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(msg, color = ImperialGold, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
