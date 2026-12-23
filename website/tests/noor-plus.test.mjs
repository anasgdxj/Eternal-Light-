import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";

const read = (path) => readFileSync(new URL(path, import.meta.url), "utf8");
const androidScreen = read("../../app/src/main/java/com/example/ui/screens/AnasqorPlusScreen.kt");
const androidAuth = read("../../app/src/main/java/com/example/membership/AnasqorAccountAuthClient.kt");
const androidRepository = read("../../app/src/main/java/com/example/membership/MembershipRepository.kt");
const androidViewModel = read("../../app/src/main/java/com/example/ui/viewmodel/NoorViewModel.kt");
const androidGradle = read("../../app/build.gradle.kts");
const googleServices = JSON.parse(read("../../app/google-services.json"));

test("Android PLUS keeps Google-only sign-in through Credential Manager and Firebase", () => {
  assert.match(androidScreen, /CredentialManager\\.create/);
  assert.match(androidScreen, /GetGoogleIdOption\\.Builder/);
  assert.match(androidScreen, /GoogleIdTokenCredential\\.createFrom/);
  assert.match(androidScreen, /default_web_client_id/);
  assert.match(androidAuth, /GoogleAuthProvider\\.getCredential\\(idToken, null\\)/);
  assert.match(androidAuth, /signInWithCredential\\(credential\\)/);
  assert.match(androidRepository, /signInWithGoogleIdToken/);
  assert.match(androidViewModel, /signInMemberWithGoogle/);
  for (const legacy of [
    "signInWithEmailAndPassword",
    "createUserWithEmailAndPassword",
    "sendPasswordResetEmail"
  ]) {
    assert.doesNotMatch(androidAuth, new RegExp(legacy));
    assert.doesNotMatch(androidScreen, new RegExp(legacy));
  }
  assert.match(androidGradle, /implementation\\(libs\\.androidx\\.credentials\\)/);
  assert.match(androidGradle, /implementation\\(libs\\.androidx\\.credentials\\.play\\.services\\)/);
  assert.match(androidGradle, /implementation\\(libs\\.googleid\\)/);
  const clients = (googleServices.client || []).flatMap(client => client.oauth_client || []);
  assert.ok(clients.some(client => client.client_type === 3), "Android Firebase config must include the Web OAuth client ID");
});
