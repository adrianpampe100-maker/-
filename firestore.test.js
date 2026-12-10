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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/reminders`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/todoLists`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/todoItems`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/birthdays`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/reminders`).doc("rem_1").set({
      userId: ALICE_UID,
      title: "Test",
      notes: "",
      priority: "HIGH",
      dueAtMillis: 0,
      notifyEnabled: true,
      repeatMode: "NONE",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user access is denied across all collections", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}/reminders/rem_bob`).set({
      userId: BOB_UID,
      title: "Bob reminder",
      notes: "",
      priority: "CRITICAL",
      dueAtMillis: 1700000000000,
      notifyEnabled: true,
      repeatMode: "NONE",
      completed: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${BOB_UID}/birthdays/bday_bob`).set({
      userId: BOB_UID,
      personName: "Мария",
      day: 14,
      month: 5,
      relation: "Семья",
      giftIdeas: "Цветы",
      notifyDaysBefore: 1,
      notifyEnabled: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/reminders`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/reminders/rem_bob`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/reminders/rem_bob`).update({ completed: true, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(aliceDb.doc(`users/${BOB_UID}/birthdays/bday_bob`).delete());
});

test("Reminders: valid Kotlin-aligned create, toggle, edit, and invalid payload rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/reminders/rem_1`).set({
      userId: ALICE_UID,
      title: "Оплатить счета",
      notes: "До 18:00",
      priority: "CRITICAL",
      dueAtMillis: 1800000000000,
      notifyEnabled: true,
      repeatMode: "MONTHLY",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/reminders`).get()
  );

  // Toggle completed action
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/reminders/rem_1`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Edit action
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/reminders/rem_1`).update({
      title: "Оплатить интернет",
      notes: "Через приложение",
      priority: "HIGH",
      dueAtMillis: 1800000050000,
      notifyEnabled: false,
      repeatMode: "NONE",
      completed: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId 'id'
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/reminders/rem_2`).set({
      id: "rem_2",
      userId: ALICE_UID,
      title: "Bad",
      notes: "",
      priority: "LOW",
      dueAtMillis: 0,
      notifyEnabled: false,
      repeatMode: "NONE",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid priority enum & future timestamp & immutable createdAt overwrite
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/reminders/rem_3`).set({
      userId: ALICE_UID,
      title: "Bad priority",
      notes: "",
      priority: "URGENT",
      dueAtMillis: 0,
      notifyEnabled: false,
      repeatMode: "NONE",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/reminders/rem_1`).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/reminders/rem_4`).set({
      userId: ALICE_UID,
      title: "Future timestamp",
      notes: "",
      priority: "LOW",
      dueAtMillis: 0,
      notifyEnabled: false,
      repeatMode: "NONE",
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("TodoLists and TodoItems: parent existence check, create, toggle, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Orphaned TodoItem without parent TodoList must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/todoItems/item_orphan`).set({
      userId: ALICE_UID,
      listId: "missing_list",
      title: "Молоко",
      completed: false,
      priority: "MEDIUM",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create list
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/todoLists/list_1`).set({
      userId: ALICE_UID,
      title: "Покупки",
      colorKey: "EMERALD",
      iconKey: "CART",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create item in existing list
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/todoItems/item_1`).set({
      userId: ALICE_UID,
      listId: "list_1",
      title: "Купить кофе",
      completed: false,
      priority: "HIGH",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/todoItems/item_1`).update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Birthdays: optional birthYear omitted or valid integer, bounds enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Without birthYear
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/birthdays/b_1`).set({
      userId: ALICE_UID,
      personName: "Анна",
      day: 22,
      month: 8,
      relation: "Подруга",
      giftIdeas: "Книга",
      notifyDaysBefore: 3,
      notifyEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // With birthYear
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/birthdays/b_2`).set({
      userId: ALICE_UID,
      personName: "Дмитрий",
      day: 5,
      month: 12,
      birthYear: 1994,
      relation: "Брат",
      giftIdeas: "Наушники",
      notifyDaysBefore: 7,
      notifyEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid day/month must fail
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/birthdays/b_bad`).set({
      userId: ALICE_UID,
      personName: "Ошибка",
      day: 35,
      month: 13,
      relation: "",
      giftIdeas: "",
      notifyDaysBefore: 1,
      notifyEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});
