package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

data class SnapshotBatch<T>(
  val items: List<T>,
  val pendingWrites: Int,
  val isFromCache: Boolean,
)

class MadrasahRepository(
  private val db: FirebaseFirestore,
  private val isOnlineProvider: () -> Boolean = { true },
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(
    context: Context,
    connectivityObserver: ConnectivityObserver = ConnectivityObserver(context),
  ) : this(
    db = createConfiguredFirestore(context.applicationContext),
    isOnlineProvider = { connectivityObserver.isCurrentlyOnline() },
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Pengguna wajib masuk dengan Google sebelum mengakses data madrasah.")
  }

  private fun userDoc(uid: String) = db.collection("users").document(uid)

  private fun <T> observeCollection(
    uid: String,
    collectionName: String,
    clazz: Class<T>,
    sortSelector: (T) -> Long,
  ): Flow<SnapshotBatch<T>> = flow {
    val activeUid = requireUserId()
    check(activeUid == uid) { "Sesi pengguna berubah; menghentikan listener lama." }
    val path = "users/$uid/$collectionName"
    emitAll(
      userDoc(uid)
        .collection(collectionName)
        .snapshots()
        .map { snapshot ->
          val items =
            snapshot
              .toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              .sortedByDescending(sortSelector)
          val pendingCount = snapshot.documents.count { it.metadata.hasPendingWrites() }
          SnapshotBatch(
            items = items,
            pendingWrites = pendingCount,
            isFromCache = snapshot.metadata.isFromCache,
          )
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeSantri(uid: String): Flow<SnapshotBatch<Santri>> =
    observeCollection(uid, "santri", Santri::class.java) { it.createdAt?.seconds ?: 0L }

  fun observeKitab(uid: String): Flow<SnapshotBatch<KitabKurikulum>> =
    observeCollection(uid, "kitab", KitabKurikulum::class.java) { it.createdAt?.seconds ?: 0L }

  fun observePresensi(uid: String): Flow<SnapshotBatch<PresensiRecord>> =
    observeCollection(uid, "presensi", PresensiRecord::class.java) { it.createdAt?.seconds ?: 0L }

  fun observeMuhafadzoh(uid: String): Flow<SnapshotBatch<MuhafadzohRecord>> =
    observeCollection(uid, "muhafadzoh", MuhafadzohRecord::class.java) { it.createdAt?.seconds ?: 0L }

  fun observeSyahriyah(uid: String): Flow<SnapshotBatch<SyahriyahInvoice>> =
    observeCollection(uid, "syahriyah", SyahriyahInvoice::class.java) { it.createdAt?.seconds ?: 0L }

  fun observePengumuman(uid: String): Flow<SnapshotBatch<Pengumuman>> =
    observeCollection(uid, "pengumuman", Pengumuman::class.java) {
      (if (it.pinned) 1_000_000_000_000L else 0L) + (it.createdAt?.seconds ?: 0L)
    }

  fun observeEvaluasi(uid: String): Flow<SnapshotBatch<EvaluasiSantri>> =
    observeCollection(uid, "evaluasi", EvaluasiSantri::class.java) { it.createdAt?.seconds ?: 0L }

  private suspend fun <T> executeOfflineFirstWrite(
    operationType: OperationType,
    path: String,
    taskProvider: () -> Task<T>,
  ): Result<Unit> {
    return try {
      val task = taskProvider()
      if (isOnlineProvider()) {
        // Wait briefly for server confirmation when online; if signal drops mid-write,
        // Firestore keeps it queued in local persistent cache and syncs automatically.
        withTimeoutOrNull(4500L) { task.await() }
      } else {
        task.addOnFailureListener { e ->
          handleFirestoreError(e, operationType, path)
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, operationType, path)
      Result.failure(e)
    }
  }

  suspend fun ensureWorkspaceSeeded(
    uid: String,
    displayName: String,
    email: String?,
  ): Result<Unit> {
    val profilePath = "users/$uid"
    return try {
      val activeUid = requireUserId()
      check(activeUid == uid)
      val docRef = userDoc(uid)
      val snapshot = withTimeoutOrNull(5000L) { docRef.get().await() }
      if (snapshot != null && snapshot.exists() && snapshot.getBoolean("seeded") == true) {
        return Result.success(Unit)
      }

      val cleanName = displayName.trim().ifBlank { "Warga Al-Hikam" }.take(80)
      val profilePayload =
        mapOf(
          "userId" to uid,
          "displayName" to cleanName,
          "email" to email?.take(120),
          "madrasahName" to "Madrasah Diniyah Al-Hikam Salafiyah",
          "seeded" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }

      val batch = db.batch()
      batch.set(docRef, profilePayload)

      // Seed Santri across Ula, Wustho, Ulya
      val seedSantri =
        listOf(
          "santri_ahmad_fauzi" to mapOf(
            "userId" to uid,
            "nis" to "ALH-2026-001",
            "name" to "Ahmad Fauzi",
            "marhalah" to Marhalah.ULA.name,
            "kelas" to "1 Ula A",
            "waliName" to "Bpk. H. Sulaiman",
            "waliPhone" to "0812-3456-7801",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "santri_siti_aisyah" to mapOf(
            "userId" to uid,
            "nis" to "ALH-2026-002",
            "name" to "Siti Aisyah",
            "marhalah" to Marhalah.ULA.name,
            "kelas" to "2 Ula B",
            "waliName" to "Ibu Hj. Aminah",
            "waliPhone" to "0813-2210-4455",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "santri_muhammad_zaki" to mapOf(
            "userId" to uid,
            "nis" to "ALH-2026-014",
            "name" to "Muhammad Zaki",
            "marhalah" to Marhalah.WUSTHO.name,
            "kelas" to "2 Wustho A",
            "waliName" to "Bpk. H. Ridwan",
            "waliPhone" to "0815-7788-9902",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "santri_fatimah_zahra" to mapOf(
            "userId" to uid,
            "nis" to "ALH-2026-019",
            "name" to "Fatimah Az-Zahra",
            "marhalah" to Marhalah.WUSTHO.name,
            "kelas" to "3 Wustho A",
            "waliName" to "Bpk. Kyai Mahfudz",
            "waliPhone" to "0812-9900-1122",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "santri_abdul_karim" to mapOf(
            "userId" to uid,
            "nis" to "ALH-2026-031",
            "name" to "Abdul Karim",
            "marhalah" to Marhalah.ULYA.name,
            "kelas" to "2 Ulya",
            "waliName" to "Bpk. H. Anwar",
            "waliPhone" to "0817-6543-2109",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      seedSantri.forEach { (id, payload) ->
        batch.set(userDoc(uid).collection("santri").document(id), payload)
      }

      // Seed Kurikulum Kitab Salafiyah
      val seedKitab =
        listOf(
          "kitab_safinah" to mapOf(
            "userId" to uid,
            "title" to "Safinatun Najah",
            "fan" to "Fiqh",
            "marhalah" to Marhalah.ULA.name,
            "semester" to "Ganjil 1448 H",
            "ustadzName" to "Ust. H. Mansur",
            "scheduleDay" to "Sabtu & Ahad",
            "scheduleTime" to "18:30 - 19:30",
            "targetBab" to "Thoharoh s/d Bab Sholat",
            "completedBab" to 8L,
            "totalBab" to 12L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "kitab_aqidatul_awam" to mapOf(
            "userId" to uid,
            "title" to "Aqidatul Awam",
            "fan" to "Tauhid",
            "marhalah" to Marhalah.ULA.name,
            "semester" to "Ganjil 1448 H",
            "ustadzName" to "Ustdh. Masruroh",
            "scheduleDay" to "Senin & Rabu",
            "scheduleTime" to "18:30 - 19:30",
            "targetBab" to "Sifat Wajib 20 & Khatam Nadhom",
            "completedBab" to 10L,
            "totalBab" to 10L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "kitab_jurumiyah" to mapOf(
            "userId" to uid,
            "title" to "Matan Al-Jurumiyah",
            "fan" to "Nahwu",
            "marhalah" to Marhalah.ULA.name,
            "semester" to "Ganjil 1448 H",
            "ustadzName" to "Ust. Ahmad Syafi'i",
            "scheduleDay" to "Selasa & Kamis",
            "scheduleTime" to "19:30 - 20:30",
            "targetBab" to "Al-Kalam s/d Marfu'atil Asma'",
            "completedBab" to 7L,
            "totalBab" to 14L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "kitab_imriti" to mapOf(
            "userId" to uid,
            "title" to "Nadhom Al-Imriti",
            "fan" to "Nahwu",
            "marhalah" to Marhalah.WUSTHO.name,
            "semester" to "Ganjil 1448 H",
            "ustadzName" to "Ust. Abdurrahman",
            "scheduleDay" to "Senin & Kamis",
            "scheduleTime" to "19:30 - 20:45",
            "targetBab" to "Bab Kalam s/d Na'ibul Fa'il",
            "completedBab" to 9L,
            "totalBab" to 16L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "kitab_fathul_qorib" to mapOf(
            "userId" to uid,
            "title" to "Fathul Qorib Al-Mujib",
            "fan" to "Fiqh",
            "marhalah" to Marhalah.WUSTHO.name,
            "semester" to "Ganjil 1448 H",
            "ustadzName" to "Ust. H. Cholil",
            "scheduleDay" to "Selasa & Jumat",
            "scheduleTime" to "19:30 - 20:45",
            "targetBab" to "Mu'amalah & Munakahat",
            "completedBab" to 6L,
            "totalBab" to 14L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "kitab_alfiyah" to mapOf(
            "userId" to uid,
            "title" to "Alfiyah Ibn Malik",
            "fan" to "Nahwu & Shorof",
            "marhalah" to Marhalah.ULYA.name,
            "semester" to "Ganjil 1448 H",
            "ustadzName" to "KH. Munawir Hakim",
            "scheduleDay" to "Sabtu - Rabu",
            "scheduleTime" to "20:00 - 21:30",
            "targetBab" to "Bait 1 s/d Bait 500 (Ibtida')",
            "completedBab" to 11L,
            "totalBab" to 20L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      seedKitab.forEach { (id, payload) ->
        batch.set(userDoc(uid).collection("kitab").document(id), payload)
      }

      // Seed Presensi
      val seedPresensi =
        listOf(
          "pres_seed_1" to mapOf(
            "userId" to uid,
            "santriId" to "santri_ahmad_fauzi",
            "santriName" to "Ahmad Fauzi",
            "marhalah" to Marhalah.ULA.name,
            "kitabTitle" to "Safinatun Najah",
            "dateKey" to "18 Des 2026",
            "sessionLabel" to "Ba'da Maghrib",
            "status" to PresensiStatus.HADIR.name,
            "ustadzName" to "Ust. H. Mansur",
            "note" to "Aktif membaca makna pegon",
            "notifiedWali" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "pres_seed_2" to mapOf(
            "userId" to uid,
            "santriId" to "santri_siti_aisyah",
            "santriName" to "Siti Aisyah",
            "marhalah" to Marhalah.ULA.name,
            "kitabTitle" to "Aqidatul Awam",
            "dateKey" to "18 Des 2026",
            "sessionLabel" to "Ba'da Maghrib",
            "status" to PresensiStatus.HADIR.name,
            "ustadzName" to "Ustdh. Masruroh",
            "note" to "Hafalan nadhom lancar",
            "notifiedWali" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "pres_seed_3" to mapOf(
            "userId" to uid,
            "santriId" to "santri_muhammad_zaki",
            "santriName" to "Muhammad Zaki",
            "marhalah" to Marhalah.WUSTHO.name,
            "kitabTitle" to "Nadhom Al-Imriti",
            "dateKey" to "18 Des 2026",
            "sessionLabel" to "Ba'da Isya",
            "status" to PresensiStatus.ALPA.name,
            "ustadzName" to "Ust. Abdurrahman",
            "note" to "Tidak hadir tanpa keterangan",
            "notifiedWali" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "pres_seed_4" to mapOf(
            "userId" to uid,
            "santriId" to "santri_fatimah_zahra",
            "santriName" to "Fatimah Az-Zahra",
            "marhalah" to Marhalah.WUSTHO.name,
            "kitabTitle" to "Fathul Qorib Al-Mujib",
            "dateKey" to "17 Des 2026",
            "sessionLabel" to "Ba'da Isya",
            "status" to PresensiStatus.HADIR.name,
            "ustadzName" to "Ust. H. Cholil",
            "note" to "Hadir tepat waktu",
            "notifiedWali" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "pres_seed_5" to mapOf(
            "userId" to uid,
            "santriId" to "santri_abdul_karim",
            "santriName" to "Abdul Karim",
            "marhalah" to Marhalah.ULYA.name,
            "kitabTitle" to "Alfiyah Ibn Malik",
            "dateKey" to "18 Des 2026",
            "sessionLabel" to "Malam",
            "status" to PresensiStatus.IZIN.name,
            "ustadzName" to "KH. Munawir Hakim",
            "note" to "Izin tugas piket poskestren",
            "notifiedWali" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      seedPresensi.forEach { (id, payload) ->
        batch.set(userDoc(uid).collection("presensi").document(id), payload)
      }

      // Seed Muhafadzoh
      val seedMuhafadzoh =
        listOf(
          "muh_seed_1" to mapOf(
            "userId" to uid,
            "santriId" to "santri_ahmad_fauzi",
            "santriName" to "Ahmad Fauzi",
            "marhalah" to Marhalah.ULA.name,
            "kitabNadhom" to "Aqidatul Awam",
            "baitStart" to 1L,
            "baitEnd" to 38L,
            "totalTargetBaits" to 57L,
            "fluency" to FluencyGrade.MUMTAZ.name,
            "ustadzName" to "Ustdh. Masruroh",
            "notes" to "Makhroj dan lagu nadhom sangat baik",
            "dateKey" to "18 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "muh_seed_2" to mapOf(
            "userId" to uid,
            "santriId" to "santri_muhammad_zaki",
            "santriName" to "Muhammad Zaki",
            "marhalah" to Marhalah.WUSTHO.name,
            "kitabNadhom" to "Nadhom Al-Imriti",
            "baitStart" to 1L,
            "baitEnd" to 112L,
            "totalTargetBaits" to 254L,
            "fluency" to FluencyGrade.JAYYID.name,
            "ustadzName" to "Ust. Abdurrahman",
            "notes" to "Perlu murajaah bab alamat i'rob",
            "dateKey" to "17 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "muh_seed_3" to mapOf(
            "userId" to uid,
            "santriId" to "santri_fatimah_zahra",
            "santriName" to "Fatimah Az-Zahra",
            "marhalah" to Marhalah.WUSTHO.name,
            "kitabNadhom" to "Nadhom Al-Imriti",
            "baitStart" to 1L,
            "baitEnd" to 180L,
            "totalTargetBaits" to 254L,
            "fluency" to FluencyGrade.MUMTAZ.name,
            "ustadzName" to "Ust. Abdurrahman",
            "notes" to "Siap tasmi' semester ganjil",
            "dateKey" to "16 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "muh_seed_4" to mapOf(
            "userId" to uid,
            "santriId" to "santri_abdul_karim",
            "santriName" to "Abdul Karim",
            "marhalah" to Marhalah.ULYA.name,
            "kitabNadhom" to "Alfiyah Ibn Malik",
            "baitStart" to 1L,
            "baitEnd" to 320L,
            "totalTargetBaits" to 1002L,
            "fluency" to FluencyGrade.MAQBUL.name,
            "ustadzName" to "KH. Munawir Hakim",
            "notes" to "Tingkatkan kelancaran bab mubtada khobar",
            "dateKey" to "15 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      seedMuhafadzoh.forEach { (id, payload) ->
        batch.set(userDoc(uid).collection("muhafadzoh").document(id), payload)
      }

      // Seed Syahriyah
      val seedSyahriyah =
        listOf(
          "syh_seed_1" to mapOf(
            "userId" to uid,
            "santriId" to "santri_ahmad_fauzi",
            "santriName" to "Ahmad Fauzi",
            "marhalah" to Marhalah.ULA.name,
            "billingMonth" to "Desember 2026",
            "amountIdr" to 150000L,
            "dueDate" to "10 Des 2026",
            "status" to SyahriyahStatus.BELUM_BAYAR.name,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "syh_seed_2" to mapOf(
            "userId" to uid,
            "santriId" to "santri_muhammad_zaki",
            "santriName" to "Muhammad Zaki",
            "marhalah" to Marhalah.WUSTHO.name,
            "billingMonth" to "Desember 2026",
            "amountIdr" to 175000L,
            "dueDate" to "10 Des 2026",
            "status" to SyahriyahStatus.MENUNGGU_VERIFIKASI.name,
            "paymentMethod" to PaymentMethod.QRIS.name,
            "paidAtLabel" to "18 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "syh_seed_3" to mapOf(
            "userId" to uid,
            "santriId" to "santri_siti_aisyah",
            "santriName" to "Siti Aisyah",
            "marhalah" to Marhalah.ULA.name,
            "billingMonth" to "Desember 2026",
            "amountIdr" to 150000L,
            "dueDate" to "10 Des 2026",
            "status" to SyahriyahStatus.LUNAS.name,
            "paymentMethod" to PaymentMethod.VIRTUAL_ACCOUNT.name,
            "receiptNumber" to "KW-ALH-202612-001",
            "paidAtLabel" to "05 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "syh_seed_4" to mapOf(
            "userId" to uid,
            "santriId" to "santri_abdul_karim",
            "santriName" to "Abdul Karim",
            "marhalah" to Marhalah.ULYA.name,
            "billingMonth" to "Desember 2026",
            "amountIdr" to 200000L,
            "dueDate" to "10 Des 2026",
            "status" to SyahriyahStatus.LUNAS.name,
            "paymentMethod" to PaymentMethod.TUNAI.name,
            "receiptNumber" to "KW-ALH-202612-002",
            "paidAtLabel" to "08 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      seedSyahriyah.forEach { (id, payload) ->
        batch.set(userDoc(uid).collection("syahriyah").document(id), payload)
      }

      // Seed Pengumuman
      val seedPengumuman =
        listOf(
          "ann_seed_1" to mapOf(
            "userId" to uid,
            "title" to "Jadwal Imtihan & Tasmi' Muhafadzoh Semester Ganjil",
            "body" to "Pelaksanaan Imtihan Madrasah Diniyah Al-Hikam Salafiyah dimulai 25 Rajab 1448 H. Syarat kelulusan ujian adalah kehadiran minimal 75% dan setoran nadhom sesuai target marhalah.",
            "category" to AnnouncementCategory.AKADEMIK.name,
            "authorName" to "Bidang Kurikulum Al-Hikam",
            "pinned" to true,
            "dateLabel" to "18 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "ann_seed_2" to mapOf(
            "userId" to uid,
            "title" to "Pembayaran Syahriyah Kini Mendukung QRIS & Virtual Account",
            "body" to "Wali santri dapat melunasi iuran syahriyah bulanan melalui QRIS resmi madrasah atau Virtual Account serta memantau kwitansi digital langsung dari aplikasi.",
            "category" to AnnouncementCategory.KEUANGAN.name,
            "authorName" to "Bendahara Madrasah",
            "pinned" to false,
            "dateLabel" to "12 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "ann_seed_3" to mapOf(
            "userId" to uid,
            "title" to "Khataman Kitab Kuning & Haflah Akhirussanah",
            "body" to "Seluruh wali santri diundang menghadiri pengajian akbar dan wisuda muhafadzoh Aqidatul Awam, Imriti, dan Alfiyah Ibn Malik di aula utama pesantren.",
            "category" to AnnouncementCategory.KEGIATAN.name,
            "authorName" to "Pengurus Pesantren",
            "pinned" to false,
            "dateLabel" to "09 Des 2026",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      seedPengumuman.forEach { (id, payload) ->
        batch.set(userDoc(uid).collection("pengumuman").document(id), payload)
      }

      // Seed Evaluasi / Rapor
      val seedEvaluasi =
        listOf(
          "eval_seed_1" to mapOf(
            "userId" to uid,
            "santriId" to "santri_ahmad_fauzi",
            "santriName" to "Ahmad Fauzi",
            "marhalah" to Marhalah.ULA.name,
            "semester" to "Ganjil 1448 H",
            "nilaiAkhlak" to 94L,
            "nilaiFashohah" to 89L,
            "nilaiPemahamanKitab" to 86L,
            "catatanUstadz" to "Adab takdzim kepada guru sangat baik, teruskan istiqomah muthola'ah kitab Safinah.",
            "ustadzName" to "Ust. H. Mansur",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
          "eval_seed_2" to mapOf(
            "userId" to uid,
            "santriId" to "santri_muhammad_zaki",
            "santriName" to "Muhammad Zaki",
            "marhalah" to Marhalah.WUSTHO.name,
            "semester" to "Ganjil 1448 H",
            "nilaiAkhlak" to 88L,
            "nilaiFashohah" to 85L,
            "nilaiPemahamanKitab" to 90L,
            "catatanUstadz" to "Penguasaan tarkib nahwu Imriti menonjol; tingkatkan kehadiran pada sesi ba'da Isya.",
            "ustadzName" to "Ust. Abdurrahman",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      seedEvaluasi.forEach { (id, payload) ->
        batch.set(userDoc(uid).collection("evaluasi").document(id), payload)
      }

      executeOfflineFirstWrite(OperationType.WRITE, profilePath) { batch.commit() }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, profilePath)
      Result.failure(e)
    }
  }

  suspend fun addSantri(
    uid: String,
    nis: String,
    name: String,
    marhalah: Marhalah,
    kelas: String,
    waliName: String,
    waliPhone: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid) return Result.failure(IllegalStateException("Sesi pengguna tidak cocok."))
    val docRef = userDoc(uid).collection("santri").document()
    val payload =
      mapOf(
        "userId" to uid,
        "nis" to nis.trim().take(30),
        "name" to name.trim().take(80),
        "marhalah" to marhalah.name,
        "kelas" to kelas.trim().take(40),
        "waliName" to waliName.trim().take(80),
        "waliPhone" to waliPhone.trim().take(30).ifBlank { null },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
    return executeOfflineFirstWrite(OperationType.CREATE, docRef.path) { docRef.set(payload) }
  }

  suspend fun addKitab(
    uid: String,
    title: String,
    fan: String,
    marhalah: Marhalah,
    semester: String,
    ustadzName: String,
    scheduleDay: String,
    scheduleTime: String,
    targetBab: String,
    totalBab: Long,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid) return Result.failure(IllegalStateException("Sesi pengguna tidak cocok."))
    val docRef = userDoc(uid).collection("kitab").document()
    val safeTotal = totalBab.coerceIn(1L, 500L)
    val payload =
      mapOf(
        "userId" to uid,
        "title" to title.trim().take(100),
        "fan" to fan.trim().take(50),
        "marhalah" to marhalah.name,
        "semester" to semester.trim().take(40),
        "ustadzName" to ustadzName.trim().take(80),
        "scheduleDay" to scheduleDay.trim().take(30),
        "scheduleTime" to scheduleTime.trim().take(30),
        "targetBab" to targetBab.trim().take(100),
        "completedBab" to 0L,
        "totalBab" to safeTotal,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return executeOfflineFirstWrite(OperationType.CREATE, docRef.path) { docRef.set(payload) }
  }

  suspend fun updateKitabProgress(
    uid: String,
    kitabId: String,
    completedBab: Long,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid || kitabId.isBlank()) {
      return Result.failure(IllegalArgumentException("Data kitab tidak valid."))
    }
    val docRef = userDoc(uid).collection("kitab").document(kitabId)
    val updates =
      mapOf(
        "completedBab" to completedBab.coerceIn(0L, 500L),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return executeOfflineFirstWrite(OperationType.UPDATE, docRef.path) { docRef.update(updates) }
  }

  suspend fun recordPresensi(
    uid: String,
    santri: Santri,
    kitabTitle: String,
    dateKey: String,
    sessionLabel: String,
    status: PresensiStatus,
    ustadzName: String,
    note: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid) return Result.failure(IllegalStateException("Sesi pengguna tidak cocok."))
    val docRef = userDoc(uid).collection("presensi").document()
    val payload =
      mapOf(
        "userId" to uid,
        "santriId" to santri.id.ifBlank { "santri_unknown" }.take(128),
        "santriName" to santri.name.trim().take(80),
        "marhalah" to santri.marhalahEnum.name,
        "kitabTitle" to kitabTitle.trim().take(100),
        "dateKey" to dateKey.trim().take(30),
        "sessionLabel" to sessionLabel.trim().take(60),
        "status" to status.name,
        "ustadzName" to ustadzName.trim().take(80),
        "note" to note.trim().take(300).ifBlank { null },
        "notifiedWali" to (status == PresensiStatus.ALPA),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
    return executeOfflineFirstWrite(OperationType.CREATE, docRef.path) { docRef.set(payload) }
  }

  suspend fun updatePresensiStatus(
    uid: String,
    presensiId: String,
    status: PresensiStatus,
    note: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid || presensiId.isBlank()) {
      return Result.failure(IllegalArgumentException("ID presensi tidak valid."))
    }
    val docRef = userDoc(uid).collection("presensi").document(presensiId)
    val updates =
      mapOf(
        "status" to status.name,
        "note" to note.trim().take(300).ifBlank { null },
        "notifiedWali" to (status == PresensiStatus.ALPA),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
    return executeOfflineFirstWrite(OperationType.UPDATE, docRef.path) { docRef.update(updates) }
  }

  suspend fun recordMuhafadzoh(
    uid: String,
    santri: Santri,
    kitabNadhom: String,
    baitStart: Long,
    baitEnd: Long,
    totalTargetBaits: Long,
    fluency: FluencyGrade,
    ustadzName: String,
    notes: String,
    dateKey: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid) return Result.failure(IllegalStateException("Sesi pengguna tidak cocok."))
    val safeStart = baitStart.coerceIn(1L, 2000L)
    val safeEnd = baitEnd.coerceIn(safeStart, 2000L)
    val safeTarget = totalTargetBaits.coerceIn(1L, 2000L)
    val docRef = userDoc(uid).collection("muhafadzoh").document()
    val payload =
      mapOf(
        "userId" to uid,
        "santriId" to santri.id.ifBlank { "santri_unknown" }.take(128),
        "santriName" to santri.name.trim().take(80),
        "marhalah" to santri.marhalahEnum.name,
        "kitabNadhom" to kitabNadhom.trim().take(100),
        "baitStart" to safeStart,
        "baitEnd" to safeEnd,
        "totalTargetBaits" to safeTarget,
        "fluency" to fluency.name,
        "ustadzName" to ustadzName.trim().take(80),
        "notes" to notes.trim().take(300).ifBlank { null },
        "dateKey" to dateKey.trim().take(30),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }
    return executeOfflineFirstWrite(OperationType.CREATE, docRef.path) { docRef.set(payload) }
  }

  suspend fun createSyahriyahInvoice(
    uid: String,
    santri: Santri,
    billingMonth: String,
    amountIdr: Long,
    dueDate: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid) return Result.failure(IllegalStateException("Sesi pengguna tidak cocok."))
    val docRef = userDoc(uid).collection("syahriyah").document()
    val payload =
      mapOf(
        "userId" to uid,
        "santriId" to santri.id.ifBlank { "santri_unknown" }.take(128),
        "santriName" to santri.name.trim().take(80),
        "marhalah" to santri.marhalahEnum.name,
        "billingMonth" to billingMonth.trim().take(40),
        "amountIdr" to amountIdr.coerceIn(1000L, 100_000_000L),
        "dueDate" to dueDate.trim().take(30),
        "status" to SyahriyahStatus.BELUM_BAYAR.name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return executeOfflineFirstWrite(OperationType.CREATE, docRef.path) { docRef.set(payload) }
  }

  suspend fun submitSyahriyahPayment(
    uid: String,
    invoiceId: String,
    method: PaymentMethod,
    paidAtLabel: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid || invoiceId.isBlank()) {
      return Result.failure(IllegalArgumentException("Tagihan tidak valid."))
    }
    val docRef = userDoc(uid).collection("syahriyah").document(invoiceId)
    val updates =
      mapOf(
        "status" to SyahriyahStatus.MENUNGGU_VERIFIKASI.name,
        "paymentMethod" to method.name,
        "paidAtLabel" to paidAtLabel.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return executeOfflineFirstWrite(OperationType.UPDATE, docRef.path) { docRef.update(updates) }
  }

  suspend fun verifySyahriyahPayment(
    uid: String,
    invoiceId: String,
    method: PaymentMethod,
    receiptNumber: String,
    paidAtLabel: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid || invoiceId.isBlank()) {
      return Result.failure(IllegalArgumentException("Tagihan tidak valid."))
    }
    val docRef = userDoc(uid).collection("syahriyah").document(invoiceId)
    val updates =
      mapOf(
        "status" to SyahriyahStatus.LUNAS.name,
        "paymentMethod" to method.name,
        "receiptNumber" to receiptNumber.trim().take(60),
        "paidAtLabel" to paidAtLabel.trim().take(40),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return executeOfflineFirstWrite(OperationType.UPDATE, docRef.path) { docRef.update(updates) }
  }

  suspend fun publishPengumuman(
    uid: String,
    title: String,
    body: String,
    category: AnnouncementCategory,
    authorName: String,
    pinned: Boolean,
    dateLabel: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid) return Result.failure(IllegalStateException("Sesi pengguna tidak cocok."))
    val docRef = userDoc(uid).collection("pengumuman").document()
    val payload =
      mapOf(
        "userId" to uid,
        "title" to title.trim().take(120),
        "body" to body.trim().take(1000),
        "category" to category.name,
        "authorName" to authorName.trim().take(80),
        "pinned" to pinned,
        "dateLabel" to dateLabel.trim().take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return executeOfflineFirstWrite(OperationType.CREATE, docRef.path) { docRef.set(payload) }
  }

  suspend fun saveEvaluasi(
    uid: String,
    santri: Santri,
    semester: String,
    nilaiAkhlak: Long,
    nilaiFashohah: Long,
    nilaiPemahamanKitab: Long,
    catatanUstadz: String,
    ustadzName: String,
  ): Result<Unit> {
    val activeUid = requireUserId()
    if (activeUid != uid) return Result.failure(IllegalStateException("Sesi pengguna tidak cocok."))
    val docRef = userDoc(uid).collection("evaluasi").document()
    val payload =
      mapOf(
        "userId" to uid,
        "santriId" to santri.id.ifBlank { "santri_unknown" }.take(128),
        "santriName" to santri.name.trim().take(80),
        "marhalah" to santri.marhalahEnum.name,
        "semester" to semester.trim().take(40),
        "nilaiAkhlak" to nilaiAkhlak.coerceIn(0L, 100L),
        "nilaiFashohah" to nilaiFashohah.coerceIn(0L, 100L),
        "nilaiPemahamanKitab" to nilaiPemahamanKitab.coerceIn(0L, 100L),
        "catatanUstadz" to catatanUstadz.trim().take(500),
        "ustadzName" to ustadzName.trim().take(80),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return executeOfflineFirstWrite(OperationType.CREATE, docRef.path) { docRef.set(payload) }
  }

  companion object {
    private const val TAG = "MadrasahRepo"

    fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
      val databaseId = appContext.getString(R.string.firestore_database_id)
      val instance = FirebaseFirestore.getInstance(databaseId)
      try {
        val settings = firestoreSettings {
          setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
        }
        instance.firestoreSettings = settings
      } catch (e: Exception) {
        Log.d(TAG, "Firestore settings already initialized: ${e.message}")
      }
      return instance
    }
  }
}
