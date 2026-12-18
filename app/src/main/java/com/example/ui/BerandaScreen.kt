package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AnnouncementCategory
import com.example.data.EvaluasiSantri
import com.example.data.KitabKurikulum
import com.example.data.MuhafadzohRecord
import com.example.data.Pengumuman
import com.example.data.PresensiRecord
import com.example.data.PresensiStatus
import com.example.data.Santri
import com.example.data.SyahriyahInvoice
import com.example.data.SyahriyahStatus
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
fun BerandaScreen(
  activeRole: UserRole,
  onSelectRole: (UserRole) -> Unit,
  userDisplayName: String,
  santriList: List<Santri>,
  selectedSantriId: String?,
  onSelectSantriId: (String?) -> Unit,
  kitabList: List<KitabKurikulum>,
  presensiList: List<PresensiRecord>,
  muhafadzohList: List<MuhafadzohRecord>,
  syahriyahList: List<SyahriyahInvoice>,
  pengumumanList: List<Pengumuman>,
  evaluasiList: List<EvaluasiSantri>,
  onPublishPengumuman: (String, String, AnnouncementCategory, Boolean) -> Unit,
  onSaveEvaluasi: (Santri, String, Long, Long, Long, String, String) -> Unit,
  onNavigateToTab: (AppTab) -> Unit,
) {
  var showPublishDialog by remember { mutableStateOf(false) }
  var showEvaluasiDialog by remember { mutableStateOf(false) }

  val activeSantri =
    remember(santriList, selectedSantriId) {
      santriList.firstOrNull { it.id == selectedSantriId } ?: santriList.firstOrNull()
    }

  val alpaAlerts =
    remember(presensiList, activeSantri, activeRole) {
      presensiList.filter {
        it.statusEnum == PresensiStatus.ALPA &&
          (activeRole != UserRole.WALI_SANTRI || activeSantri == null || it.santriId == activeSantri.id)
      }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Role Switcher Card (RBAC Access Preview)
    item {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Portal Peran (RBAC)",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(UserRole.entries) { role ->
            FilterChip(
              selected = activeRole == role,
              onClick = { onSelectRole(role) },
              label = { Text(role.label) },
              modifier = Modifier.testTag("role_chip_${role.name.lowercase()}"),
            )
          }
        }
      }
    }

    // 2. Hero Madrasah Card
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(172.dp)
            .clip(RoundedCornerShape(22.dp)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_madrasah_banner_1797594811528),
          contentDescription = stringResource(R.string.cd_madrasah_banner),
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  colors =
                    listOf(
                      Color(0xFF0A3A2C).copy(alpha = 0.92f),
                      Color(0xFF0A3A2C).copy(alpha = 0.55f),
                    )
                )
              )
        )
        Column(
          modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          RolePill(role = activeRole)
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = "Assalamu'alaikum, ${userDisplayName.substringBefore(' ').ifBlank { "Warga Madrasah" }}",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
          )
          Text(
            text = activeRole.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.9f),
          )
        }
      }
    }

    // 3. Wali Santri selector when in Wali Santri mode
    if (activeRole == UserRole.WALI_SANTRI && santriList.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Santri yang Dipantau",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(santriList) { santri ->
              val isSelected = activeSantri?.id == santri.id
              FilterChip(
                selected = isSelected,
                onClick = { onSelectSantriId(santri.id) },
                label = { Text("${santri.name} (${santri.marhalahEnum.label})") },
              )
            }
          }
        }
      }
    }

    // 4. Real-time Alpa Notification Banner
    if (alpaAlerts.isNotEmpty()) {
      item {
        Surface(
          color = StatusMardudBg,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().clickable { onNavigateToTab(AppTab.AKADEMIK) },
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = StatusMardud,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Notifikasi Presensi Alpa (${alpaAlerts.size})",
                style = MaterialTheme.typography.titleSmall,
                color = StatusMardud,
              )
              val first = alpaAlerts.first()
              Text(
                text =
                  "${first.santriName} tidak hadir tanpa keterangan pada ${first.kitabTitle} (${first.dateKey}).",
                style = MaterialTheme.typography.bodySmall,
                color = StatusMardud.copy(alpha = 0.9f),
              )
            }
          }
        }
      }
    }

    // 5. Role-Specific KPI Summary Cards
    item {
      RoleKpiGrid(
        activeRole = activeRole,
        activeSantri = activeSantri,
        santriList = santriList,
        kitabList = kitabList,
        presensiList = presensiList,
        muhafadzohList = muhafadzohList,
        syahriyahList = syahriyahList,
        onNavigateToTab = onNavigateToTab,
      )
    }

    // 6. Pengumuman Madrasah
    item {
      SectionHeader(
        title = "Pengumuman Madrasah",
        actionLabel = if (activeRole == UserRole.PENGURUS) "Buat Pengumuman" else null,
        onAction =
          if (activeRole == UserRole.PENGURUS) {
            { showPublishDialog = true }
          } else null,
      )
    }

    if (pengumumanList.isEmpty()) {
      item {
        EmptyModuleState(
          icon = Icons.Filled.Campaign,
          title = "Belum ada pengumuman",
          subtitle = "Pengumuman resmi madrasah akan tampil di sini.",
        )
      }
    } else {
      items(pengumumanList, key = { it.id }) { ann ->
        AnnouncementCard(ann = ann)
      }
    }

    // 7. Evaluasi / Rapor Santri
    item {
      SectionHeader(
        title = "Evaluasi & Rapor Santri",
        actionLabel =
          if (activeRole == UserRole.ASATIDZ || activeRole == UserRole.PENGURUS) {
            "Input Rapor"
          } else null,
        onAction =
          if (activeRole == UserRole.ASATIDZ || activeRole == UserRole.PENGURUS) {
            { showEvaluasiDialog = true }
          } else null,
      )
    }

    val displayedEvaluasi =
      if (activeRole == UserRole.WALI_SANTRI && activeSantri != null) {
        evaluasiList.filter { it.santriId == activeSantri.id }
      } else {
        evaluasiList
      }

    if (displayedEvaluasi.isEmpty()) {
      item {
        EmptyModuleState(
          icon = Icons.Filled.Assignment,
          title = "Belum ada catatan rapor",
          subtitle = "Asatidz dapat menginput evaluasi akhlak, fashohah, dan pemahaman kitab.",
        )
      }
    } else {
      items(displayedEvaluasi, key = { it.id }) { eval ->
        EvaluasiCard(eval = eval)
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }

  if (showPublishDialog) {
    PublishPengumumanDialog(
      onDismiss = { showPublishDialog = false },
      onConfirm = { title, body, category, pinned ->
        onPublishPengumuman(title, body, category, pinned)
        showPublishDialog = false
      },
    )
  }

  if (showEvaluasiDialog && santriList.isNotEmpty()) {
    InputEvaluasiDialog(
      santriList = santriList,
      defaultUstadz = userDisplayName.ifBlank { "Ust. Abdurrahman" },
      onDismiss = { showEvaluasiDialog = false },
      onConfirm = { santri, semester, akhlak, fashohah, kitab, catatan, ustadz ->
        onSaveEvaluasi(santri, semester, akhlak, fashohah, kitab, catatan, ustadz)
        showEvaluasiDialog = false
      },
    )
  }
}

