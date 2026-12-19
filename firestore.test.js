const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const { createRequire } = require("node:module");

const globalRequire = createRequire("/usr/local/lib/node_modules/package.json");
const rutEntry = globalRequire.resolve("@firebase/rules-unit-testing");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = globalRequire("@firebase/rules-unit-testing");
const firestoreRequire = createRequire(rutEntry);
const {
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  writeBatch,
  serverTimestamp,
} = firestoreRequire("firebase/firestore");

const PROJECT_ID = "obsidian-184b0";
const RULES_PATH = "firestore.rules";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync(RULES_PATH, "utf8"),
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function ownerDb(uid = "user_alice") {
  return testEnv.authenticatedContext(uid, { email: `${uid}@example.com` }).firestore();
}

function unauthDb() {
  return testEnv.unauthenticatedContext().firestore();
}

test("unauthenticated access is denied everywhere", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, "users", "user_alice"), {
      userId: "user_alice",
      displayName: "Alice",
      selectedLanguage: "ar",
      themeMode: "dark",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  });

  await assertFails(getDoc(doc(unauthDb(), "users", "user_alice")));
  await assertFails(getDocs(collection(unauthDb(), "users", "user_alice", "individuals")));
  await assertFails(
    setDoc(doc(unauthDb(), "users", "user_alice"), {
      userId: "user_alice",
      displayName: "Anon",
      selectedLanguage: "en",
      themeMode: "system",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("owner can create, read, and update UserAccount preserving createdAt", async () => {
  const db = ownerDb("user_alice");
  const ref = doc(db, "users", "user_alice");
  await assertSucceeds(
    setDoc(ref, {
      userId: "user_alice",
      displayName: "Alice",
      email: "alice@example.com",
      selectedLanguage: "ar",
      themeMode: "dark",
      autoCloudSyncEnabled: true,
      lastSyncAt: serverTimestamp(),
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  const snap = await assertSucceeds(getDoc(ref));
  assert.equal(snap.exists(), true);
  assert.equal(snap.data().userId, "user_alice");

  await assertSucceeds(
    updateDoc(ref, {
      displayName: "Alice Updated",
      selectedLanguage: "en",
      updatedAt: serverTimestamp(),
    })
  );

  await assertFails(
    updateDoc(ref, {
      userId: "user_bob",
      updatedAt: serverTimestamp(),
    })
  );
});

test("owner CRUD, filtered list, and strict field validation on individuals", async () => {
  const db = ownerDb("user_alice");
  const indRef = doc(db, "users", "user_alice", "individuals", "ind_1");

  await assertSucceeds(
    setDoc(indRef, {
      localId: 1,
      fullName: "Target Alpha",
      type: "M",
      length: 25.0,
      width: 12.0,
      size: 300.0,
      sScore: 3.0,
      fScore: 4.0,
      cScore: 2.0,
      boost: 12.0,
      strikeCount: 2,
      phoneNumber: "+123456789",
      clientUpdatedAt: 1700000000000,
      firstStrikeLat: 36.75,
      firstStrikeLng: 3.05,
      firstStrikePlaceName: "Algiers",
      sTags: "MTH",
      cTags: "CINM",
      fTags: "DGS",
      dType: "Straight",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Filtered query matching Kotlin subcollection queries
  const q = query(
    collection(db, "users", "user_alice", "individuals"),
    where("type", "==", "M")
  );
  const res = await assertSucceeds(getDocs(q));
  assert.equal(res.size, 1);

  await assertSucceeds(
    updateDoc(indRef, {
      strikeCount: 3,
      dType: "Reverse Curve",
      updatedAt: serverTimestamp(),
    })
  );

  await assertFails(
    updateDoc(indRef, {
      dType: "X".repeat(81),
      updatedAt: serverTimestamp(),
    })
  );

  // Extra ghost field or stored document "id" fails
  await assertFails(
    setDoc(doc(db, "users", "user_alice", "individuals", "ind_2"), {
      id: "ind_2",
      localId: 2,
      fullName: "Bad",
      type: "M",
      length: 10,
      width: 10,
      size: 100,
      sScore: 0,
      fScore: 0,
      cScore: 0,
      boost: 1,
      strikeCount: 0,
      phoneNumber: "",
      clientUpdatedAt: 10,
      firstStrikePlaceName: "",
      sTags: "",
      cTags: "",
      fTags: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(deleteDoc(indRef));
});

test("owner CRUD on strike_events and cloud_states with native map payload", async () => {
  const db = ownerDb("user_alice");
  const evRef = doc(db, "users", "user_alice", "strike_events", "evt_10");

  await assertSucceeds(
    setDoc(evRef, {
      localId: 10,
      individualLocalId: 1,
      individualName: "Target Alpha",
      year: 2026,
      date: "2026-12-08",
      time: "14:00:00",
      count: 1,
      strikeType: "First Strike",
      performanceValue: 12.0,
      notes: "Verified",
      clientTimestamp: 1700000001000,
      lat: 36.75,
      lng: 3.05,
      placeName: "Algiers",
      regionName: "North Sector",
      firstStrike: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    updateDoc(evRef, {
      regionName: "Central Zone",
      updatedAt: serverTimestamp(),
    })
  );

  await assertFails(
    updateDoc(evRef, {
      regionName: "R".repeat(121),
      updatedAt: serverTimestamp(),
    })
  );

  // Atomic batch write across individuals and multiple strike events with regionName
  const batch = writeBatch(db);
  batch.set(doc(db, "users", "user_alice", "individuals", "ind_11"), {
    localId: 11,
    fullName: "Batch Target",
    type: "M",
    length: 12.0,
    width: 10.0,
    size: 120.0,
    sScore: 1.0,
    fScore: 1.0,
    cScore: 1.0,
    boost: 10.0,
    strikeCount: 2,
    phoneNumber: "",
    clientUpdatedAt: 1700000001500,
    firstStrikePlaceName: "",
    sTags: "",
    cTags: "",
    fTags: "",
    dType: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  batch.set(doc(db, "users", "user_alice", "strike_events", "evt_11"), {
    localId: 11,
    individualLocalId: 11,
    individualName: "Batch Target",
    year: 2026,
    date: "2026-12-09",
    time: "15:00:00",
    count: 1,
    strikeType: "Strike +1",
    performanceValue: 10.0,
    notes: "",
    clientTimestamp: 1700000001500,
    lat: 36.76,
    lng: 3.06,
    placeName: "Hydra",
    regionName: "Zone A",
    firstStrike: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(batch.commit());

  const stateRef = doc(db, "users", "user_alice", "cloud_states", "flame_state");
  await assertSucceeds(
    setDoc(stateRef, {
      stateType: "flame_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000002000,
      payload: {
        flameScore: 1450.5,
        isStreakShieldActive: false,
        logs: [{ type: "STRIKE", delta: -12.0 }],
      },
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Knowledge Graph cloud_state create + partial update (mirrors FirestoreCloudRepository.STATE_KNOWLEDGE_GRAPH)
  const kgRef = doc(db, "users", "user_alice", "cloud_states", "knowledge_graph_state");
  await assertSucceeds(
    setDoc(kgRef, {
      stateType: "knowledge_graph_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000003000,
      payload: {
        sourceG: "CHARF",
        links: [{ id: 1, strikerId: 10, receiverId: 20 }],
        doubleStrikes: [],
        swapStrikes: [],
      },
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    updateDoc(kgRef, {
      stateType: "knowledge_graph_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000004000,
      payload: { sourceG: "CHARF", links: [] },
      updatedAt: serverTimestamp(),
    })
  );

  // Mismatched or unknown stateType must fail
  await assertFails(
    setDoc(doc(db, "users", "user_alice", "cloud_states", "profile_state"), {
      stateType: "flame_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000002000,
      payload: {},
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    setDoc(doc(db, "users", "user_alice", "cloud_states", "unknown_state"), {
      stateType: "unknown_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000002000,
      payload: {},
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("cross-user access is strictly denied across all user subcollections", async () => {
  const aliceDb = ownerDb("user_alice");
  await assertSucceeds(
    setDoc(doc(aliceDb, "users", "user_alice", "individuals", "ind_1"), {
      localId: 1,
      fullName: "Private Target",
      type: "M",
      length: 10,
      width: 10,
      size: 100,
      sScore: 0,
      fScore: 0,
      cScore: 0,
      boost: 1,
      strikeCount: 0,
      phoneNumber: "",
      clientUpdatedAt: 100,
      firstStrikePlaceName: "",
      sTags: "",
      cTags: "",
      fTags: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  const bobDb = ownerDb("user_bob");
  await assertFails(getDoc(doc(bobDb, "users", "user_alice")));
  await assertFails(getDoc(doc(bobDb, "users", "user_alice", "individuals", "ind_1")));
  await assertFails(getDocs(collection(bobDb, "users", "user_alice", "individuals")));
  await assertFails(
    deleteDoc(doc(bobDb, "users", "user_alice", "individuals", "ind_1"))
  );
});

test("syncId, individualSyncId, coordinate pairs, numeric bounds, and tombstones_state validation", async () => {
  const db = ownerDb("user_alice");
  const validInd = {
    localId: 100,
    syncId: "550e8400-e29b-41d4-a716-446655440000",
    fullName: "Synced Target",
    type: "M",
    length: 15,
    width: 10,
    size: 150,
    sScore: 2,
    fScore: 2,
    cScore: 2,
    boost: 8,
    strikeCount: 5,
    phoneNumber: "",
    clientUpdatedAt: 1700000000000,
    firstStrikeLat: 36.75,
    firstStrikeLng: 3.05,
    firstStrikePlaceName: "Algiers",
    sTags: "",
    cTags: "",
    fTags: "",
    dType: "Straight",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  // Valid individual with syncId and paired coordinates
  const indRef = doc(db, "users", "user_alice", "individuals", "ind_550e8400-e29b-41d4-a716-446655440000");
  await assertSucceeds(setDoc(indRef, validInd));

  // syncId > 64 chars fails
  await assertFails(
    setDoc(doc(db, "users", "user_alice", "individuals", "ind_bad_sync"), {
      ...validInd,
      syncId: "a".repeat(65),
    })
  );

  // One-sided coordinate fails
  await assertFails(
    setDoc(doc(db, "users", "user_alice", "individuals", "ind_bad_coord"), {
      ...validInd,
      firstStrikeLat: 36.75,
      firstStrikeLng: null,
    })
  );

  // Numeric upper bounds fail
  await assertFails(
    updateDoc(indRef, {
      strikeCount: 1000001,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    updateDoc(indRef, {
      size: 10000001,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    updateDoc(indRef, {
      clientUpdatedAt: 4102444800001,
      updatedAt: serverTimestamp(),
    })
  );

  const validEvt = {
    localId: 200,
    individualLocalId: 100,
    syncId: "6ba7b810-9dad-11d1-80b4-00c04fd430c8",
    individualSyncId: "550e8400-e29b-41d4-a716-446655440000",
    individualName: "Synced Target",
    year: 2026,
    date: "2026-12-19",
    time: "10:00:00",
    count: 1,
    strikeType: "Strike +1",
    performanceValue: 8,
    notes: "",
    clientTimestamp: 1700000005000,
    lat: 36.75,
    lng: 3.05,
    placeName: "Algiers",
    regionName: "North",
    firstStrike: false,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };

  const evtRef = doc(db, "users", "user_alice", "strike_events", "evt_6ba7b810-9dad-11d1-80b4-00c04fd430c8");
  await assertSucceeds(setDoc(evtRef, validEvt));

  // individualSyncId > 64 chars fails
  await assertFails(
    setDoc(doc(db, "users", "user_alice", "strike_events", "evt_bad_parent"), {
      ...validEvt,
      individualSyncId: "p".repeat(65),
    })
  );

  // One-sided event coordinate fails
  await assertFails(
    setDoc(doc(db, "users", "user_alice", "strike_events", "evt_bad_coord"), {
      ...validEvt,
      lat: null,
      lng: 3.05,
    })
  );

  // Event count upper bound fails
  await assertFails(
    updateDoc(evtRef, {
      count: 100001,
      updatedAt: serverTimestamp(),
    })
  );

  // tombstones_state create & update succeeds
  const tombRef = doc(db, "users", "user_alice", "cloud_states", "tombstones_state");
  await assertSucceeds(
    setDoc(tombRef, {
      stateType: "tombstones_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000006000,
      payload: {
        individuals: { ind_old: 1700000005500 },
        events: { evt_old: 1700000005500 },
      },
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    updateDoc(tombRef, {
      stateType: "tombstones_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000007000,
      payload: {
        individuals: { ind_old: 1700000005500, ind_old2: 1700000006500 },
        events: {},
      },
      updatedAt: serverTimestamp(),
    })
  );

  // Payload map > 100 top-level keys must fail
  const bigPayload = {};
  for (let i = 0; i < 101; i++) bigPayload[`k${i}`] = i;
  await assertFails(
    updateDoc(tombRef, {
      stateType: "tombstones_state",
      schemaVersion: 1,
      clientUpdatedAt: 1700000008000,
      payload: bigPayload,
      updatedAt: serverTimestamp(),
    })
  );
});

