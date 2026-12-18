package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String, val subtitle: String) {
  WALI_SANTRI("Wali Santri", "Pantau presensi, hafalan, jadwal & syahriyah"),
  ASATIDZ("Asatidz", "Input presensi, setoran muhafadzoh & evaluasi"),
  PENGURUS("Pengurus", "Data induk, kurikulum, tarif & verifikasi kas"),
}

enum class Marhalah(val label: String) {
  ULA("Ula"),
  WUSTHO("Wustho"),
  ULYA("Ulya"),
  ;

  companion object {
    fun safeFrom(raw: String): Marhalah =
      entries.firstOrNull { it.name == raw } ?: ULA
  }
}

enum class PresensiStatus(val label: String) {
  HADIR("Hadir"),
  SAKIT("Sakit"),
  IZIN("Izin"),
  ALPA("Alpa"),
  ;

  companion object {
    fun safeFrom(raw: String): PresensiStatus =
      entries.firstOrNull { it.name == raw } ?: HADIR
  }
}

enum class FluencyGrade(val label: String, val weight: Int) {
  MUMTAZ("Mumtaz", 4),
  JAYYID("Jayyid", 3),
  MAQBUL("Maqbul", 2),
  MARDUD("Mardud", 1),
  ;

  companion object {
    fun safeFrom(raw: String): FluencyGrade =
      entries.firstOrNull { it.name == raw } ?: JAYYID
  }
}

enum class SyahriyahStatus(val label: String) {
  BELUM_BAYAR("Belum Bayar"),
  MENUNGGU_VERIFIKASI("Menunggu Verifikasi"),
  LUNAS("Lunas"),
  ;

  companion object {
    fun safeFrom(raw: String): SyahriyahStatus =
      entries.firstOrNull { it.name == raw } ?: BELUM_BAYAR
  }
}

enum class PaymentMethod(val label: String) {
  QRIS("QRIS Pesantren"),
  VIRTUAL_ACCOUNT("Virtual Account"),
  TUNAI("Tunai Bendahara"),
  ;

  companion object {
    fun safeFrom(raw: String): PaymentMethod =
      entries.firstOrNull { it.name == raw } ?: QRIS
  }
}

enum class AnnouncementCategory(val label: String) {
  AKADEMIK("Akademik"),
  KEUANGAN("Keuangan"),
  KEGIATAN("Kegiatan"),
  ;

  companion object {
    fun safeFrom(raw: String): AnnouncementCategory =
      entries.firstOrNull { it.name == raw } ?: AKADEMIK
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String = "",
  val madrasahName: String = "Madrasah Diniyah Al-Hikam Salafiyah",
  val seeded: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Santri(
  @DocumentId val id: String = "",
  val userId: String = "",
  val nis: String = "",
  val name: String = "",
  val marhalah: String = Marhalah.ULA.name,
  val kelas: String = "",
  val waliName: String = "",
  val waliPhone: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val marhalahEnum: Marhalah
    get() = Marhalah.safeFrom(marhalah)
}

@Keep
@IgnoreExtraProperties
data class KitabKurikulum(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val fan: String = "",
  val marhalah: String = Marhalah.ULA.name,
  val semester: String = "",
  val ustadzName: String = "",
  val scheduleDay: String = "",
  val scheduleTime: String = "",
  val targetBab: String = "",
  val completedBab: Long = 0L,
  val totalBab: Long = 1L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val marhalahEnum: Marhalah
    get() = Marhalah.safeFrom(marhalah)
}

@Keep
@IgnoreExtraProperties
data class PresensiRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val santriId: String = "",
  val santriName: String = "",
  val marhalah: String = Marhalah.ULA.name,
  val kitabTitle: String = "",
  val dateKey: String = "",
  val sessionLabel: String = "",
  val status: String = PresensiStatus.HADIR.name,
  val ustadzName: String = "",
  val note: String = "",
  val notifiedWali: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val marhalahEnum: Marhalah
    get() = Marhalah.safeFrom(marhalah)

  val statusEnum: PresensiStatus
    get() = PresensiStatus.safeFrom(status)
}

@Keep
@IgnoreExtraProperties
data class MuhafadzohRecord(
  @DocumentId val id: String = "",
  val userId: String = "",
  val santriId: String = "",
  val santriName: String = "",
  val marhalah: String = Marhalah.ULA.name,
  val kitabNadhom: String = "",
  val baitStart: Long = 1L,
  val baitEnd: Long = 1L,
  val totalTargetBaits: Long = 57L,
  val fluency: String = FluencyGrade.JAYYID.name,
  val ustadzName: String = "",
  val notes: String = "",
  val dateKey: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val marhalahEnum: Marhalah
    get() = Marhalah.safeFrom(marhalah)

  val fluencyEnum: FluencyGrade
    get() = FluencyGrade.safeFrom(fluency)
}

@Keep
@IgnoreExtraProperties
data class SyahriyahInvoice(
  @DocumentId val id: String = "",
  val userId: String = "",
  val santriId: String = "",
  val santriName: String = "",
  val marhalah: String = Marhalah.ULA.name,
  val billingMonth: String = "",
  val amountIdr: Long = 0L,
  val dueDate: String = "",
  val status: String = SyahriyahStatus.BELUM_BAYAR.name,
  val paymentMethod: String = "",
  val receiptNumber: String = "",
  val paidAtLabel: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val marhalahEnum: Marhalah
    get() = Marhalah.safeFrom(marhalah)

  val statusEnum: SyahriyahStatus
    get() = SyahriyahStatus.safeFrom(status)
}

@Keep
@IgnoreExtraProperties
data class Pengumuman(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val body: String = "",
  val category: String = AnnouncementCategory.AKADEMIK.name,
  val authorName: String = "",
  val pinned: Boolean = false,
  val dateLabel: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val categoryEnum: AnnouncementCategory
    get() = AnnouncementCategory.safeFrom(category)
}

@Keep
@IgnoreExtraProperties
data class EvaluasiSantri(
  @DocumentId val id: String = "",
  val userId: String = "",
  val santriId: String = "",
  val santriName: String = "",
  val marhalah: String = Marhalah.ULA.name,
  val semester: String = "",
  val nilaiAkhlak: Long = 0L,
  val nilaiFashohah: Long = 0L,
  val nilaiPemahamanKitab: Long = 0L,
  val catatanUstadz: String = "",
  val ustadzName: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val marhalahEnum: Marhalah
    get() = Marhalah.safeFrom(marhalah)
}
