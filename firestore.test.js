const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, ts) {
  return {
    userId: uid,
    youtubeUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    youtubeVideoId: "dQw4w9WgXcQ",
    videoTitle: "How to Build Viral Shorts Fast",
    channelName: "Creator Studio",
    thumbnailUrl: "https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
    durationSeconds: 1200,
    targetClipCount: 24,
    clipDurationMode: "30",
    customDurationSeconds: 30,
    allowOverlap: false,
    defaultLanguage: "BILINGUAL",
    brandWatermark: "@CreatorStudio",
    status: "READY",
    clipCount: 24,
    avgEngagementScore: 89,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validClipPayload(uid, projectId, clipNumber, ts) {
  return {
    userId: uid,
    projectId: projectId,
    clipNumber: clipNumber,
    title: "The 3-Second Hook Formula",
    hookText: "STOP scrolling if you want 1M views!",
    category: "STRONG_HOOK",
    startSeconds: 45,
    endSeconds: 75,
    engagementScore: 95,
    viralReason: "High-energy opening question with immediate curiosity gap.",
    englishSubtitle: "Most creators lose 70 percent of viewers in the first three seconds.",
    hindiSubtitle: "अधिकतर क्रिएटर्स पहले तीन सेकंड में 70 प्रतिशत व्यूअर्स खो देते हैं।",
    highlightWords: ["70%", "three seconds", "viewers"],
    subtitleLanguage: "BILINGUAL",
    autoCropVertical: true,
    faceTracking: true,
    autoZoom: true,
    removeSilence: true,
    keepOriginalAudio: true,
    bgMusicTrack: "UPBEAT_VIRAL",
    watermarkText: "@CreatorStudio",
    watermarkPosition: "TOP_RIGHT",
    selected: true,
    exportStatus: "IDLE",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSettingsPayload(uid, ts) {
  return {
    userId: uid,
    exportFormat: "MP4",
    resolution: "1080x1920",
    aspectRatio: "9:16",
    videoCodec: "H.264",
    audioCodec: "AAC",
    fps: 30,
    defaultClipCount: 24,
    defaultClipDurationSeconds: 30,
    defaultSubtitleLanguage: "BILINGUAL",
    defaultWatermark: "@CreatorStudio",
    defaultBgMusic: "NONE",
    autoFaceTracking: true,
    autoRemoveSilence: true,
    autoZoom: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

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

test("Unauthenticated user cannot read or write projects, clips, or settings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/projects/proj_1`).set(validProjectPayload(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/projects/proj_1/clips/clip_1`).set(validClipPayload(ALICE_UID, "proj_1", 1, ts))
  );
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/settings/preferences`).set(validSettingsPayload(ALICE_UID, ts))
  );
});

test("Owner can create, list, update, and delete projects with Kotlin-mirrored payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).set(validProjectPayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/projects`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      status: "READY",
      clipCount: 25,
      avgEngagementScore: 91,
      updatedAt: updated,
    })
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      isVerified: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp tamper
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_future`).set(
      validProjectPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).delete());
});

test("Owner can create clips only under existing parent project and run action-based updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  // Orphaned clip without parent project must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/missing_proj/clips/clip_1`).set(
      validClipPayload(ALICE_UID, "missing_proj", 1, ts)
    )
  );

  // Create parent project, then create clip
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1`).set(validProjectPayload(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1/clips/clip_1`).set(
      validClipPayload(ALICE_UID, "proj_1", 1, ts)
    )
  );

  // List clips
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/projects/proj_1/clips`).get());

  // Action: toggle selection
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1/clips/clip_1`).update({
      selected: false,
      updatedAt: later,
    })
  );

  // Action: update export status
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1/clips/clip_1`).update({
      exportStatus: "COMPLETED",
      updatedAt: later,
    })
  );

  // Action: edit clip subtitles & trim
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1/clips/clip_1`).update({
      title: "Updated Viral Hook",
      startSeconds: 50,
      endSeconds: 80,
      subtitleLanguage: "HINDI",
      watermarkText: "@MyBrand",
      updatedAt: later,
    })
  );

  // Reject invalid endSeconds <= startSeconds
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1/clips/clip_1`).update({
      startSeconds: 90,
      endSeconds: 80,
      updatedAt: later,
    })
  );

  // Reject unexpected @DocumentId `id` field in create
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/projects/proj_1/clips/clip_2`).set({
      ...validClipPayload(ALICE_UID, "proj_1", 2, ts),
      id: "clip_2",
    })
  );
});

test("Cross-user access to projects, clips, and settings is strictly denied", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.doc(`users/${BOB_UID}/projects/bob_proj`).set(validProjectPayload(BOB_UID, ts));
    await adminDb.doc(`users/${BOB_UID}/projects/bob_proj/clips/clip_1`).set(
      validClipPayload(BOB_UID, "bob_proj", 1, ts)
    );
    await adminDb.doc(`users/${BOB_UID}/settings/preferences`).set(validSettingsPayload(BOB_UID, ts));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/projects`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/projects/bob_proj`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/projects/bob_proj/clips/clip_1`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/settings/preferences`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/projects/bob_proj`).update({ videoTitle: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Owner can manage preferences document and invalid settings IDs or formats fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/preferences`).set(validSettingsPayload(ALICE_UID, ts))
  );
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/settings/preferences`).get());
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/settings/preferences`).update({
      defaultClipCount: 28,
      defaultWatermark: "@ViralPro",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject arbitrary settings document ID
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/settings/other`).set(validSettingsPayload(ALICE_UID, ts))
  );
  // Reject listing settings collection
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/settings`).get());
});
