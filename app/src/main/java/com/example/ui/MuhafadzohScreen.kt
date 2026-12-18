package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.data.FluencyGrade
import com.example.data.Marhalah
import com.example.data.MuhafadzohRecord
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
fun MuhafadzohScreen(
  activeRole: UserRole,
  selectedMarhalah: Marhalah?,
  onSelectMarhalah: (Marhalah?) -> Unit,
  santriList: List<Santri>,
  muhafadzohList: List<MuhafadzohRecord>,
  defaultUstadzName: String,
  onRecordMuhafadzoh: (Santri, String, Long, Long, Long, FluencyGrade, String, String, String) -> Unit,
) {
  var showSetoranDialog by remember { mutableStateOf(false) }

  val filteredList =
    remember(muhafadzohList, selectedMarhalah) {
      if (selectedMarhalah == null) muhafadzohList
      else muhafadzohList.filter { it.marhalahEnum == selectedMarhalah }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Editorial Kitab & Muhafadzoh Banner
    item {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(148.dp)
            .clip(RoundedCornerShape(20.dp)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_kitab_muhafadzoh_1797594811659),
          contentDescription = stringResource(R.string.cd_kitab_banner),
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color(0xFF0A3327).copy(alpha = 0.88f))
                )
              )
        )
        Column(
          modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "Muhafadzoh Nadhom & Matan",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
          )
          Text(
            text = "Aqidatul Awam (57) • Al-Imriti (254) • Alfiyah Ibn Malik (1002)",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.9f),
          )
        }
      }
    }

    item {
      MarhalahFilterRow(selected = selectedMarhalah, onSelect = onSelectMarhalah)
    }

    if (activeRole == UserRole.ASATIDZ || activeRole == UserRole.PENGURUS) {
      item {
        Button(
          onClick = { showSetoranDialog = true },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_catat_muhafadzoh"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Catat Setoran Muhafadzoh (Offline-First)")
        }
      }
    }

    // Progress Chart Card
    if (filteredList.isNotEmpty()) {
      item {
        MuhafadzohProgressChartCard(records = filteredList)
      }
    }

    item {
      SectionHeader(title = "Riwayat Setoran Hafalan")
    }

    if (filteredList.isEmpty()) {
      item {
        EmptyModuleState(
          icon = Icons.Filled.AutoStories,
          title = "Belum ada setoran muhafadzoh",
          subtitle = "Setoran bait nadhom beserta nilai kelancaran akan tampil di sini.",
        )
      }
    } else {
      items(filteredList, key = { it.id }) { rec ->
        MuhafadzohRecordCard(rec)
      }
    }
    item { Spacer(modifier = Modifier.height(12.dp)) }
  }

  if (showSetoranDialog && santriList.isNotEmpty()) {
    RecordMuhafadzohDialog(
      santriList = santriList,
      defaultUstadz = defaultUstadzName,
      onDismiss = { showSetoranDialog = false },
      onConfirm = { santri, nadhom, start, end, target, fluency, ustadz, notes ->
        onRecordMuhafadzoh(
          santri,
          nadhom,
          start,
          end,
          target,
          fluency,
          ustadz,
          notes,
          todayShortLabel(),
        )
        showSetoranDialog = false
      },
    )
  }
}

@Composable
private fun MuhafadzohProgressChartCard(records: List<MuhafadzohRecord>) {
  // Group latest / max bait progress per santri + kitabNadhom
  val grouped =
    remember(records) {
      records
        .groupBy { "${it.santriName} • ${it.kitabNadhom}" }
        .mapValues { (_, items) ->
          val maxBait = items.maxOf { it.baitEnd }
          val target = items.maxOf { it.totalTargetBaits }.coerceAtLeast(1L)
          maxBait to target
        }
        .entries
        .take(5)
    }

  val mumtazCount = records.count { it.fluencyEnum == FluencyGrade.MUMTAZ }
  val jayyidCount = records.count { it.fluencyEnum == FluencyGrade.JAYYID }
  val maqbulCount = records.count { it.fluencyEnum == FluencyGrade.MAQBUL }
  val mardudCount = records.count { it.fluencyEnum == FluencyGrade.MARDUD }

  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val barPrimary = MaterialTheme.colorScheme.primary
  val barGold = MaterialTheme.colorScheme.secondary

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Grafik Progres Hafalan Santri",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )

      grouped.forEachIndexed { index, (label, pair) ->
        val (baitEnd, target) = pair
        val ratio = (baitEnd.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        val fillColor = if (index % 2 == 0) barPrimary else barGold

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "$baitEnd / $target bait (${(ratio * 100).toInt()}%)",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Canvas(modifier = Modifier.fillMaxWidth().height(12.dp)) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
              color = trackColor,
              topLeft = Offset.Zero,
              size = size,
              cornerRadius = radius,
            )
            if (ratio > 0f) {
              drawRoundRect(
                color = fillColor,
                topLeft = Offset.Zero,
                size = Size(width = size.width * ratio, height = size.height),
                cornerRadius = radius,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        StatusBadge("Mumtaz: $mumtazCount", StatusMumtazBg, StatusMumtaz)
        StatusBadge("Jayyid: $jayyidCount", StatusJayyidBg, StatusJayyid)
        StatusBadge("Maqbul: $maqbulCount", StatusMaqbulBg, StatusMaqbul)
        if (mardudCount > 0) {
          StatusBadge("Mardud: $mardudCount", StatusMardudBg, StatusMardud)
        }
      }
    }
  }
}

