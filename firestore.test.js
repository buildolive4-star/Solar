const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_epc_101";
const BOB_UID = "bob_epc_202";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProjectPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    projectName: "Sharma Villa 5kW Rooftop",
    clientName: "Rajesh Sharma",
    clientPhone: "+91 9876543210",
    cityName: "Jaipur",
    stage: "SURVEY",
    category: "RESIDENTIAL",
    roofType: "FLAT_RCC",
    roofLengthM: 12.0,
    roofWidthM: 9.0,
    buildingHeightM: 7.5,
    parapetHeightM: 1.0,
    azimuthDeg: 180.0,
    tiltDeg: 26.0,
    panelWattageW: 540,
    portraitOrientation: true,
    tariffInrPerKwh: 8.5,
    costPerWattInr: 54.0,
    estimatedKw: 5.4,
    panelCount: 10,
    shadingLossPct: 4.2,
    obstacles: [
      {
        id: "obs_1",
        type: "WATER_TANK",
        label: "Sintex Tank",
        xNorm: 0.18,
        yNorm: 0.22,
        widthM: 1.6,
        depthM: 1.6,
        heightM: 2.2,
      },
    ],
    notes: "Clear south-facing RCC terrace with 3-phase meter.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCompanyPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    companyName: "SuryaCraft EPC Solutions",
    installerPhone: "+91 9811002233",
    installerEmail: "sales@suryacraft.in",
    city: "Delhi NCR",
    defaultTariff: 8.5,
    defaultCostPerWatt: 52.0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user cannot list, read, or write projects or company profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set(validProjectPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profiles").doc("company").set(validCompanyPayload(ALICE_UID))
  );
});

test("Owner can list empty collection, create, partial update stage, full update design, and delete solar project", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects");

  // Empty subcollection list must succeed
  await assertSucceeds(projectsRef.get());

  // Create valid project matching Kotlin repository map
  const projDoc = projectsRef.doc("proj_sharma_01");
  await assertSucceeds(projDoc.set(validProjectPayload(ALICE_UID)));

  // Get single doc
  await assertSucceeds(projDoc.get());

  // Action 1: Partial stage update
  await assertSucceeds(
    projDoc.update({
      stage: "PROPOSAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Full design update preserving createdAt & userId
  await assertSucceeds(
    projDoc.update({
      projectName: "Sharma Villa 6.48kW Upgraded",
      panelCount: 12,
      estimatedKw: 6.48,
      shadingLossPct: 2.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete project
  await assertSucceeds(projDoc.delete());
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's solar projects", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore()
      .collection("users").doc(ALICE_UID)
      .collection("projects").doc("alice_proj")
      .set(validProjectPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceProjectsFromBob = bobDb.collection("users").doc(ALICE_UID).collection("projects");

  await assertFails(aliceProjectsFromBob.get());
  await assertFails(aliceProjectsFromBob.doc("alice_proj").get());
  await assertFails(aliceProjectsFromBob.doc("alice_proj").update({ stage: "WON", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceProjectsFromBob.doc("alice_proj").delete());
});

test("Schema hardening: rejects ghost fields, @DocumentId id key, future timestamps, immutable mutations, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projectsRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects");

  // Reject ghost field / @DocumentId `id` field
  await assertFails(
    projectsRef.doc("proj_bad_id").set(validProjectPayload(ALICE_UID, { id: "proj_bad_id" }))
  );
  await assertFails(
    projectsRef.doc("proj_ghost").set(validProjectPayload(ALICE_UID, { isVerified: true }))
  );

  // Reject spoofed userId
  await assertFails(
    projectsRef.doc("proj_spoof").set(validProjectPayload(ALICE_UID, { userId: BOB_UID }))
  );

  // Reject tampered future timestamp
  await assertFails(
    projectsRef.doc("proj_future").set(validProjectPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject invalid stage enum
  await assertFails(
    projectsRef.doc("proj_bad_stage").set(validProjectPayload(ALICE_UID, { stage: "UNKNOWN_STAGE" }))
  );

  // Reject out-of-bounds roofLengthM
  await assertFails(
    projectsRef.doc("proj_bad_size").set(validProjectPayload(ALICE_UID, { roofLengthM: 500.0 }))
  );

  // Create valid project then test immutable createdAt tampering
  await assertSucceeds(projectsRef.doc("proj_valid").set(validProjectPayload(ALICE_UID)));
  await assertFails(
    projectsRef.doc("proj_valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("CompanyProfile: owner can create and update; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("company");

  await assertSucceeds(profileRef.set(validCompanyPayload(ALICE_UID)));
  await assertSucceeds(
    profileRef.update({
      companyName: "SuryaCraft Solar Pvt Ltd",
      defaultTariff: 9.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("company").get()
  );
});
