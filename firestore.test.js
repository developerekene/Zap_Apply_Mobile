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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreatePayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    personalDetails: {
      firstName: "Alex",
      lastName: "Morgan",
      email: "alex@example.com",
      phone: "+44 7700 900412",
      location: "London",
      address: "",
      postCode: "",
      country: "United Kingdom",
      linkedin: "linkedin.com/in/alex",
      github: "github.com/alex",
      portfolio: "",
    },
    userInformation: {
      registrationDate: "2026-11-30",
      membershipTier: "silver",
      provider: "google",
      avatarUrl: "",
      tailorsUsedThisMonth: 0,
    },
    cvInformation: {
      fileName: "Alex_CV.pdf",
      uploadDate: "2026-11-30",
      fileSize: "142 KB",
      mimeType: "application/pdf",
      rawCvText: "Senior Kotlin Engineer",
    },
    profileInformation: {
      summary: "Experienced Android Engineer",
      strengths: ["Kotlin Architecture"],
      experience: [
        {
          id: "exp_1",
          company: "FinFlow",
          role: "Senior Software Engineer",
          location: "London",
          startDate: "2022-01",
          endDate: "Present",
          current: true,
          achievements: ["Led Compose migration"],
        },
      ],
      skills: {
        technical: ["Kotlin", "Jetpack Compose"],
        soft: ["Leadership"],
        toolsAndFrameworks: ["Room"],
        certifications: [],
      },
      education: [],
      projects: [],
      verifiedExperienceLabel: "4 years 11 months",
      verifiedExperienceMonths: 59,
    },
    atsMatchInformation: {
      overallScore: 86,
      formattingIntegrityScore: 94,
      impactVerbsScore: 88,
      keywordDensityPercent: 3.5,
      matchedKeywords: ["Kotlin", "Jetpack Compose"],
      missingKeywords: ["CI/CD"],
      complianceChecklist: [],
      recommendations: ["Add CI/CD"],
    },
    trackerInformation: [
      {
        appId: "app_1",
        jobTitle: "Senior Android Engineer",
        companyName: "Monzo",
        location: "London",
        workMode: "Hybrid",
        salaryRange: "£90k",
        atsScore: 86,
        status: "SAVED",
        notes: "Strong fit",
        appliedDate: "2026-11-30",
      },
    ],
    createdAt: timestamp,
    updatedAt: timestamp,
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

test("Unauthenticated user cannot read or write zapApply", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("zapApply").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("zapApply").get());
  await assertFails(
    unauthDb.collection("zapApply").doc(ALICE_UID).set(validCreatePayload(ALICE_UID))
  );
});

test("Authenticated owner can create, read, query, and partially update zapApply document", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).set(validCreatePayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("zapApply").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("zapApply").where("userId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).update({
      "userInformation.membershipTier": "gold",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rejects ghost fields, @DocumentId id key, future timestamps, and immutable createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const withId = { ...validCreatePayload(ALICE_UID), id: ALICE_UID };
  await assertFails(aliceDb.collection("zapApply").doc(ALICE_UID).set(withId));

  const futureTs = new Date(Date.now() + 120000);
  await assertFails(
    aliceDb.collection("zapApply").doc(ALICE_UID).set(validCreatePayload(ALICE_UID, futureTs))
  );

  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).set(validCreatePayload(ALICE_UID))
  );

  await assertFails(
    aliceDb.collection("zapApply").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertFails(
    aliceDb.collection("zapApply").doc(ALICE_UID).update({
      ghostAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, or update Alice's zapApply document", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).set(validCreatePayload(ALICE_UID))
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("zapApply").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("zapApply").get());
  await assertFails(
    bobDb.collection("zapApply").doc(ALICE_UID).update({
      "userInformation.membershipTier": "platinum",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Allows clearing cvInformation to null and enforces Google-only provider", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const nonGooglePayload = validCreatePayload(ALICE_UID);
  nonGooglePayload.userInformation.provider = "email";
  await assertFails(
    aliceDb.collection("zapApply").doc(ALICE_UID).set(nonGooglePayload)
  );

  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).set(validCreatePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).update({
      cvInformation: null,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Allows bounded savedJobAlerts and tracker document vault updates, rejecting >20 alerts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).set(validCreatePayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("zapApply").doc(ALICE_UID).update({
      savedJobAlerts: [
        {
          alertId: "alert_1",
          roleQuery: "Senior Android Engineer",
          locationQuery: "London",
          workMode: "HYBRID",
          minMatchScore: 75,
          enabled: true,
          createdDate: "2026-12-27",
        },
      ],
      updatedAt: new Date(Date.now() - 100),
    })
  );

  const tooManyAlerts = Array.from({ length: 21 }, (_, idx) => ({
    alertId: `alert_${idx}`,
    roleQuery: "Engineer",
    locationQuery: "Remote",
    workMode: "ALL",
    minMatchScore: 75,
    enabled: true,
    createdDate: "2026-12-27",
  }));

  await assertFails(
    aliceDb.collection("zapApply").doc(ALICE_UID).update({
      savedJobAlerts: tooManyAlerts,
      updatedAt: new Date(Date.now() - 50),
    })
  );
});


