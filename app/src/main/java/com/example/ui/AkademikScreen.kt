package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.KitabKurikulum
import com.example.data.Marhalah
import com.example.data.PresensiRecord
import com.example.data.PresensiStatus
import com.example.data.Santri
import com.example.data.UserRole
import com.example.ui.theme.StatusJayyid
import com.example.ui.theme.StatusJayyidBg
import com.example.ui.theme.StatusMaqbul
import com.example.ui.theme.StatusMaqbulBg
import com.example.ui.theme.StatusMardud
import com.example.ui.theme.StatusMardudBg
import com.example.ui.theme.StatusMumtaz
import com.example.ui.theme.StatusMumtazBg

@Composable
fun AkademikScreen(
  activeRole: UserRole,
  selectedMarhalah: Marhalah?,
  onSelectMarhalah: (Marhalah?) -> Unit,
  santriList: List<Santri>,
  kitabList: List<KitabKurikulum>,
  presensiList: List<PresensiRecord>,
  defaultUstadzName: String,
  onRecordPresensi: (Santri, String, String, String, PresensiStatus, String, String) -> Unit,
  onAddKitab: (String, String, Marhalah, String, String, String, String, String, Long) -> Unit,
  onIncrementKitabProgress: (KitabKurikulum, Long) -> Unit,
) {
  var subTab by remember { mutableIntStateOf(0) } // 0 = Presensi, 1 = Kurikulum Kitab
  var showPresensiDialog by remember { mutableStateOf(false) }
  var showAddKitabDialog by remember { mutableStateOf(false) }

  val filteredPresensi =
    remember(presensiList, selectedMarhalah) {
      if (selectedMarhalah == null) presensiList
      else presensiList.filter { it.marhalahEnum == selectedMarhalah }
    }

  val filteredKitab =
    remember(kitabList, selectedMarhalah) {
      if (selectedMarhalah == null) kitabList
      else kitabList.filter { it.marhalahEnum == selectedMarhalah }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = subTab == 0,
          onClick = { subTab = 0 },
          shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
          modifier = Modifier.testTag("tab_presensi"),
        ) {
          Text("Presensi Harian")
        }
        SegmentedButton(
          selected = subTab == 1,
          onClick = { subTab = 1 },
          shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
          modifier = Modifier.testTag("tab_kurikulum"),
        ) {
          Text("Kurikulum Kitab")
        }
      }

      MarhalahFilterRow(selected = selectedMarhalah, onSelect = onSelectMarhalah)
    }

    if (subTab == 0) {
      PresensiListView(
        activeRole = activeRole,
        santriList = santriList,
        presensiList = filteredPresensi,
        onOpenRecord = { showPresensiDialog = true },
      )
    } else {
      KurikulumKitabView(
        activeRole = activeRole,
        kitabList = filteredKitab,
        onIncrementProgress = onIncrementKitabProgress,
        onOpenAddKitab = { showAddKitabDialog = true },
      )
    }
  }

  if (showPresensiDialog && santriList.isNotEmpty()) {
    RecordPresensiDialog(
      santriList = santriList,
      kitabList = kitabList,
      defaultUstadz = defaultUstadzName,
      onDismiss = { showPresensiDialog = false },
      onConfirm = { santri, kitabTitle, session, status, ustadz, note ->
        onRecordPresensi(santri, kitabTitle, todayShortLabel(), session, status, ustadz, note)
        showPresensiDialog = false
      },
    )
  }

  if (showAddKitabDialog) {
    AddKitabDialog(
      onDismiss = { showAddKitabDialog = false },
      onConfirm = { title, fan, marhalah, semester, ustadz, day, time, target, totalBab ->
        onAddKitab(title, fan, marhalah, semester, ustadz, day, time, target, totalBab)
        showAddKitabDialog = false
      },
    )
  }
}

