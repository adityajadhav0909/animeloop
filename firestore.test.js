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
const ADMIN_EMAIL = "adityajadhav37545@gmail.com";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function sampleAnime(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    titleEn: "Chrono Blade: Overdrive",
    titleJp: "クロノブレード：オーバードライブ",
    synopsis: "A rogue courier wields a plasma katana in Neo-Shinjuku.",
    genres: ["Action", "Sci-Fi"],
    characters: ["Ren Kurogane", "Sora Tachibana"],
    releaseYear: 2026,
    totalEpisodes: 12,
    seasonsCount: 1,
    rating: 9.2,
    studio: "Studio Eclipse",
    status: "Airing",
    posterKey: "hero_overdrive",
    bannerKey: "hero_overdrive",
    featured: true,
    trendingRank: 1,
    popularityScore: 9850,
    watchCount: 142000,
    published: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("anime").where("published", "==", true).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("library").get());
  await assertFails(unauth.collection("anime").doc("chrono_blade").set(sampleAnime()));
});

test("Regular user can read published anime, cannot create/update/delete or list unpublished", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("anime").doc("chrono_blade").set(sampleAnime({ published: true }));
    await db.collection("anime").doc("secret_draft").set(sampleAnime({ published: false }));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(alice.collection("anime").where("published", "==", true).get());
  await assertSucceeds(alice.collection("anime").doc("chrono_blade").get());
  await assertFails(alice.collection("anime").doc("secret_draft").get());
  await assertFails(alice.collection("anime").get()); // unfiltered query must fail
  await assertFails(alice.collection("anime").doc("hacked").set(sampleAnime()));
  await assertFails(alice.collection("anime").doc("chrono_blade").update({ titleEn: "Hacked" }));
});

test("Spoofed unverified admin email is rejected; verified admin can manage catalog", async () => {
  const spoofed = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofed.collection("anime").doc("chrono_blade").set(sampleAnime()));

  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(admin.collection("anime").doc("chrono_blade").set(sampleAnime()));
  await assertSucceeds(admin.collection("anime").doc("chrono_blade").update({
    synopsis: "Updated synopsis by admin.",
    updatedAt: new Date(Date.now() - 500),
  }));
  // Reject ghost field
  await assertFails(admin.collection("anime").doc("chrono_blade").update({
    isVerified: true,
    updatedAt: new Date(Date.now() - 500),
  }));
  // Reject future timestamp
  await assertFails(admin.collection("anime").doc("future_anime").set(sampleAnime({
    createdAt: new Date(Date.now() + 60000),
    updatedAt: new Date(Date.now() + 60000),
  })));
});

