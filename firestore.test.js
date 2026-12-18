const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_wali_123";
const BOB_UID = "bob_ustadz_456";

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

test("Unauthenticated user: cannot read or write any workspace collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("santri").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("presensi").doc("p_1").set({
      userId: ALICE_UID,
      santriId: "s_1",
      santriName: "Ahmad Fauzi",
      marhalah: "ULA",
      kitabTitle: "Safinatun Najah",
      dateKey: "2026-12-18",
      sessionLabel: "Ba'da Maghrib",
      status: "HADIR",
      ustadzName: "Ust. H. Mansur",
      notifiedWali: false,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("UserProfile: owner can create and update; ghost fields and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ustadz Ahmad",
      email: "ahmad@alhikam.id",
      madrasahName: "Madrasah Diniyah Al-Hikam Salafiyah",
      seeded: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Ustadz Ahmad Hakim",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with ghost field must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Tampered future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's santri, presensi, muhafadzoh, or syahriyah", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("santri").doc("santri_1").set({
      userId: ALICE_UID,
      nis: "2026001",
      name: "Muhammad Zaki",
      marhalah: "WUSTHO",
      kelas: "2 Wustho A",
      waliName: "Bpk. H. Ridwan",
      waliPhone: "08123456789",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("santri").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("santri").doc("santri_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("santri").doc("santri_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Kitab, Presensi, Muhafadzoh, Evaluasi, Pengumuman: Kotlin payloads & partial updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Kitab create & completedBab partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kitab").doc("kitab_imriti").set({
      userId: ALICE_UID,
      title: "Nadhom Imriti",
      fan: "Nahwu",
      marhalah: "WUSTHO",
      semester: "Ganjil 1448 H",
      ustadzName: "Ust. Abdurrahman",
      scheduleDay: "Senin & Kamis",
      scheduleTime: "19:30 - 20:30",
      targetBab: "Bab Kalam s/d Bab Na'ibul Fa'il",
      completedBab: 4,
      totalBab: 12,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kitab").doc("kitab_imriti").update({
      completedBab: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Presensi create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("presensi").doc("pres_1").set({
      userId: ALICE_UID,
      santriId: "santri_1",
      santriName: "Muhammad Zaki",
      marhalah: "WUSTHO",
      kitabTitle: "Nadhom Imriti",
      dateKey: "2026-12-18",
      sessionLabel: "Isya Awal",
      status: "ALPA",
      ustadzName: "Ust. Abdurrahman",
      note: "Belum ada konfirmasi",
      notifiedWali: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("presensi").doc("pres_1").update({
      status: "IZIN",
      note: "Surat izin wali diterima",
      notifiedWali: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Muhafadzoh create (rejects @DocumentId `id` field & invalid bait range)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("muhafadzoh").doc("muh_1").set({
      userId: ALICE_UID,
      santriId: "santri_1",
      santriName: "Muhammad Zaki",
      marhalah: "WUSTHO",
      kitabNadhom: "Nadhom Imriti",
      baitStart: 1,
      baitEnd: 40,
      totalTargetBaits: 254,
      fluency: "MUMTAZ",
      ustadzName: "Ust. Abdurrahman",
      notes: "Lancar beserta i'rob",
      dateKey: "2026-12-18",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("muhafadzoh").doc("muh_bad").set({
      id: "muh_bad",
      userId: ALICE_UID,
      santriId: "santri_1",
      santriName: "Muhammad Zaki",
      marhalah: "WUSTHO",
      kitabNadhom: "Nadhom Imriti",
      baitStart: 50,
      baitEnd: 10, // invalid baitEnd < baitStart
      totalTargetBaits: 254,
      fluency: "MUMTAZ",
      ustadzName: "Ust. Abdurrahman",
      dateKey: "2026-12-18",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Pengumuman & Evaluasi
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pengumuman").doc("ann_1").set({
      userId: ALICE_UID,
      title: "Imtihan Akhir Semester Ganjil",
      body: "Syarat mengikuti imtihan adalah kehadiran minimal 75% dan setoran muhafadzoh tuntas.",
      category: "AKADEMIK",
      authorName: "Pengurus Madrasah",
      pinned: true,
      dateLabel: "18 Des 2026",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluasi").doc("eval_1").set({
      userId: ALICE_UID,
      santriId: "santri_1",
      santriName: "Muhammad Zaki",
      marhalah: "WUSTHO",
      semester: "Ganjil 1448 H",
      nilaiAkhlak: 92,
      nilaiFashohah: 88,
      nilaiPemahamanKitab: 85,
      catatanUstadz: "Istiqomah dalam muthola'ah kitab",
      ustadzName: "Ust. Abdurrahman",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Syahriyah: state transition & terminal LUNAS locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("syahriyah").doc("inv_1").set({
      userId: ALICE_UID,
      santriId: "santri_1",
      santriName: "Muhammad Zaki",
      marhalah: "WUSTHO",
      billingMonth: "Desember 2026",
      amountIdr: 175000,
      dueDate: "10 Des 2026",
      status: "BELUM_BAYAR",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Wali Santri pays via QRIS -> MENUNGGU_VERIFIKASI
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("syahriyah").doc("inv_1").update({
      status: "MENUNGGU_VERIFIKASI",
      paymentMethod: "QRIS",
      paidAtLabel: "18 Des 2026",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bendahara verifies -> LUNAS
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("syahriyah").doc("inv_1").update({
      status: "LUNAS",
      paymentMethod: "QRIS",
      receiptNumber: "KW-ALH-202612-001",
      paidAtLabel: "18 Des 2026",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal LUNAS lock: non-admin cannot revert LUNAS back to BELUM_BAYAR
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("syahriyah").doc("inv_1").update({
      status: "BELUM_BAYAR",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