@Composable
private fun PresensiListView(
  activeRole: UserRole,
  santriList: List<Santri>,
  presensiList: List<PresensiRecord>,
  onOpenRecord: () -> Unit,
) {
  // Compute automated attendance percentage per santri for exam eligibility (75% threshold)
  val attendanceSummary =
    remember(santriList, presensiList) {
      santriList.mapNotNull { santri ->
        val logs = presensiList.filter { it.santriId == santri.id }
        if (logs.isEmpty()) null
        else {
          val hadir = logs.count { it.statusEnum == PresensiStatus.HADIR }
          val pct = (hadir * 100) / logs.size
          Triple(santri, logs.size, pct)
        }
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (activeRole == UserRole.ASATIDZ || activeRole == UserRole.PENGURUS) {
      item {
        Button(
          onClick = onOpenRecord,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_catat_presensi"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Catat Presensi Sesi Kitab (Offline-First)")
        }
      }
    }

    if (attendanceSummary.isNotEmpty()) {
      item {
        SectionHeader(title = "Rekap Syarat Ujian (Min. 75%)")
      }
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          items(attendanceSummary) { (santri, totalSessions, pct) ->
            val eligible = pct >= 75
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
              modifier = Modifier.width(190.dp),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = santri.name,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                )
                Text(
                  text = "${santri.marhalahEnum.label} • $totalSessions Sesi",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (eligible) StatusMumtaz else StatusMardud,
                  )
                  StatusBadge(
                    text = if (eligible) "Layak Ujian" else "Kurang",
                    backgroundColor = if (eligible) StatusMumtazBg else StatusMardudBg,
                    textColor = if (eligible) StatusMumtaz else StatusMardud,
                  )
                }
              }
            }
          }
        }
      }
    }

    item {
      SectionHeader(title = "Riwayat Presensi Kitab")
    }

    if (presensiList.isEmpty()) {
      item {
        EmptyModuleState(
          icon = Icons.Filled.FactCheck,
          title = "Belum ada data presensi",
          subtitle = "Asatidz dapat mencatat presensi santri per sesi kitab meski sinyal terbatas.",
        )
      }
    } else {
      items(presensiList, key = { it.id }) { rec ->
        PresensiRecordCard(rec)
      }
    }
    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun PresensiRecordCard(rec: PresensiRecord) {
  val (bg, fg) =
    when (rec.statusEnum) {
      PresensiStatus.HADIR -> StatusMumtazBg to StatusMumtaz
      PresensiStatus.SAKIT -> StatusJayyidBg to StatusJayyid
      PresensiStatus.IZIN -> StatusMaqbulBg to StatusMaqbul
      PresensiStatus.ALPA -> StatusMardudBg to StatusMardud
    }

  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = rec.santriName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${rec.kitabTitle} • ${rec.marhalahEnum.label}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        StatusBadge(text = rec.statusEnum.label, backgroundColor = bg, textColor = fg)
      }
      Text(
        text = "${rec.dateKey} (${rec.sessionLabel}) • ${rec.ustadzName}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (rec.note.isNotBlank()) {
        Text(
          text = rec.note,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (rec.notifiedWali) {
        Text(
          text = "Notifikasi ketidakhadiran telah dikirim ke Wali Santri",
          style = MaterialTheme.typography.labelSmall,
          color = StatusMardud,
        )
      }
    }
  }
}

@Composable
private fun KurikulumKitabView(
  activeRole: UserRole,
  kitabList: List<KitabKurikulum>,
  onIncrementProgress: (KitabKurikulum, Long) -> Unit,
  onOpenAddKitab: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (activeRole == UserRole.PENGURUS) {
      item {
        Button(
          onClick = onOpenAddKitab,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_tambah_kitab"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Tambah Kitab & Jadwal Mengajar")
        }
      }
    }

    if (kitabList.isEmpty()) {
      item {
        EmptyModuleState(
          icon = Icons.Filled.MenuBook,
          title = "Kurikulum kitab belum tersedia",
          subtitle = "Pengurus dapat memetakan kitab kuning dan jadwal mengajar per marhalah.",
        )
      }
    } else {
      items(kitabList, key = { it.id }) { kitab ->
        KitabCard(
          kitab = kitab,
          canEditProgress = activeRole == UserRole.ASATIDZ || activeRole == UserRole.PENGURUS,
          onIncrement = { onIncrementProgress(kitab, 1L) },
        )
      }
    }
    item { Spacer(modifier = Modifier.height(12.dp)) }
  }
}

@Composable
private fun KitabCard(
  kitab: KitabKurikulum,
  canEditProgress: Boolean,
  onIncrement: () -> Unit,
) {
  val progress =
    if (kitab.totalBab > 0) (kitab.completedBab.toFloat() / kitab.totalBab.toFloat()).coerceIn(0f, 1f)
    else 0f

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusBadge(
          text = "${kitab.fan} • ${kitab.marhalahEnum.label}",
          backgroundColor = MaterialTheme.colorScheme.primaryContainer,
          textColor = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
          text = kitab.semester,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = kitab.title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Target Khatam: ${kitab.targetBab}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Schedule,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "${kitab.scheduleDay} (${kitab.scheduleTime}) • ${kitab.ustadzName}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Capaian Bab",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "${kitab.completedBab} / ${kitab.totalBab} Bab",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
        )
      }

      if (canEditProgress && kitab.completedBab < kitab.totalBab) {
        OutlinedButton(
          onClick = onIncrement,
          modifier = Modifier.align(Alignment.End),
          shape = RoundedCornerShape(10.dp),
        ) {
          Text("Catat +1 Bab Khatam")
        }
      }
    }
  }
}

