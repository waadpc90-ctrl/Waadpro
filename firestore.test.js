const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_engineer_01";
const BOB_UID = "bob_contractor_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function validProjectPayload(uid, now = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "فيلا المهندس أحمد",
    dateLabel: "2026/11/30",
    netArea: 0.0,
    unitPrice: 0.0,
    totalCost: 0.0,
    currency: "IQD",
    deductionMode: "full",
    rooms: [],
    openings: [],
    materials: {},
    sketchLines: [],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot list, read, or write projects or notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .collection("notes")
      .get()
  );
});

test("Authenticated owner can create, list, update (BOQ, materials, sketch), and delete own project", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");
  const projRef = projectsRef.doc("proj_1");

  // List empty subcollection succeeds
  await assertSucceeds(projectsRef.get());

  // Create valid project (no 'id' field in map)
  await assertSucceeds(projRef.set(validProjectPayload(ALICE_UID)));

  // Action 2: Save Full House BOQ measurements
  await assertSucceeds(
    projRef.update({
      netArea: 84.5,
      unitPrice: 12000,
      totalCost: 1014000,
      currency: "IQD",
      deductionMode: "full",
      rooms: [
        { type: "غرفة", length: 5.0, width: 4.0, height: 3.0, count: 1, area: 74.0 },
      ],
      openings: [{ width: 1.0, height: 2.0, count: 1, area: 2.0 }],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 3: Save Materials
  await assertSucceeds(
    projRef.update({
      materials: {
        brick: { title: "طابوق (24 سم)", summary: "2200 طابوقة | أسمنت: 7 كيس" },
      },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action 4: Save CAD Sketch lines
  await assertSucceeds(
    projRef.update({
      sketchLines: [{ x1: 0.1, y1: 0.2, x2: 0.8, y2: 0.2, lengthMeters: 4.5 }],
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete project
  await assertSucceeds(projRef.delete());
});

test("Rejects invalid payloads, ghost fields, immutable createdAt mutation, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  // Reject 'id' field in create payload (would clash with @DocumentId)
  await assertFails(
    projectsRef.doc("proj_bad_id").set({
      ...validProjectPayload(ALICE_UID),
      id: "proj_bad_id",
    })
  );

  // Reject ghost field
  await assertFails(
    projectsRef.doc("proj_ghost").set({
      ...validProjectPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    projectsRef
      .doc("proj_future")
      .set(validProjectPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Create valid then try to mutate immutable createdAt or userId
  const projRef = projectsRef.doc("proj_immutable");
  await assertSucceeds(projRef.set(validProjectPayload(ALICE_UID)));
  await assertFails(
    projRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    projRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's projects or notes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_alice")
      .set(validProjectPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceProjects = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  await assertFails(aliceProjects.get());
  await assertFails(aliceProjects.doc("proj_alice").get());
  await assertFails(
    aliceProjects.doc("proj_alice").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceProjects.doc("proj_alice").delete());
  await assertFails(
    aliceProjects
      .doc("proj_alice")
      .collection("notes")
      .doc("note_spoof")
      .set({
        userId: ALICE_UID,
        projectId: "proj_alice",
        type: "text",
        content: "Spoof note",
        createdAt: new Date(Date.now() - 1000),
      })
  );
});

test("Site notes require existing parent project, enforce text/image bounds, and disallow updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  // Orphan note without parent project must fail
  await assertFails(
    projectsRef
      .doc("nonexistent_proj")
      .collection("notes")
      .doc("note_1")
      .set({
        userId: ALICE_UID,
        projectId: "nonexistent_proj",
        type: "text",
        content: "ملاحظة يتيمة",
        createdAt: new Date(Date.now() - 1000),
      })
  );

  // Create parent project first
  const projRef = projectsRef.doc("proj_with_notes");
  await assertSucceeds(projRef.set(validProjectPayload(ALICE_UID)));

  const notesRef = projRef.collection("notes");

  // Create text note succeeds
  await assertSucceeds(
    notesRef.doc("note_text_1").set({
      userId: ALICE_UID,
      projectId: "proj_with_notes",
      type: "text",
      content: "تم فحص تسوية الجدار الشرقي",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Create image note with caption succeeds
  await assertSucceeds(
    notesRef.doc("note_img_1").set({
      userId: ALICE_UID,
      projectId: "proj_with_notes",
      type: "image",
      content: "base64encodedcompressedjpegdata",
      caption: "صورة واجهة الصالة",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // List notes ordered by createdAt succeeds
  await assertSucceeds(notesRef.orderBy("createdAt", "asc").get());

  // Updating note is denied (append-only)
  await assertFails(
    notesRef.doc("note_text_1").update({ content: "Modified" })
  );

  // Deleting own note succeeds
  await assertSucceeds(notesRef.doc("note_text_1").delete());
});
