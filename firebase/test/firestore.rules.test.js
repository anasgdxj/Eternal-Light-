import { after, before, beforeEach, test } from "node:test";
import { readFile } from "node:fs/promises";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment
} from "@firebase/rules-unit-testing";
import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  serverTimestamp,
  setDoc,
  writeBatch
} from "firebase/firestore";

const PROJECT_ID = "demo-noor-alabad";
const ANON_UID = "anonymous-install-0001";
const OTHER_UID = "anonymous-install-0002";
const ADMIN_UID = "administrator-0001";

let testEnv;

const anonymousContext = uid => testEnv.authenticatedContext(uid, {
  firebase: { sign_in_provider: "anonymous" }
});

const passwordContext = uid => testEnv.authenticatedContext(uid, {
  firebase: { sign_in_provider: "password" }
});

async function createInstallation(context, uid) {
  return setDoc(doc(context.firestore(), "installations", uid), {
    installId: uid,
    firstSeenAt: serverTimestamp(),
    lastSeenAt: serverTimestamp(),
    appVersionName: "1.2.5",
    appVersionCode: 19,
    androidSdk: 36,
    platform: "android",
    status: "active"
  });
}

async function createUsageEvent(context, uid, feature = "quran") {
  const database = context.firestore();
  const eventRef = doc(collection(database, "usage_events"));
  const rateLimitRef = doc(database, "usage_rate_limits", uid);
  const batch = writeBatch(database);

  batch.set(eventRef, {
    installId: uid,
    eventName: "feature_opened",
    feature,
    createdAt: serverTimestamp()
  });
  batch.set(rateLimitRef, {
    lastEventAt: serverTimestamp(),
    lastEventId: eventRef.id
  });

  await batch.commit();
  return eventRef;
}

before(async () => {
  const rules = await readFile(new URL("../firestore.rules", import.meta.url), "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules }
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  await testEnv?.cleanup();
});

test("anonymous installation can create only its own validated record", async () => {
  const own = anonymousContext(ANON_UID);
  const other = anonymousContext(OTHER_UID);

  await assertSucceeds(createInstallation(own, ANON_UID));
  await assertFails(createInstallation(own, OTHER_UID));

  await assertFails(setDoc(doc(other.firestore(), "installations", OTHER_UID), {
    installId: OTHER_UID,
    firstSeenAt: serverTimestamp(),
    lastSeenAt: serverTimestamp(),
    appVersionName: "1.2.5",
    appVersionCode: 19,
    androidSdk: 36,
    platform: "android",
    status: "active",
    deviceModel: "should-not-be-collected"
  }));
});

test("installation records cannot be read across users or by unauthenticated visitors", async () => {
  const owner = anonymousContext(ANON_UID);
  const other = anonymousContext(OTHER_UID);
  const visitor = testEnv.unauthenticatedContext();

  await assertSucceeds(createInstallation(owner, ANON_UID));
  await assertSucceeds(getDoc(doc(owner.firestore(), "installations", ANON_UID)));
  await assertFails(getDoc(doc(other.firestore(), "installations", ANON_UID)));
  await assertFails(getDoc(doc(visitor.firestore(), "installations", ANON_UID)));
});

test("admin access is server-granted, read-only for grants, and scoped to metrics", async () => {
  await testEnv.withSecurityRulesDisabled(async context => {
    await setDoc(doc(context.firestore(), "admins", ADMIN_UID), { enabled: true });
  });

  const admin = passwordContext(ADMIN_UID);
  const owner = anonymousContext(ANON_UID);

  await assertSucceeds(createInstallation(owner, ANON_UID));
  await assertSucceeds(getDoc(doc(admin.firestore(), "admins", ADMIN_UID)));
  await assertSucceeds(getDocs(collection(admin.firestore(), "installations")));
  await assertFails(setDoc(doc(admin.firestore(), "admins", ADMIN_UID), { enabled: false }));
  await assertFails(getDoc(doc(owner.firestore(), "admins", ADMIN_UID)));
});

test("usage events require a paired atomic rate-limit write", async () => {
  const owner = anonymousContext(ANON_UID);
  const database = owner.firestore();
  const eventRef = doc(collection(database, "usage_events"));

  await assertFails(setDoc(eventRef, {
    installId: ANON_UID,
    eventName: "feature_opened",
    feature: "quran",
    createdAt: serverTimestamp()
  }));

  await assertSucceeds(createUsageEvent(owner, ANON_UID));
});

test("usage events enforce an allowlist and a server-time rate limit", async () => {
  const owner = anonymousContext(ANON_UID);
  const database = owner.firestore();
  const badEvent = doc(collection(database, "usage_events"));
  const badRate = doc(database, "usage_rate_limits", ANON_UID);
  const badBatch = writeBatch(database);

  badBatch.set(badEvent, {
    installId: ANON_UID,
    eventName: "arbitrary_user_text",
    feature: "quran",
    createdAt: serverTimestamp()
  });
  badBatch.set(badRate, {
    lastEventAt: serverTimestamp(),
    lastEventId: badEvent.id
  });
  await assertFails(badBatch.commit());

  const accepted = await createUsageEvent(owner, ANON_UID);
  await assertFails(createUsageEvent(owner, ANON_UID));

  await new Promise(resolve => setTimeout(resolve, 1_100));
  const second = await createUsageEvent(owner, ANON_UID);
  await assertSucceeds(getDoc(accepted));
  await assertSucceeds(getDoc(second));
  await assertFails(getDoc(doc(database, "usage_rate_limits", ANON_UID)));
});

test("users cannot update or read another installation's usage event", async () => {
  const owner = anonymousContext(ANON_UID);
  const other = anonymousContext(OTHER_UID);
  const eventRef = await createUsageEvent(owner, ANON_UID);

  await assertSucceeds(getDoc(doc(owner.firestore(), "usage_events", eventRef.id)));
  await assertFails(getDoc(doc(other.firestore(), "usage_events", eventRef.id)));
  await assertFails(deleteDoc(doc(other.firestore(), "usage_events", eventRef.id)));
});