@Composable
private fun RecordPresensiDialog(
  santriList: List<Santri>,
  kitabList: List<KitabKurikulum>,
  defaultUstadz: String,
  onDismiss: () -> Unit,
  onConfirm: (Santri, String, String, PresensiStatus, String, String) -> Unit,
) {
  var selectedSantri by remember { mutableStateOf(santriList.first()) }
  val kitabTitles = remember(kitabList) { kitabList.map { it.title }.ifEmpty { listOf("Safinatun Najah") } }
  var selectedKitab by remember { mutableStateOf(kitabTitles.first()) }
  var sessionLabel by remember { mutableStateOf("Ba'da Maghrib") }
  var selectedStatus by remember { mutableStateOf(PresensiStatus.HADIR) }
  var ustadzName by remember { mutableStateOf(defaultUstadz.ifBlank { "Ust. H. Mansur" }) }
  var note by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Catat Presensi Santri") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pilih Santri", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(santriList) { s ->
            FilterChip(
              selected = selectedSantri.id == s.id,
              onClick = { selectedSantri = s },
              label = { Text(s.name) },
            )
          }
        }
        Text("Kitab / Pelajaran", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(kitabTitles) { title ->
            FilterChip(
              selected = selectedKitab == title,
              onClick = { selectedKitab = title },
              label = { Text(title) },
            )
          }
        }
        Text("Status Kehadiran", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(PresensiStatus.entries) { st ->
            FilterChip(
              selected = selectedStatus == st,
              onClick = { selectedStatus = st },
              label = { Text(st.label) },
            )
          }
        }
        OutlinedTextField(
          value = sessionLabel,
          onValueChange = { sessionLabel = it },
          label = { Text("Sesi Jam Pelajaran") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = ustadzName,
          onValueChange = { ustadzName = it },
          label = { Text("Asatidz Pengajar") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("Catatan (Opsional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(selectedSantri, selectedKitab, sessionLabel, selectedStatus, ustadzName, note)
        },
        enabled = sessionLabel.trim().length >= 2 && ustadzName.trim().length >= 2,
      ) {
        Text("Simpan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@Composable
private fun AddKitabDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String, Marhalah, String, String, String, String, String, Long) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var fan by remember { mutableStateOf("Fiqh") }
  var marhalah by remember { mutableStateOf(Marhalah.ULA) }
  var semester by remember { mutableStateOf("Ganjil 1448 H") }
  var ustadz by remember { mutableStateOf("") }
  var day by remember { mutableStateOf("Senin & Kamis") }
  var time by remember { mutableStateOf("19:30 - 20:30") }
  var targetBab by remember { mutableStateOf("") }
  var totalBab by remember { mutableStateOf("12") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Tambah Kurikulum Kitab") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Nama Kitab Kuning") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = fan,
            onValueChange = { fan = it },
            label = { Text("Fan Ilmu") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = totalBab,
            onValueChange = { totalBab = it.filter(Char::isDigit).take(3) },
            label = { Text("Total Bab") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(Marhalah.entries) { m ->
            FilterChip(
              selected = marhalah == m,
              onClick = { marhalah = m },
              label = { Text(m.label) },
            )
          }
        }
        OutlinedTextField(
          value = ustadz,
          onValueChange = { ustadz = it },
          label = { Text("Ustadz Pengampu") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = targetBab,
          onValueChange = { targetBab = it },
          label = { Text("Target Khatam") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = day,
            onValueChange = { day = it },
            label = { Text("Hari") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = time,
            onValueChange = { time = it },
            label = { Text("Jam") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            title,
            fan,
            marhalah,
            semester,
            ustadz,
            day,
            time,
            targetBab,
            (totalBab.toLongOrNull() ?: 12L).coerceIn(1L, 500L),
          )
        },
        enabled = title.trim().length >= 2 && ustadz.trim().length >= 2 && targetBab.trim().isNotEmpty(),
      ) {
        Text("Simpan Kitab")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
