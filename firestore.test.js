const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const PARTNER1_UID = "partner_1_uid";
const PARTNER2_UID = "partner_2_uid";
const STRANGER_UID = "stranger_uid";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("couples").get());
  await assertFails(unauthDb.collection("photos").get());
  await assertFails(unauthDb.collection("letters").get());
  await assertFails(unauthDb.collection("places").get());
  await assertFails(unauthDb.collection("users").doc(PARTNER1_UID).get());
});

test("User profile: owner can create/update; stranger cannot read/write; list is denied", async () => {
  const p1Db = testEnv.authenticatedContext(PARTNER1_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    p1Db.collection("users").doc(PARTNER1_UID).set({
      userId: PARTNER1_UID,
      displayName: "Jair",
      email: "jair@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    p1Db.collection("users").doc(PARTNER1_UID).update({
      coupleId: "couple_1",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(strangerDb.collection("users").doc(PARTNER1_UID).get());
  await assertFails(p1Db.collection("users").get());
});

test("Couple space: create, invite lookup, partner join, and configurable start date update", async () => {
  const p1Db = testEnv.authenticatedContext(PARTNER1_UID).firestore();
  const p2Db = testEnv.authenticatedContext(PARTNER2_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const startMillis = Date.now() - 86400000 * 365;

  await assertSucceeds(
    p1Db.collection("couples").doc("couple_1").set({
      ownerUid: PARTNER1_UID,
      memberUids: [PARTNER1_UID],
      coupleName: "AlwaysUs",
      partner1Name: "Jair",
      partner2Name: "Mi Amor",
      inviteCode: "LOVE42",
      startEpochMillis: startMillis,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    p1Db.collection("couple_invites").doc("LOVE42").set({
      coupleId: "couple_1",
      ownerUid: PARTNER1_UID,
      createdAt: created,
    })
  );

  // Invite lookup works by exact code, list is denied
  await assertSucceeds(p2Db.collection("couple_invites").doc("LOVE42").get());
  await assertFails(p2Db.collection("couple_invites").get());

  // Partner 2 joins couple
  await assertSucceeds(
    p2Db.collection("couples").doc("couple_1").update({
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      partner2Name: "Sofía",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Third person cannot join when already 2 members
  await assertFails(
    strangerDb.collection("couples").doc("couple_1").update({
      memberUids: [PARTNER1_UID, PARTNER2_UID, STRANGER_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partner 2 can update configurable relationship start date
  await assertSucceeds(
    p2Db.collection("couples").doc("couple_1").update({
      startEpochMillis: startMillis - 86400000,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Scoped list query succeeds for member; unfiltered list fails
  await assertSucceeds(
    p2Db.collection("couples").where("memberUids", "array-contains", PARTNER2_UID).get()
  );
  await assertFails(p2Db.collection("couples").get());
});

test("Photos, Letters, and Places: shared couple CRUD and stranger isolation", async () => {
  const p1Db = testEnv.authenticatedContext(PARTNER1_UID).firestore();
  const p2Db = testEnv.authenticatedContext(PARTNER2_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("couples").doc("couple_1").set({
      ownerUid: PARTNER1_UID,
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      coupleName: "Jair & Sofía",
      partner1Name: "Jair",
      partner2Name: "Sofía",
      inviteCode: "LOVE42",
      startEpochMillis: Date.now() - 86400000 * 100,
      createdAt: created,
      updatedAt: created,
    });
  });

  // Create Photo
  await assertSucceeds(
    p1Db.collection("photos").doc("photo_1").set({
      coupleId: "couple_1",
      authorUid: PARTNER1_UID,
      authorName: "Jair",
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      caption: "Nuestro primer atardecer juntos",
      locationLabel: "Playa del Carmen",
      takenDateLabel: "14 Feb 2026",
      imageBase64: "AAAAABBBBBCCCCCDDDDD",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partner 2 toggles favorite & queries scoped photos
  await assertSucceeds(
    p2Db.collection("photos").doc("photo_1").update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    p2Db.collection("photos")
      .where("coupleId", "==", "couple_1")
      .where("memberUids", "array-contains", PARTNER2_UID)
      .get()
  );

  // Create Letter
  await assertSucceeds(
    p1Db.collection("letters").doc("letter_1").set({
      coupleId: "couple_1",
      authorUid: PARTNER1_UID,
      authorName: "Jair",
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      title: "Para siempre",
      body: "Gracias por cada sonrisa.",
      moodTag: "Amor",
      openWhenPrompt: "Cuando me extrañes",
      favorite: false,
      opened: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partner 2 marks letter opened
  await assertSucceeds(
    p2Db.collection("letters").doc("letter_1").update({
      opened: true,
      favorite: true,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Create Place
  await assertSucceeds(
    p2Db.collection("places").doc("place_1").set({
      coupleId: "couple_1",
      authorUid: PARTNER2_UID,
      authorName: "Sofía",
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      name: "Torre Eiffel",
      cityCountry: "París, Francia",
      note: "Caminando bajo la lluvia",
      visitedDateLabel: "Oct 2026",
      category: "Viaje",
      latitude: 48.8584,
      longitude: 2.2945,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create Restaurant Place with Google Maps Place ID & Address
  await assertSucceeds(
    p1Db.collection("places").doc("place_rest_1").set({
      coupleId: "couple_1",
      authorUid: PARTNER1_UID,
      authorName: "Jair",
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      name: "Café Nin",
      cityCountry: "Ciudad de México, México",
      note: "Rol de guayaba delicioso",
      visitedDateLabel: "Dic 2026",
      category: "Café",
      latitude: 19.4241,
      longitude: -99.1604,
      googlePlaceId: "ChIJ1234567890",
      address: "Havre 73, Juárez, Cuauhtémoc, CDMX",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Stranger denied on all 3 collections
  await assertFails(strangerDb.collection("photos").doc("photo_1").get());
  await assertFails(strangerDb.collection("letters").doc("letter_1").get());
  await assertFails(strangerDb.collection("places").doc("place_1").get());
  await assertFails(strangerDb.collection("photos").get());
  await assertFails(strangerDb.collection("letters").get());
  await assertFails(strangerDb.collection("places").get());

  // Shadow field injection & future timestamp rejected
  await assertFails(
    p1Db.collection("letters").doc("letter_bad").set({
      id: "letter_bad",
      coupleId: "couple_1",
      authorUid: PARTNER1_UID,
      authorName: "Jair",
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      title: "Bad",
      body: "Has id field",
      moodTag: "Amor",
      openWhenPrompt: "",
      favorite: false,
      opened: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    p1Db.collection("places").doc("place_future").set({
      coupleId: "couple_1",
      authorUid: PARTNER1_UID,
      authorName: "Jair",
      memberUids: [PARTNER1_UID, PARTNER2_UID],
      name: "Future",
      cityCountry: "Madrid, España",
      note: "",
      visitedDateLabel: "",
      category: "Ciudad",
      latitude: 40.4168,
      longitude: -3.7038,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );
});