@Composable
private fun MuhafadzohRecordCard(rec: MuhafadzohRecord) {
  val (bg, fg) =
    when (rec.fluencyEnum) {
      FluencyGrade.MUMTAZ -> StatusMumtazBg to StatusMumtaz
      FluencyGrade.JAYYID -> StatusJayyidBg to StatusJayyid
      FluencyGrade.MAQBUL -> StatusMaqbulBg to StatusMaqbul
      FluencyGrade.MARDUD -> StatusMardudBg to StatusMardud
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
            text = "${rec.kitabNadhom} • Marhalah ${rec.marhalahEnum.label}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        StatusBadge(text = rec.fluencyEnum.label, backgroundColor = bg, textColor = fg)
      }
      Text(
        text = "Setoran Bait ${rec.baitStart} – ${rec.baitEnd} (Target ${rec.totalTargetBaits} bait)",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = "${rec.dateKey} • Penyimak: ${rec.ustadzName}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (rec.notes.isNotBlank()) {
        Text(
          text = rec.notes,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

private data class NadhomTemplate(val title: String, val targetBaits: Long)

private val NADHOM_PRESETS =
  listOf(
    NadhomTemplate("Aqidatul Awam", 57L),
    NadhomTemplate("Nadhom Al-Imriti", 254L),
    NadhomTemplate("Alfiyah Ibn Malik", 1002L),
    NadhomTemplate("Matan Al-Jurumiyah", 120L),
  )

@Composable
private fun RecordMuhafadzohDialog(
  santriList: List<Santri>,
  defaultUstadz: String,
  onDismiss: () -> Unit,
  onConfirm: (Santri, String, Long, Long, Long, FluencyGrade, String, String) -> Unit,
) {
  var selectedSantri by remember { mutableStateOf(santriList.first()) }
  var selectedPreset by remember { mutableStateOf(NADHOM_PRESETS.first()) }
  var baitStart by remember { mutableStateOf("1") }
  var baitEnd by remember { mutableStateOf("25") }
  var fluency by remember { mutableStateOf(FluencyGrade.MUMTAZ) }
  var ustadz by remember { mutableStateOf(defaultUstadz.ifBlank { "Ust. Abdurrahman" }) }
  var notes by remember { mutableStateOf("") }

  val startNum = baitStart.toLongOrNull() ?: 0L
  val endNum = baitEnd.toLongOrNull() ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Catat Setoran Muhafadzoh") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Santri", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(santriList) { s ->
            FilterChip(
              selected = selectedSantri.id == s.id,
              onClick = { selectedSantri = s },
              label = { Text(s.name) },
            )
          }
        }
        Text("Kitab Nadhom / Matan", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(NADHOM_PRESETS) { preset ->
            FilterChip(
              selected = selectedPreset.title == preset.title,
              onClick = { selectedPreset = preset },
              label = { Text(preset.title) },
            )
          }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = baitStart,
            onValueChange = { baitStart = it.filter(Char::isDigit).take(4) },
            label = { Text("Bait Awal") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = baitEnd,
            onValueChange = { baitEnd = it.filter(Char::isDigit).take(4) },
            label = { Text("Bait Akhir") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Text("Nilai Kelancaran", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(FluencyGrade.entries) { grade ->
            FilterChip(
              selected = fluency == grade,
              onClick = { fluency = grade },
              label = { Text(grade.label) },
            )
          }
        }
        OutlinedTextField(
          value = ustadz,
          onValueChange = { ustadz = it },
          label = { Text("Asatidz Penyimak") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Catatan Tasmi' (Opsional)") },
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
            selectedPreset.title,
            startNum,
            endNum,
            selectedPreset.targetBaits,
            fluency,
            ustadz,
            notes,
          )
        },
        enabled = startNum >= 1L && endNum >= startNum && endNum <= 2000L && ustadz.trim().length >= 2,
      ) {
        Text("Simpan Setoran")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