@Composable
private fun RoleKpiGrid(
  activeRole: UserRole,
  activeSantri: Santri?,
  santriList: List<Santri>,
  kitabList: List<KitabKurikulum>,
  presensiList: List<PresensiRecord>,
  muhafadzohList: List<MuhafadzohRecord>,
  syahriyahList: List<SyahriyahInvoice>,
  onNavigateToTab: (AppTab) -> Unit,
) {
  val scopedPresensi =
    if (activeRole == UserRole.WALI_SANTRI && activeSantri != null) {
      presensiList.filter { it.santriId == activeSantri.id }
    } else {
      presensiList
    }
  val hadirCount = scopedPresensi.count { it.statusEnum == PresensiStatus.HADIR }
  val attendancePct =
    if (scopedPresensi.isEmpty()) 100 else (hadirCount * 100) / scopedPresensi.size

  val scopedMuh =
    if (activeRole == UserRole.WALI_SANTRI && activeSantri != null) {
      muhafadzohList.filter { it.santriId == activeSantri.id }
    } else {
      muhafadzohList
    }
  val latestMuh = scopedMuh.firstOrNull()

  val pendingInvoices =
    syahriyahList.filter { it.statusEnum != SyahriyahStatus.LUNAS }
  val totalPaid =
    syahriyahList.filter { it.statusEnum == SyahriyahStatus.LUNAS }.sumOf { it.amountIdr }
  val waitingVerification =
    syahriyahList.count { it.statusEnum == SyahriyahStatus.MENUNGGU_VERIFIKASI }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      when (activeRole) {
        UserRole.WALI_SANTRI -> {
          KpiCard(
            title = "Presensi Santri",
            value = "$attendancePct%",
            subtitle = if (attendancePct >= 75) "Memenuhi syarat ujian" else "Di bawah batas 75%",
            accentColor = if (attendancePct >= 75) StatusMumtaz else StatusMardud,
            modifier = Modifier.weight(1f).clickable { onNavigateToTab(AppTab.AKADEMIK) },
          )
          KpiCard(
            title = "Capaian Muhafadzoh",
            value =
              if (latestMuh != null) "${latestMuh.baitEnd}/${latestMuh.totalTargetBaits}" else "0",
            subtitle = latestMuh?.kitabNadhom ?: "Belum ada setoran",
            accentColor = StatusJayyid,
            modifier = Modifier.weight(1f).clickable { onNavigateToTab(AppTab.MUHAFADZOH) },
          )
        }
        UserRole.ASATIDZ -> {
          KpiCard(
            title = "Kitab Diampu",
            value = "${kitabList.size} Kitab",
            subtitle = "Jenjang Ula, Wustho, Ulya",
            accentColor = StatusMumtaz,
            modifier = Modifier.weight(1f).clickable { onNavigateToTab(AppTab.AKADEMIK) },
          )
          KpiCard(
            title = "Total Setoran",
            value = "${muhafadzohList.size} Kali",
            subtitle = "Nadhom & Matan santri",
            accentColor = StatusJayyid,
            modifier = Modifier.weight(1f).clickable { onNavigateToTab(AppTab.MUHAFADZOH) },
          )
        }
        UserRole.PENGURUS -> {
          KpiCard(
            title = "Santri Aktif",
            value = "${santriList.size} Santri",
            subtitle = "3 Marhalah Salafiyah",
            accentColor = StatusMumtaz,
            modifier = Modifier.weight(1f).clickable { onNavigateToTab(AppTab.AKADEMIK) },
          )
          KpiCard(
            title = "Kas Syahriyah",
            value = formatRupiah(totalPaid),
            subtitle = "$waitingVerification menunggu verifikasi",
            accentColor = StatusMaqbul,
            modifier = Modifier.weight(1f).clickable { onNavigateToTab(AppTab.SYAHRIYAH) },
          )
        }
      }
    }

    if (activeRole == UserRole.WALI_SANTRI) {
      val activeBill =
        syahriyahList.firstOrNull {
          (activeSantri == null || it.santriId == activeSantri.id) &&
            it.statusEnum != SyahriyahStatus.LUNAS
        }
      KpiCard(
        title = "Tagihan Syahriyah",
        value = if (activeBill != null) formatRupiah(activeBill.amountIdr) else "Lunas Semua",
        subtitle =
          if (activeBill != null) {
            "${activeBill.billingMonth} • Jatuh tempo ${activeBill.dueDate} (${activeBill.statusEnum.label})"
          } else {
            "Tidak ada tunggakan aktif"
          },
        accentColor = if (activeBill == null) StatusMumtaz else StatusMaqbul,
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToTab(AppTab.SYAHRIYAH) },
      )
    } else if (activeRole == UserRole.PENGURUS && pendingInvoices.isNotEmpty()) {
      KpiCard(
        title = "Monitoring Tunggakan & Verifikasi",
        value = "${pendingInvoices.size} Tagihan Belum Lunas",
        subtitle = "Ketuk untuk verifikasi QRIS/VA atau catat pembayaran tunai",
        accentColor = StatusMaqbul,
        modifier = Modifier.fillMaxWidth().clickable { onNavigateToTab(AppTab.SYAHRIYAH) },
      )
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  subtitle: String,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = accentColor,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun AnnouncementCard(ann: Pengumuman) {
  val (bg, fg) =
    when (ann.categoryEnum) {
      AnnouncementCategory.AKADEMIK -> StatusMumtazBg to StatusMumtaz
      AnnouncementCategory.KEUANGAN -> StatusMaqbulBg to StatusMaqbul
      AnnouncementCategory.KEGIATAN -> StatusJayyidBg to StatusJayyid
    }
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
        StatusBadge(text = ann.categoryEnum.label, backgroundColor = bg, textColor = fg)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (ann.pinned) {
            Icon(
              imageVector = Icons.Filled.PushPin,
              contentDescription = "Disematkan",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
          }
          Text(
            text = ann.dateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Text(
        text = ann.title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = ann.body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "Oleh: ${ann.authorName}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun EvaluasiCard(eval: EvaluasiSantri) {
  val avg = (eval.nilaiAkhlak + eval.nilaiFashohah + eval.nilaiPemahamanKitab) / 3
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(38.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
            }
          }
          Column {
            Text(text = eval.santriName, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "Marhalah ${eval.marhalahEnum.label} • ${eval.semester}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        StatusBadge(
          text = "Rata-rata $avg",
          backgroundColor = StatusMumtazBg,
          textColor = StatusMumtaz,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ScorePill("Akhlak", eval.nilaiAkhlak, Modifier.weight(1f))
        ScorePill("Fashohah", eval.nilaiFashohah, Modifier.weight(1f))
        ScorePill("Kitab", eval.nilaiPemahamanKitab, Modifier.weight(1f))
      }

      Text(
        text = "“${eval.catatanUstadz}” — ${eval.ustadzName}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ScorePill(label: String, score: Long, modifier: Modifier = Modifier) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    shape = RoundedCornerShape(12.dp),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "$score",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun PublishPengumumanDialog(
  onDismiss: () -> Unit,
  onConfirm: (String, String, AnnouncementCategory, Boolean) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var body by remember { mutableStateOf("") }
  var category by remember { mutableStateOf(AnnouncementCategory.AKADEMIK) }
  var pinned by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Terbitkan Pengumuman") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Judul Pengumuman") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text("Isi Pengumuman") },
          minLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          AnnouncementCategory.entries.forEach { cat ->
            FilterChip(
              selected = category == cat,
              onClick = { category = cat },
              label = { Text(cat.label) },
            )
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.clickable { pinned = !pinned },
        ) {
          Checkbox(checked = pinned, onCheckedChange = { pinned = it })
          Spacer(modifier = Modifier.width(6.dp))
          Text("Sematkan di paling atas", style = MaterialTheme.typography.bodyMedium)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(title, body, category, pinned) },
        enabled = title.trim().length >= 3 && body.trim().length >= 3,
      ) {
        Text("Terbitkan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}

@Composable
private fun InputEvaluasiDialog(
  santriList: List<Santri>,
  defaultUstadz: String,
  onDismiss: () -> Unit,
  onConfirm: (Santri, String, Long, Long, Long, String, String) -> Unit,
) {
  var selectedSantri by remember { mutableStateOf(santriList.first()) }
  var semester by remember { mutableStateOf("Ganjil 1448 H") }
  var akhlak by remember { mutableStateOf("90") }
  var fashohah by remember { mutableStateOf("88") }
  var kitab by remember { mutableStateOf("86") }
  var catatan by remember { mutableStateOf("") }
  var ustadz by remember { mutableStateOf(defaultUstadz) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Input Evaluasi Rapor Santri") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(santriList) { s ->
            FilterChip(
              selected = selectedSantri.id == s.id,
              onClick = { selectedSantri = s },
              label = { Text(s.name) },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = akhlak,
            onValueChange = { akhlak = it.filter(Char::isDigit).take(3) },
            label = { Text("Akhlak") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = fashohah,
            onValueChange = { fashohah = it.filter(Char::isDigit).take(3) },
            label = { Text("Fashohah") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = kitab,
            onValueChange = { kitab = it.filter(Char::isDigit).take(3) },
            label = { Text("Kitab") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = catatan,
          onValueChange = { catatan = it },
          label = { Text("Catatan Asatidz") },
          minLines = 2,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = ustadz,
          onValueChange = { ustadz = it },
          label = { Text("Nama Ustadz/ah") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            selectedSantri,
            semester,
            (akhlak.toLongOrNull() ?: 85L).coerceIn(0L, 100L),
            (fashohah.toLongOrNull() ?: 85L).coerceIn(0L, 100L),
            (kitab.toLongOrNull() ?: 85L).coerceIn(0L, 100L),
            catatan,
            ustadz,
          )
        },
        enabled = catatan.trim().isNotEmpty() && ustadz.trim().length >= 2,
      ) {
        Text("Simpan Rapor")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
