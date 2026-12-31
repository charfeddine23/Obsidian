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

function grandGDb() {
  return testEnv
    .authenticatedContext("grand_g_uid", {
      email: "charfeddine23aa@gmail.com",
      email_verified: true,
    })
    .firestore();
}

test("child workflow content is strictly private from Grand G admin and code binds 1-to-1 to first Gmail account", async () => {
  const adminDb = grandGDb();
  const aliceDb = testEnv
    .authenticatedContext("user_alice", { email: "alice@gmail.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext("user_bob", { email: "bob@gmail.com", email_verified: true })
    .firestore();

  const codeHash1 = "a".repeat(64);
  const codeHash2 = "b".repeat(64);

  // Admin creates master workflow and a child workflow + unclaimed code
  await assertSucceeds(
    setDoc(doc(adminDb, "workflows", "grand_g_master"), {
      workflowId: "grand_g_master",
      name: "Master",
      description: "Master",
      accessCode: "",
      codeHash: "",
      isActive: true,
      isMaster: true,
      createdByUid: "grand_g_uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(adminDb, "workflows", "wf_child"), {
      workflowId: "wf_child",
      name: "Team Alpha",
      description: "Private team",
      accessCode: "AAAA-BBBB-CCCC-DDDD-EEEE",
      codeHash: codeHash1,
      isActive: true,
      isMaster: false,
      createdByUid: "grand_g_uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(adminDb, "workflow_codes", codeHash1), {
      codeHash: codeHash1,
      workflowId: "wf_child",
      isActive: true,
      claimedByUid: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Admin CAN access master workflow data
  await assertSucceeds(
    setDoc(doc(adminDb, "workflows", "grand_g_master", "individuals", "ind_m1"), {
      localId: 1,
      fullName: "Master Target",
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

  // Admin CANNOT add itself as a member of a child workflow
  await assertFails(
    setDoc(doc(adminDb, "workflows", "wf_child", "members", "grand_g_uid"), {
      userId: "grand_g_uid",
      displayName: "Admin",
      email: "charfeddine23aa@gmail.com",
      role: "grand_g",
      joinedViaCodeHash: "",
      joinedAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Writing email PII onto workflow_codes is rejected
  const alicePiiBatch = writeBatch(aliceDb);
  alicePiiBatch.update(doc(aliceDb, "workflow_codes", codeHash1), {
    claimedByUid: "user_alice",
    claimedByEmail: "alice@gmail.com",
    claimedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  alicePiiBatch.set(doc(aliceDb, "workflows", "wf_child", "members", "user_alice"), {
    userId: "user_alice",
    displayName: "Alice",
    email: "alice@gmail.com",
    role: "member",
    joinedViaCodeHash: codeHash1,
    joinedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertFails(alicePiiBatch.commit());

  // Alice atomically claims the unclaimed code (UID only, no email PII) and creates her member record
  const aliceBatch = writeBatch(aliceDb);
  aliceBatch.update(doc(aliceDb, "workflow_codes", codeHash1), {
    claimedByUid: "user_alice",
    claimedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  aliceBatch.set(doc(aliceDb, "workflows", "wf_child", "members", "user_alice"), {
    userId: "user_alice",
    displayName: "Alice",
    email: "alice@gmail.com",
    role: "member",
    joinedViaCodeHash: codeHash1,
    joinedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(aliceBatch.commit());

  // Alice CAN read and write content inside her child workflow
  const childIndRef = doc(aliceDb, "workflows", "wf_child", "individuals", "ind_c1");
  await assertSucceeds(
    setDoc(childIndRef, {
      localId: 1,
      fullName: "Secret Record",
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

  // Grand G CANNOT read, list, update, or delete child workflow content!
  await assertFails(getDoc(doc(adminDb, "workflows", "wf_child", "individuals", "ind_c1")));
  await assertFails(getDocs(collection(adminDb, "workflows", "wf_child", "individuals")));
  await assertFails(deleteDoc(doc(adminDb, "workflows", "wf_child", "individuals", "ind_c1")));
  await assertFails(getDocs(collection(adminDb, "workflows", "wf_child", "strike_events")));
  await assertFails(getDocs(collection(adminDb, "workflows", "wf_child", "cloud_states")));

  // Grand G CAN still read linked member metadata (to view Gmail)
  const membersSnap = await assertSucceeds(
    getDocs(collection(adminDb, "workflows", "wf_child", "members"))
  );
  assert.equal(membersSnap.size, 1);
  assert.equal(membersSnap.docs[0].data().email, "alice@gmail.com");

  // Bob CANNOT reuse the already-claimed code
  const bobBatch = writeBatch(bobDb);
  bobBatch.update(doc(bobDb, "workflow_codes", codeHash1), {
    claimedByUid: "user_bob",
    claimedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  bobBatch.set(doc(bobDb, "workflows", "wf_child", "members", "user_bob"), {
    userId: "user_bob",
    displayName: "Bob",
    email: "bob@gmail.com",
    role: "member",
    joinedViaCodeHash: codeHash1,
    joinedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertFails(bobBatch.commit());

  // Returning owner Alice CAN update her own member doc
  await assertSucceeds(
    updateDoc(doc(aliceDb, "workflows", "wf_child", "members", "user_alice"), {
      displayName: "Alice Returning",
      updatedAt: serverTimestamp(),
    })
  );

  // Admin unlinks Alice & rotates to a fresh unclaimed code
  const resetBatch = writeBatch(adminDb);
  resetBatch.delete(doc(adminDb, "workflows", "wf_child", "members", "user_alice"));
  resetBatch.update(doc(adminDb, "workflow_codes", codeHash1), {
    isActive: false,
    updatedAt: serverTimestamp(),
  });
  resetBatch.set(doc(adminDb, "workflow_codes", codeHash2), {
    codeHash: codeHash2,
    workflowId: "wf_child",
    isActive: true,
    claimedByUid: "",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  resetBatch.update(doc(adminDb, "workflows", "wf_child"), {
    accessCode: "ZZZZ-YYYY-XXXX-WWWW-VVVV",
    codeHash: codeHash2,
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(resetBatch.commit());

  // Alice immediately loses access; Bob can claim the fresh code
  await assertFails(getDoc(doc(aliceDb, "workflows", "wf_child", "individuals", "ind_c1")));
  const bobNewBatch = writeBatch(bobDb);
  bobNewBatch.update(doc(bobDb, "workflow_codes", codeHash2), {
    claimedByUid: "user_bob",
    claimedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  bobNewBatch.set(doc(bobDb, "workflows", "wf_child", "members", "user_bob"), {
    userId: "user_bob",
    displayName: "Bob",
    email: "bob@gmail.com",
    role: "member",
    joinedViaCodeHash: codeHash2,
    joinedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(bobNewBatch.commit());
});

test("admin_secrets/access is strictly Grand G only and frozen workflows block member updates", async () => {
  const adminDb = grandGDb();
  const aliceDb = testEnv
    .authenticatedContext("user_alice", { email: "alice@gmail.com", email_verified: true })
    .firestore();
  const codeHash = "c".repeat(64);

  await assertSucceeds(
    setDoc(doc(adminDb, "workflows", "wf_secret"), {
      workflowId: "wf_secret",
      name: "Secret Team",
      description: "Isolated access code",
      accessCode: "",
      codeHash,
      isActive: true,
      isMaster: false,
      createdByUid: "grand_g_uid",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(adminDb, "workflows", "wf_secret", "admin_secrets", "access"), {
      accessCode: "SAFE-CODE-1234-5678-9999",
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    setDoc(doc(adminDb, "workflow_codes", codeHash), {
      codeHash,
      workflowId: "wf_secret",
      isActive: true,
      claimedByUid: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Grand G CAN read the isolated access code
  const adminSecretSnap = await assertSucceeds(
    getDoc(doc(adminDb, "workflows", "wf_secret", "admin_secrets", "access"))
  );
  assert.equal(adminSecretSnap.data().accessCode, "SAFE-CODE-1234-5678-9999");

  // Extra fields or wrong secret doc ID are rejected even for Grand G
  await assertFails(
    setDoc(doc(adminDb, "workflows", "wf_secret", "admin_secrets", "other"), {
      accessCode: "BAD",
      updatedAt: serverTimestamp(),
    })
  );

  // Alice joins the workflow
  const joinBatch = writeBatch(aliceDb);
  joinBatch.update(doc(aliceDb, "workflow_codes", codeHash), {
    claimedByUid: "user_alice",
    claimedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  joinBatch.set(doc(aliceDb, "workflows", "wf_secret", "members", "user_alice"), {
    userId: "user_alice",
    displayName: "Alice",
    email: "alice@gmail.com",
    role: "member",
    joinedViaCodeHash: codeHash,
    joinedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  await assertSucceeds(joinBatch.commit());

  // Alice and unauthenticated callers CANNOT read, list, write, or delete admin_secrets
  await assertFails(getDoc(doc(aliceDb, "workflows", "wf_secret", "admin_secrets", "access")));
  await assertFails(getDocs(collection(aliceDb, "workflows", "wf_secret", "admin_secrets")));
  await assertFails(
    setDoc(doc(aliceDb, "workflows", "wf_secret", "admin_secrets", "access"), {
      accessCode: "HACKED",
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(deleteDoc(doc(aliceDb, "workflows", "wf_secret", "admin_secrets", "access")));
  await assertFails(getDoc(doc(unauthDb(), "workflows", "wf_secret", "admin_secrets", "access")));

  // Freezing the workflow immediately blocks member updates too
  await assertSucceeds(
    updateDoc(doc(adminDb, "workflows", "wf_secret"), {
      isActive: false,
      updatedAt: serverTimestamp(),
    })
  );
  await assertFails(
    updateDoc(doc(aliceDb, "workflows", "wf_secret", "members", "user_alice"), {
      displayName: "Alice While Frozen",
      updatedAt: serverTimestamp(),
    })
  );
});


