package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnnouncementCategory
import com.example.data.ConnectivityObserver
import com.example.data.EvaluasiSantri
import com.example.data.FluencyGrade
import com.example.data.KitabKurikulum
import com.example.data.MadrasahRepository
import com.example.data.Marhalah
import com.example.data.MuhafadzohRecord
import com.example.data.PaymentMethod
import com.example.data.Pengumuman
import com.example.data.PresensiRecord
import com.example.data.PresensiStatus
import com.example.data.Santri
import com.example.data.SnapshotBatch
import com.example.data.SyahriyahInvoice
import com.example.data.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class MadrasahViewModel(
  private val repository: MadrasahRepository,
  connectivityObserver: ConnectivityObserver,
  private val currentUserId: String,
  private val userDisplayName: String,
  private val userEmail: String?,
) : ViewModel() {

  private val _activeRole = MutableStateFlow(UserRole.WALI_SANTRI)
  val activeRole: StateFlow<UserRole> = _activeRole.asStateFlow()

  private val _selectedMarhalah = MutableStateFlow<Marhalah?>(null)
  val selectedMarhalah: StateFlow<Marhalah?> = _selectedMarhalah.asStateFlow()

  private val _selectedSantriId = MutableStateFlow<String?>(null)
  val selectedSantriId: StateFlow<String?> = _selectedSantriId.asStateFlow()

  private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

  val isOnline: StateFlow<Boolean> =
    connectivityObserver.isOnlineFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = connectivityObserver.isCurrentlyOnline(),
    )

  private fun <T> Flow<SnapshotBatch<T>>.toUiState(label: String): StateFlow<UiState<SnapshotBatch<T>>> =
    this.map<SnapshotBatch<T>, UiState<SnapshotBatch<T>>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.message ?: "Gagal memuat $label"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  val santriState: StateFlow<UiState<SnapshotBatch<Santri>>> =
    repository.observeSantri(currentUserId).toUiState("data santri")

  val kitabState: StateFlow<UiState<SnapshotBatch<KitabKurikulum>>> =
    repository.observeKitab(currentUserId).toUiState("kurikulum kitab")

  val presensiState: StateFlow<UiState<SnapshotBatch<PresensiRecord>>> =
    repository.observePresensi(currentUserId).toUiState("presensi")

  val muhafadzohState: StateFlow<UiState<SnapshotBatch<MuhafadzohRecord>>> =
    repository.observeMuhafadzoh(currentUserId).toUiState("muhafadzoh")

  val syahriyahState: StateFlow<UiState<SnapshotBatch<SyahriyahInvoice>>> =
    repository.observeSyahriyah(currentUserId).toUiState("syahriyah")

  val pengumumanState: StateFlow<UiState<SnapshotBatch<Pengumuman>>> =
    repository.observePengumuman(currentUserId).toUiState("pengumuman")

  val evaluasiState: StateFlow<UiState<SnapshotBatch<EvaluasiSantri>>> =
    repository.observeEvaluasi(currentUserId).toUiState("evaluasi")

  val pendingWritesCount: StateFlow<Int> =
    combine(
      santriState,
      kitabState,
      presensiState,
      muhafadzohState,
      syahriyahState,
      pengumumanState,
      evaluasiState,
    ) { states ->
      states.sumOf { state ->
        (state as? UiState.Success)?.data?.pendingWrites ?: 0
      }
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue = 0,
    )

  init {
    viewModelScope.launch {
      val seedResult = repository.ensureWorkspaceSeeded(currentUserId, userDisplayName, userEmail)
      seedResult.onFailure { e ->
        _snackbarMessages.tryEmit(e.localizedMessage ?: "Gagal menyiapkan data awal madrasah")
      }
    }
  }

  fun setRole(role: UserRole) {
    _activeRole.value = role
  }

  fun setMarhalahFilter(marhalah: Marhalah?) {
    _selectedMarhalah.value = marhalah
  }

  fun setSelectedSantriId(santriId: String?) {
    _selectedSantriId.value = santriId
  }

  private fun notifyResult(result: Result<Unit>, onlineSuccessMsg: String) {
    result.onSuccess {
      val suffix = if (isOnline.value) "" else " (tersimpan offline, menunggu sinkronisasi)"
      _snackbarMessages.tryEmit(onlineSuccessMsg + suffix)
    }.onFailure { e ->
      _snackbarMessages.tryEmit(e.localizedMessage ?: "Terjadi kesalahan saat menyimpan data")
    }
  }

  fun addSantri(
    nis: String,
    name: String,
    marhalah: Marhalah,
    kelas: String,
    waliName: String,
    waliPhone: String,
  ) {
    viewModelScope.launch {
      val res = repository.addSantri(currentUserId, nis, name, marhalah, kelas, waliName, waliPhone)
      notifyResult(res, "Data santri $name berhasil ditambahkan")
    }
  }

  fun addKitab(
    title: String,
    fan: String,
    marhalah: Marhalah,
    semester: String,
    ustadzName: String,
    scheduleDay: String,
    scheduleTime: String,
    targetBab: String,
    totalBab: Long,
  ) {
    viewModelScope.launch {
      val res =
        repository.addKitab(
          uid = currentUserId,
          title = title,
          fan = fan,
          marhalah = marhalah,
          semester = semester,
          ustadzName = ustadzName,
          scheduleDay = scheduleDay,
          scheduleTime = scheduleTime,
          targetBab = targetBab,
          totalBab = totalBab,
        )
      notifyResult(res, "Kitab $title ditambahkan ke kurikulum")
    }
  }

  fun incrementKitabProgress(kitab: KitabKurikulum, delta: Long) {
    val nextBab = (kitab.completedBab + delta).coerceIn(0L, kitab.totalBab)
    if (nextBab == kitab.completedBab) return
    viewModelScope.launch {
      val res = repository.updateKitabProgress(currentUserId, kitab.id, nextBab)
      notifyResult(res, "Progres ${kitab.title} diperbarui ($nextBab/${kitab.totalBab} bab)")
    }
  }

  fun recordPresensi(
    santri: Santri,
    kitabTitle: String,
    dateKey: String,
    sessionLabel: String,
    status: PresensiStatus,
    ustadzName: String,
    note: String,
  ) {
    viewModelScope.launch {
      val res =
        repository.recordPresensi(
          uid = currentUserId,
          santri = santri,
          kitabTitle = kitabTitle,
          dateKey = dateKey,
          sessionLabel = sessionLabel,
          status = status,
          ustadzName = ustadzName,
          note = note,
        )
      val alpaNotice =
        if (status == PresensiStatus.ALPA) " & notifikasi wali tercatat" else ""
      notifyResult(res, "Presensi ${santri.name} (${status.label}) disimpan$alpaNotice")
    }
  }

  fun updatePresensiStatus(record: PresensiRecord, newStatus: PresensiStatus, note: String) {
    viewModelScope.launch {
      val res = repository.updatePresensiStatus(currentUserId, record.id, newStatus, note)
      notifyResult(res, "Status presensi ${record.santriName} diubah ke ${newStatus.label}")
    }
  }

  fun recordMuhafadzoh(
    santri: Santri,
    kitabNadhom: String,
    baitStart: Long,
    baitEnd: Long,
    totalTargetBaits: Long,
    fluency: FluencyGrade,
    ustadzName: String,
    notes: String,
    dateKey: String,
  ) {
    viewModelScope.launch {
      val res =
        repository.recordMuhafadzoh(
          uid = currentUserId,
          santri = santri,
          kitabNadhom = kitabNadhom,
          baitStart = baitStart,
          baitEnd = baitEnd,
          totalTargetBaits = totalTargetBaits,
          fluency = fluency,
          ustadzName = ustadzName,
          notes = notes,
          dateKey = dateKey,
        )
      notifyResult(res, "Setoran ${santri.name} (Bait $baitStart–$baitEnd, ${fluency.label}) tercatat")
    }
  }

  fun createSyahriyahInvoice(
    santri: Santri,
    billingMonth: String,
    amountIdr: Long,
    dueDate: String,
  ) {
    viewModelScope.launch {
      val res =
        repository.createSyahriyahInvoice(
          uid = currentUserId,
          santri = santri,
          billingMonth = billingMonth,
          amountIdr = amountIdr,
          dueDate = dueDate,
        )
      notifyResult(res, "Tagihan syahriyah ${santri.name} ($billingMonth) diterbitkan")
    }
  }

  fun submitSyahriyahPayment(invoice: SyahriyahInvoice, method: PaymentMethod) {
    viewModelScope.launch {
      val res =
        repository.submitSyahriyahPayment(
          uid = currentUserId,
          invoiceId = invoice.id,
          method = method,
          paidAtLabel = todayShortLabel(),
        )
      notifyResult(res, "Konfirmasi ${method.label} dikirim untuk verifikasi bendahara")
    }
  }

  fun verifySyahriyahPayment(invoice: SyahriyahInvoice, method: PaymentMethod) {
    val suffix = invoice.id.takeLast(4).uppercase().ifBlank { "1001" }
    val receipt = "KW-ALH-202612-$suffix"
    viewModelScope.launch {
      val res =
        repository.verifySyahriyahPayment(
          uid = currentUserId,
          invoiceId = invoice.id,
          method = method,
          receiptNumber = receipt,
          paidAtLabel = todayShortLabel(),
        )
      notifyResult(res, "Syahriyah ${invoice.santriName} diverifikasi Lunas ($receipt)")
    }
  }

  fun publishPengumuman(
    title: String,
    body: String,
    category: AnnouncementCategory,
    pinned: Boolean,
  ) {
    viewModelScope.launch {
      val res =
        repository.publishPengumuman(
          uid = currentUserId,
          title = title,
          body = body,
          category = category,
          authorName = userDisplayName.ifBlank { "Pengurus Madrasah" },
          pinned = pinned,
          dateLabel = todayShortLabel(),
        )
      notifyResult(res, "Pengumuman madrasah berhasil diterbitkan")
    }
  }

  fun saveEvaluasi(
    santri: Santri,
    semester: String,
    nilaiAkhlak: Long,
    nilaiFashohah: Long,
    nilaiPemahamanKitab: Long,
    catatanUstadz: String,
    ustadzName: String,
  ) {
    viewModelScope.launch {
      val res =
        repository.saveEvaluasi(
          uid = currentUserId,
          santri = santri,
          semester = semester,
          nilaiAkhlak = nilaiAkhlak,
          nilaiFashohah = nilaiFashohah,
          nilaiPemahamanKitab = nilaiPemahamanKitab,
          catatanUstadz = catatanUstadz,
          ustadzName = ustadzName,
        )
      notifyResult(res, "Evaluasi rapor ${santri.name} berhasil disimpan")
    }
  }

  companion object {
    private const val TAG = "MadrasahVM"
    private const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
