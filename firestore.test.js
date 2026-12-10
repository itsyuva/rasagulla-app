const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-vijaytv-560b728f-8996-4d5d-9644-7c4dc496a3ef";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function getDb(context) {
  return context.firestore();
}

test("Unauthenticated user cannot read or write watch_history, watchlist, or addons", async () => {
  const unauthDb = getDb(testEnv.unauthenticatedContext());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watch_history").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("addons").get());
});

test("Authenticated user can create, read, update, and delete their own watch_history", async () => {
  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const now = new Date();
  const docRef = aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").doc("ep_bb10_day71");

  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      episodeTitle: "Bigg Boss 10 Tamil | Day 71",
      episodeUrl: "https://www.1tamilcrow.net/bigg-boss-10-tamil-16-11-2026/",
      showTitle: "Bigg Boss 10",
      showUrl: "https://www.1tamilcrow.net/category/bigg-boss-tamil/",
      dateStr: "16-11-2026",
      thumbnailUrl: "https://www.1tamilcrow.net/wp-content/uploads/2026/09/biggboss10-420x237.jpg",
      lastPositionMs: 120000,
      durationMs: 3600000,
      sourceAddon: "rasagulla.vijaytv",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(docRef.get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("watch_history").get());

  await assertSucceeds(
    docRef.update({
      lastPositionMs: 480000,
      updatedAt: new Date(),
    })
  );

  // Reject shadow field injection
  await assertFails(
    docRef.update({
      lastPositionMs: 500000,
      isAdminHack: true,
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(docRef.delete());
});

test("Cross-user isolation: Bob cannot read or modify Alice's watch_history, watchlist, or addons", async () => {
  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const bobDb = getDb(testEnv.authenticatedContext(BOB_UID));
  const now = new Date();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("item_1").set({
      userId: ALICE_UID,
      episodeTitle: "Super Singer Junior 11",
      episodeUrl: "https://www.tamildhool.tech/vijay-tv/vijay-tv-show/super-singer-junior/",
      dateStr: "15-11-2026",
      thumbnailUrl: "https://www.tamildhool.tech/wp-content/uploads/2026/05/ssj11.jpg",
      category: "Vijay TV",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("item_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlist").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("watchlist").doc("item_1").delete());
});

test("Authenticated user can manage their own Rasagulla addons", async () => {
  const aliceDb = getDb(testEnv.authenticatedContext(ALICE_UID));
  const now = new Date();
  const addonRef = aliceDb.collection("users").doc(ALICE_UID).collection("addons").doc("rasagulla_vijaytv");

  await assertSucceeds(
    addonRef.set({
      userId: ALICE_UID,
      name: "Rasagulla Vijay TV Core",
      manifestUrl: "https://rasagulla.internal/vijaytv/manifest.json",
      version: "2.4.0",
      description: "Official Vijay TV & Sony Vizha multi-mirror 1080p stream extractor",
      enabled: true,
      isBuiltIn: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    addonRef.update({
      enabled: false,
      updatedAt: new Date(),
    })
  );
});
