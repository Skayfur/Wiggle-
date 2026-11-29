const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_artist_1";
const BOB_UID = "bob_artist_2";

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

test("Unauthenticated user: cannot read or write wheels or practices", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("wheels").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("wheels").doc("wheel_1").set({
      userId: ALICE_UID,
      title: "Anatomía",
      category: "ANATOMY",
      words: ["Manos", "Escorzo"],
      paletteKey: "TERRACOTTA",
      spinCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("practices").get());
});

test("Authenticated owner: valid ArtistWheel create, partial edit, spin increment, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const wheelRef = aliceDb.collection("users").doc(ALICE_UID).collection("wheels").doc("wheel_1");

  // Create matching Kotlin toCreateMap (no @DocumentId `id` field)
  await assertSucceeds(
    wheelRef.set({
      userId: ALICE_UID,
      title: "Anatomía Express",
      category: "ANATOMY",
      words: ["Manos entrelazadas", "Perfil dramático", "Escorzo dinámico"],
      wordColors: ["#4C8DFF", "#E06C59", "#4FD1C5"],
      paletteKey: "TERRACOTTA",
      spinCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin observeWheels()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wheels").get()
  );

  // Action 1: Edit words, wordColors & title
  await assertSucceeds(
    wheelRef.update({
      title: "Anatomía Avanzada",
      words: ["Manos entrelazadas", "Perfil dramático", "Escorzo dinámico", "Torso en giro"],
      wordColors: ["#4C8DFF", "#E06C59", "#4FD1C5", "#F2B84B"],
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // Action 2: Increment spinCount by 1
  await assertSucceeds(
    wheelRef.update({
      spinCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete succeeds for owner
  await assertSucceeds(wheelRef.delete());
});

test("ArtistWheel security bounds: reject ghost fields, extra id field, invalid category, future timestamp, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject `@DocumentId` `id` field in body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wheels").doc("wheel_bad_id").set({
      id: "wheel_bad_id",
      userId: ALICE_UID,
      title: "Test",
      category: "CUSTOM",
      words: ["A"],
      paletteKey: "TERRACOTTA",
      spinCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wheels").doc("wheel_ghost").set({
      userId: ALICE_UID,
      title: "Test",
      category: "CUSTOM",
      words: ["A"],
      paletteKey: "TERRACOTTA",
      spinCount: 0,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject empty words list
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wheels").doc("wheel_empty").set({
      userId: ALICE_UID,
      title: "Test",
      category: "CUSTOM",
      words: [],
      paletteKey: "TERRACOTTA",
      spinCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("wheels").doc("wheel_future").set({
      userId: ALICE_UID,
      title: "Test",
      category: "CUSTOM",
      words: ["Gato"],
      paletteKey: "TERRACOTTA",
      spinCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Seed Bob's wheel
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("wheels").doc("bob_wheel").set({
      userId: BOB_UID,
      title: "Paisajes",
      category: "ENVIRONMENTS",
      words: ["Bosque neblina"],
      paletteKey: "BOTANICAL",
      spinCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice cannot read, list, update, or delete Bob's wheels
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("wheels").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("wheels").doc("bob_wheel").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("wheels").doc("bob_wheel").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("wheels").doc("bob_wheel").delete());
});

test("PracticeEntry: valid create (with and without optional note), partial update, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Create without optional `note` (matches `.filterValues { it != null }`)
  const p1 = aliceDb.collection("users").doc(ALICE_UID).collection("practices").doc("practice_1");
  await assertSucceeds(
    p1.set({
      userId: ALICE_UID,
      wheelId: "wheel_1",
      wheelTitle: "Anatomía Express",
      promptWord: "Manos entrelazadas",
      durationMinutes: 10,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update marking completed with note
  await assertSucceeds(
    p1.update({
      completed: true,
      durationMinutes: 15,
      note: "Boceto a grafito 2B",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    p1.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject explicit null note
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("practices").doc("practice_null").set({
      userId: ALICE_UID,
      wheelId: "wheel_1",
      wheelTitle: "Anatomía Express",
      promptWord: "Perfil",
      durationMinutes: 5,
      completed: true,
      note: null,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot list Alice's practices
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("practices").get());
});
