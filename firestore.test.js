const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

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

test("Unauthenticated user cannot read or write profiles, leaderboard, or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rooms").doc("ABCD").get());
});

test("Owner can create and update PlayerProfile with breedStars, pity, and arena", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      coins: 220,
      unlockedBreedIds: ["pula"],
      breedStars: { pula: 1 },
      selectedP1BreedId: "pula",
      selectedP2BreedId: "ginto",
      selectedArenaId: "sunset",
      totalWins: 0,
      onlineWins: 0,
      onlineLosses: 0,
      eggsHatched: 0,
      eggPityCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      breedStars: { pula: 2, ginto: 1 },
      eggPityCount: 4,
      selectedArenaId: "cyber",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user profile access and invalid arena values are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      coins: 500,
      unlockedBreedIds: ["pula"],
      selectedP1BreedId: "pula",
      selectedP2BreedId: "ginto",
      totalWins: 2,
      eggsHatched: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      coins: 100,
      unlockedBreedIds: ["pula"],
      selectedP1BreedId: "pula",
      selectedP2BreedId: "ginto",
      selectedArenaId: "lava_invalid",
      totalWins: 0,
      eggsHatched: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Leaderboard allows signed-in reads and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      trophies: 180,
      onlineWins: 3,
      totalWins: 5,
      favoriteBreedId: "tala",
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("leaderboard").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      trophies: 9999,
      updatedAt: now,
    })
  );
});

test("Real-time PvP room lifecycle enforces host/guest ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const now = new Date(Date.now() - 1000);

  // Invalid lowercase room code rejected
  await assertFails(
    aliceDb.collection("rooms").doc("abcd").set({
      roomCode: "abcd",
      hostUid: ALICE_UID,
      hostName: "Alice",
      hostBreedId: "pula",
      guestUid: "",
      guestName: "",
      guestBreedId: "",
      arenaId: "sunset",
      status: "waiting",
      winnerUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Host creates room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("FIRE").set({
      roomCode: "FIRE",
      hostUid: ALICE_UID,
      hostName: "Alice",
      hostBreedId: "pula",
      guestUid: "",
      guestName: "",
      guestBreedId: "",
      arenaId: "bamboo",
      status: "waiting",
      winnerUid: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc("FIRE").update({
      guestUid: BOB_UID,
      guestName: "Bob",
      guestBreedId: "kidlat",
      status: "active",
      updatedAt: now,
    })
  );

  // Charlie cannot hijack Bob's room slot
  await assertFails(
    charlieDb.collection("rooms").doc("FIRE").update({
      guestUid: CHARLIE_UID,
      guestName: "Charlie",
      guestBreedId: "anino",
      status: "active",
      updatedAt: now,
    })
  );

  // Host & Guest can each update their own state slice
  await assertSucceeds(
    aliceDb.collection("rooms").doc("FIRE").update({
      hostState: { x: -2.0, y: 0.0, z: 0.0, hp: 90.0, seq: 1 },
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("FIRE").update({
      guestState: { x: 2.0, y: 0.0, z: 0.0, hp: 85.0, seq: 1 },
      updatedAt: now,
    })
  );

  // Guest cannot overwrite hostState or delete the room
  await assertFails(
    bobDb.collection("rooms").doc("FIRE").update({
      hostState: { x: 0.0, y: 0.0, z: 0.0, hp: 0.0, seq: 99 },
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("rooms").doc("FIRE").delete());
  await assertSucceeds(aliceDb.collection("rooms").doc("FIRE").delete());
});
