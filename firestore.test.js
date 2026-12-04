const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_ninja_1";
const BOB_UID = "bob_ninja_2";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function buildValidProfile(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    username: "ShadowKuro",
    playerCode: "FA-102938",
    avatarId: "ninja_classic",
    avatarBgId: "bg_obsidian",
    profileThemeId: "theme_dark_gold",
    usernameColorId: "color_gold",
    nameBadgeId: "badge_none",
    fontStyleId: "font_cinzel",
    coins: 500,
    xp: 1200,
    highestUnlockedLevel: 1,
    totalScore: 0,
    bestScore: 0,
    endlessBestScore: 0,
    bestSurvivalSeconds: 0,
    totalGamesPlayed: 0,
    totalFruitsSliced: 0,
    totalCombos: 0,
    highestCombo: 0,
    totalPlaytimeSeconds: 0,
    equippedBladeId: "classic_katana",
    equippedBackgroundId: "wood_dark",
    vipUnlocked: false,
    adsFreeUnlocked: false,
    unlockedBlades: ["classic_katana"],
    unlockedBackgrounds: ["wood_dark"],
    unlockedAvatars: ["ninja_classic"],
    unlockedProfileThemes: ["theme_dark_gold"],
    unlockedAchievements: [],
    dailyStreak: 0,
    lastDailyClaimDay: "",
    lastSpinDay: "",
    favoriteMode: "Campaign",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID)));
  await assertFails(unauth.collection("leaderboard").where("visibility", "==", "public").get());
});

test("User profile create, partial update, cross-user denial, and shadow field rejection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, now)));

  // Valid partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      coins: 1250,
      xp: 3500,
      highestUnlockedLevel: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read/write
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({ coins: 999999, updatedAt: new Date(Date.now() - 1000) })
  );

  // Reject ghost field & immutable field modification
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      playerCode: "HACKED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User subcollections: level_progress, spin_history, split_matches isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Level progress
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("level_progress").doc("level_1").set({
      levelNumber: 1,
      stars: 3,
      bestScore: 420,
      bestAccuracy: 94,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("level_progress").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("level_progress").get());

  // Spin history
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("spin_history").doc("spin_1").set({
      dateLabel: "2026-12-04",
      rewardLabel: "JACKPOT 2500",
      coinsWon: 2500,
      jackpot: true,
      createdAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("spin_history").get());

  // Split-screen match history
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("split_matches").doc("match_1").set({
      player1Name: "Venkatesh",
      player2Name: "Raju",
      player1Score: 540,
      player2Score: 490,
      player1Combo: 6,
      player2Combo: 5,
      winnerName: "Venkatesh",
      createdAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("split_matches").get());
});

test("Global leaderboard: owner writes own doc, authenticated players query visibility == public, unfiltered fails", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "ShadowKuro",
      avatarId: "ninja_classic",
      rankTitle: "Skilled Ninja",
      totalScore: 18400,
      bestScore: 1420,
      highestUnlockedLevel: 12,
      equippedBladeId: "classic_katana",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered public query succeeds for Bob
  await assertSucceeds(bob.collection("leaderboard").where("visibility", "==", "public").get());
  // Unfiltered list query fails
  await assertFails(bob.collection("leaderboard").get());
  // Bob cannot overwrite Alice's leaderboard document
  await assertFails(
    bob.collection("leaderboard").doc(ALICE_UID).update({
      totalScore: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
