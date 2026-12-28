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

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Hack",
      mode: "MANUAL",
      mediaType: "VIDEO",
      aspectRatio: "9:16",
      resolution: "1080p",
      durationSeconds: 15,
      filterPreset: "Original",
      status: "DRAFT",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(db.collection("users").doc(ALICE_UID).collection("custom_templates").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("preferences").doc("default").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("export_history").get());
});

test("Owner can create, list, partially update, and delete projects; ghost fields and bad IDs fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("projects");

  // List empty subcollection succeeds
  await assertSucceeds(col.get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    col.doc("proj_1").set({
      userId: ALICE_UID,
      title: "Golden Hour Reel",
      mode: "AI_PHOTO_TO_VIDEO",
      mediaType: "VIDEO",
      aspectRatio: "9:16",
      resolution: "1080p",
      durationSeconds: 18,
      filterPreset: "Cinematic Warm",
      status: "READY",
      summary: "Smart beat-sync montage",
      aiPlanText: "Beat cuts every 1.5s",
      musicTrack: "Sunset Horizon",
      demoUsed: false,
      mediaCount: 4,
      brightness: 0.1,
      contrast: 1.15,
      saturation: 1.2,
      thumbnailKey: "sunset",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    col.doc("proj_1").update({
      title: "Golden Hour Reel v2",
      status: "EXPORTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field on create
  await assertFails(
    col.doc("proj_ghost").set({
      userId: ALICE_UID,
      title: "Ghost",
      mode: "MANUAL",
      mediaType: "VIDEO",
      aspectRatio: "9:16",
      resolution: "1080p",
      durationSeconds: 10,
      filterPreset: "None",
      status: "DRAFT",
      extraFlag: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject storing `id` field
  await assertFails(
    col.doc("proj_id").set({
      id: "proj_id",
      userId: ALICE_UID,
      title: "Has Id",
      mode: "MANUAL",
      mediaType: "PHOTO",
      aspectRatio: "1:1",
      resolution: "1080p",
      durationSeconds: 0,
      filterPreset: "None",
      status: "DRAFT",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("proj_future").set({
      userId: ALICE_UID,
      title: "Future",
      mode: "MANUAL",
      mediaType: "PHOTO",
      aspectRatio: "1:1",
      resolution: "1080p",
      durationSeconds: 0,
      filterPreset: "None",
      status: "DRAFT",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    col.doc("proj_1").update({
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete succeeds
  await assertSucceeds(col.doc("proj_1").delete());
});

test("Cross-user isolation blocks Bob from reading or writing Alice data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("projects").doc("alice_proj").set({
      userId: ALICE_UID,
      title: "Alice Private",
      mode: "MANUAL",
      mediaType: "VIDEO",
      aspectRatio: "16:9",
      resolution: "4K",
      durationSeconds: 30,
      filterPreset: "Noir",
      status: "DRAFT",
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("alice_proj").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("alice_proj").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("alice_proj").delete());
});

test("Custom templates, preferences, and export history enforce schemas and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("custom_templates").doc("tpl_1").set({
      userId: ALICE_UID,
      name: "Tokyo Drift Preset",
      category: "Cinematic",
      sourceType: "JSON",
      aspectRatio: "9:16",
      durationSeconds: 15,
      filterPreset: "Cyber Neon",
      transitionStyle: "Glitch Flash",
      musicMood: "Energetic",
      sourceReference: "tokyo_drift.json",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("default").set({
      userId: ALICE_UID,
      defaultAspectRatio: "9:16",
      defaultResolution: "1080p",
      autoCaptionsEnabled: true,
      watermarkFree: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("export_history").doc("exp_1").set({
      userId: ALICE_UID,
      projectTitle: "Golden Hour Reel",
      format: "MP4",
      resolution: "1080p",
      aspectRatio: "9:16",
      savedUri: "Movies/EditFlow/golden_hour.mp4",
      createdAt: now,
    })
  );

  // Export history is immutable (no updates allowed)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("export_history").doc("exp_1").update({
      projectTitle: "Tampered",
    })
  );

  // Bad format rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("export_history").doc("exp_2").set({
      userId: ALICE_UID,
      projectTitle: "Bad",
      format: "AVI",
      resolution: "1080p",
      aspectRatio: "9:16",
      createdAt: now,
    })
  );
});
