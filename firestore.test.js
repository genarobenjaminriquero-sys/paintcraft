const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_painter";
const BOB_UID = "bob_builder";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makePixels(val = -14262549) {
  return Array(256).fill(val);
}

function makeStorePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    authorId: uid,
    authorName: "Painter Alice",
    name: "Neon Brick",
    description: "Hand-painted glowing brick block",
    kind: "BLOCK",
    published: true,
    pixelsArgb: makePixels(),
    accentColorHex: 0x2563EB,
    hardness: 1.5,
    emitsLight: true,
    powerTier: 3,
    attackDamage: 8.0,
    creatureShape: "QUADRUPED",
    creatureBehavior: "TAMEABLE",
    maxHealth: 20.0,
    likesCount: 0,
    downloadsCount: 0,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot list, read, or publish store items", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("store_items").where("published", "==", true).get());
  await assertFails(unauthDb.collection("store_items").doc("item_1").set(makeStorePayload(ALICE_UID)));
});

test("Authenticated user can publish valid creation and query published items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("store_items").doc("item_1").set(makeStorePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("store_items").where("published", "==", true).get()
  );
  // Unfiltered list query without published == true must fail
  await assertFails(aliceDb.collection("store_items").get());
});

test("Reject forged authorId, non-zero initial likes, invalid pixels size, or future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("store_items").doc("bad_author").set(makeStorePayload(BOB_UID))
  );
  await assertFails(
    aliceDb.collection("store_items").doc("bad_likes").set(makeStorePayload(ALICE_UID, { likesCount: 50 }))
  );
  await assertFails(
    aliceDb.collection("store_items").doc("bad_pixels").set(makeStorePayload(ALICE_UID, { pixelsArgb: [1, 2, 3] }))
  );
  await assertFails(
    aliceDb.collection("store_items").doc("future_ts").set(
      makeStorePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Any signed-in user can atomically like, unlike, and increment downloads, but not tamper likes or delete others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("store_items").doc("item_skin").set(
      makeStorePayload(ALICE_UID, { kind: "SKIN", name: "White Black-Eyes Skin" })
    )
  );

  // Bob likes item_skin atomically with users/{bob}/liked_items/item_skin
  const itemRef = bobDb.collection("store_items").doc("item_skin");
  const likeRef = bobDb.collection("users").doc(BOB_UID).collection("liked_items").doc("item_skin");
  const now = new Date(Date.now() - 500);
  const likeBatch = bobDb.batch();
  likeBatch.set(likeRef, { userId: BOB_UID, itemId: "item_skin", createdAt: now });
  likeBatch.update(itemRef, { likesCount: 1, updatedAt: now });
  await assertSucceeds(likeBatch.commit());

  // Tampering +10 likes without batch or directly fails
  await assertFails(itemRef.update({ likesCount: 10, updatedAt: now }));

  // Bob downloads item_skin (+1)
  await assertSucceeds(itemRef.update({ downloadsCount: 1, updatedAt: now }));
  await assertFails(itemRef.update({ downloadsCount: 5, updatedAt: now }));

  // Bob cannot delete Alice's item, only Alice can
  await assertFails(itemRef.delete());
  await assertSucceeds(aliceDb.collection("store_items").doc("item_skin").delete());
});