test("User profile enforces strict PII isolation and blocks role escalation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject self-assigned ADMIN role
  await assertFails(alice.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Alice",
    role: "ADMIN",
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Alice",
    email: "alice@example.com",
    role: "USER",
    preferredQuality: "1080p",
    preferredSubtitle: "English",
    preferredSpeed: 1.0,
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({
    displayName: "Alice K.",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(alice.collection("users").doc(ALICE_UID).update({
    role: "ADMIN",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Bob cannot read, update, or list Alice's profile
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hack" }));

  // Neither Alice nor Admin can delete their own user document
  await assertFails(alice.collection("users").doc(ALICE_UID).delete());
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "Admin",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    });
  });
  await assertFails(admin.collection("users").doc(ADMIN_UID).delete());

  // Admin can list and read users
  await assertSucceeds(admin.collection("users").get());
  await assertSucceeds(admin.collection("users").doc(ALICE_UID).get());
});

test("Personal library, history, and search_history enforce strict user isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const libRef = alice.collection("users").doc(ALICE_UID).collection("library").doc("chrono_blade");
  await assertSucceeds(libRef.set({
    userId: ALICE_UID,
    animeId: "chrono_blade",
    animeTitle: "Chrono Blade: Overdrive",
    posterKey: "hero_overdrive",
    genres: ["Action", "Sci-Fi"],
    totalEpisodes: 12,
    status: "WATCHING",
    favorite: true,
    episodesWatched: 2,
    userRating: 9.0,
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("library").get());
  await assertSucceeds(libRef.update({
    status: "COMPLETED",
    episodesWatched: 12,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Reject invalid status or extra @DocumentId 'id' field
  await assertFails(alice.collection("users").doc(ALICE_UID).collection("library").doc("bad_item").set({
    id: "bad_item",
    userId: ALICE_UID,
    animeId: "bad_item",
    animeTitle: "Bad",
    posterKey: "hero_overdrive",
    genres: ["Action"],
    totalEpisodes: 12,
    status: "WATCHING",
    favorite: false,
    episodesWatched: 0,
    userRating: 0,
    createdAt: now,
    updatedAt: now,
  }));

  // Cross-user isolation
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("library").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("library").doc("chrono_blade").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("library").doc("chrono_blade").delete());

  // Watch history
  const histRef = alice.collection("users").doc(ALICE_UID).collection("history").doc("cb_ep1");
  await assertSucceeds(histRef.set({
    userId: ALICE_UID,
    animeId: "chrono_blade",
    animeTitle: "Chrono Blade: Overdrive",
    episodeId: "cb_ep1",
    episodeNumber: 1,
    episodeTitle: "Signal Zero",
    seasonNumber: 1,
    posterKey: "hero_overdrive",
    thumbnailKey: "hero_overdrive",
    positionMs: 42000,
    durationMs: 144000,
    completed: false,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("history").get());

  // Search history
  const shRef = alice.collection("users").doc(ALICE_UID).collection("search_history").doc("sh_1");
  await assertSucceeds(shRef.set({
    userId: ALICE_UID,
    query: "cyberpunk",
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("search_history").get());
});

test("users/{uid}.role == ADMIN grants admin access, denies /admins collection, enforces HTTPS URLs, and allows draft/publish workflow", async () => {
  const DELEGATED_ADMIN_UID = "delegated_admin_01";
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const delegatedAdmin = testEnv.authenticatedContext(DELEGATED_ADMIN_UID, { email: "mod@example.com", email_verified: true }).firestore();

  // Unused /admins collection is completely blocked by default-deny
  await assertFails(alice.collection("admins").doc(ALICE_UID).set({ active: true }));
  await assertFails(delegatedAdmin.collection("admins").doc(DELEGATED_ADMIN_UID).get());
  await assertFails(delegatedAdmin.collection("admins").doc(DELEGATED_ADMIN_UID).set({ active: true }));

  // Seed delegated admin role in existing users/{uid} collection (simulating Firebase Console)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(DELEGATED_ADMIN_UID).set({ role: "ADMIN" });
  });

  // Delegated admin can create Ongoing draft, list all anime (including drafts), publish, and unpublish
  await assertSucceeds(delegatedAdmin.collection("anime").doc("draft_show").set(
    sampleAnime({
      status: "Ongoing",
      published: false,
      posterUrl: "https://firebasestorage.googleapis.com/v0/b/demo/o/poster.jpg",
    })
  ));
  await assertSucceeds(delegatedAdmin.collection("anime").get());
  await assertFails(alice.collection("anime").doc("draft_show").get());

  // Publish -> regular user can now read it
  await assertSucceeds(delegatedAdmin.collection("anime").doc("draft_show").update({
    published: true,
    updatedAt: new Date(Date.now() - 300),
  }));
  await assertSucceeds(alice.collection("anime").doc("draft_show").get());

  // Unpublish -> regular user can no longer read it
  await assertSucceeds(delegatedAdmin.collection("anime").doc("draft_show").update({
    published: false,
    updatedAt: new Date(Date.now() - 200),
  }));
  await assertFails(alice.collection("anime").doc("draft_show").get());

  // Reject non-HTTPS poster URL (e.g. fake local content:// URI or insecure http://)
  await assertFails(delegatedAdmin.collection("anime").doc("bad_poster").set(
    sampleAnime({
      posterUrl: "content://media/picker/0/com.android.providers.media.photopicker/media/123",
    })
  ));
  await assertFails(delegatedAdmin.collection("anime").doc("http_poster").set(
    sampleAnime({
      posterUrl: "http://example.com/poster.jpg",
    })
  ));

  // Episodes: enforce HTTPS videoUrlHd and allow admin draft/publish
  const now = new Date(Date.now() - 1000);
  await assertFails(delegatedAdmin.collection("anime").doc("draft_show").collection("episodes").doc("ep1").set({
    animeId: "draft_show",
    seasonNumber: 1,
    episodeNumber: 1,
    title: "Ep 1",
    synopsis: "Test",
    durationSeconds: 600,
    introStartSec: 5,
    introEndSec: 25,
    thumbnailKey: "hero_overdrive",
    videoUrlHd: "http://insecure.example.com/video.mp4",
    published: true,
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(delegatedAdmin.collection("anime").doc("draft_show").collection("episodes").doc("ep1").set({
    animeId: "draft_show",
    seasonNumber: 1,
    episodeNumber: 1,
    title: "Ep 1",
    synopsis: "Test",
    durationSeconds: 600,
    introStartSec: 5,
    introEndSec: 25,
    thumbnailKey: "hero_overdrive",
    videoUrlHd: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
    published: false,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(alice.collection("anime").doc("draft_show").collection("episodes").doc("ep1").get());
  await assertSucceeds(delegatedAdmin.collection("anime").doc("draft_show").collection("episodes").get());
});

