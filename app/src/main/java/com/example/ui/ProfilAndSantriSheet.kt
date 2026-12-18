package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Marhalah
import com.example.data.Santri
import com.example.data.UserRole

@Composable
fun ProfileAndMasterDataDialog(
  userDisplayName: String,
  userEmail: String?,
  activeRole: UserRole,
  onSelectRole: (UserRole) -> Unit,
  santriList: List<Santri>,
  onAddSantri: (String, String, Marhalah, String, String, String) -> Unit,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit,
) {
  var showAddSantri by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text(
          text = userDisplayName.ifBlank { "Warga Al-Hikam" },
          style = MaterialTheme.typography.titleLarge,
        )
        if (!userEmail.isNullOrBlank()) {
          Text(
            text = userEmail,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "Peran Aktif (Simulasi RBAC)",
          style = MaterialTheme.typography.labelLarge,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(UserRole.entries) { role ->
            FilterChip(
              selected = activeRole == role,
              onClick = { onSelectRole(role) },
              label = { Text(role.label) },
            )
          }
        }

        HorizontalDivider()

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Data Induk Santri (${santriList.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          if (activeRole == UserRole.PENGURUS) {
            TextButton(onClick = { showAddSantri = !showAddSantri }) {
              Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (showAddSantri) "Tutup Form" else "Tambah")
            }
          }
        }

        if (showAddSantri && activeRole == UserRole.PENGURUS) {
          AddSantriInlineForm(
            onSubmit = { nis, name, marhalah, kelas, wali, phone ->
              onAddSantri(nis, name, marhalah, kelas, wali, phone)
              showAddSantri = false
            }
          )
        }

        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          items(santriList, key = { it.id }) { s ->
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(
                  text = "${s.name} (${s.marhalahEnum.label} • ${s.kelas})",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "NIS: ${s.nis} • Wali: ${s.waliName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        OutlinedButton(
          onClick = {
            onDismiss()
            onSignOut()
          },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button"),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
          shape = RoundedCornerShape(12.dp),
        ) {
          Icon(
            Icons.AutoMirrored.Filled.Logout,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.action_sign_out))
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Tutup") }
    },
  )
}

@Composable
private fun AddSantriInlineForm(
  onSubmit: (String, String, Marhalah, String, String, String) -> Unit,
) {
  var nis by remember { mutableStateOf("") }
  var name by remember { mutableStateOf("") }
  var marhalah by remember { mutableStateOf(Marhalah.ULA) }
  var kelas by remember { mutableStateOf("1 Ula A") }
  var wali by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    OutlinedTextField(
      value = nis,
      onValueChange = { nis = it },
      label = { Text("NIS (mis. ALH-2026-045)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
      value = name,
      onValueChange = { name = it },
      label = { Text("Nama Lengkap Santri") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(Marhalah.entries) { m ->
        FilterChip(
          selected = marhalah == m,
          onClick = { marhalah = m },
          label = { Text(m.label) },
        )
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      OutlinedTextField(
        value = kelas,
        onValueChange = { kelas = it },
        label = { Text("Kelas") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("No. WA Wali") },
        singleLine = true,
        modifier = Modifier.weight(1f),
      )
    }
    OutlinedTextField(
      value = wali,
      onValueChange = { wali = it },
      label = { Text("Nama Wali Santri") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    Button(
      onClick = { onSubmit(nis, name, marhalah, kelas, wali, phone) },
      enabled =
        nis.trim().length >= 3 &&
          name.trim().length >= 2 &&
          kelas.trim().isNotEmpty() &&
          wali.trim().length >= 2,
      modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
      Text("Simpan Santri Baru")
    }
  }
}
