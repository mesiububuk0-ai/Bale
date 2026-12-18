package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Marhalah
import com.example.data.UserRole
import com.example.ui.theme.StatusJayyid
import com.example.ui.theme.StatusJayyidBg
import com.example.ui.theme.StatusMaqbul
import com.example.ui.theme.StatusMaqbulBg
import com.example.ui.theme.StatusMumtaz
import com.example.ui.theme.StatusMumtazBg
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatRupiah(amount: Long): String {
  val formatter = NumberFormat.getNumberInstance(Locale("id", "ID"))
  return "Rp ${formatter.format(amount)}"
}

fun todayShortLabel(): String {
  val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
  return sdf.format(Date())
}

@Composable
fun SyncStatusPill(
  isOnline: Boolean,
  pendingWrites: Int,
  modifier: Modifier = Modifier,
) {
  val (bgColor, fgColor, icon, text) =
    when {
      !isOnline ->
        Quad(
          StatusMaqbulBg,
          StatusMaqbul,
          Icons.Filled.CloudOff,
          if (pendingWrites > 0) "Offline • $pendingWrites Antre" else "Mode Offline",
        )
      pendingWrites > 0 ->
        Quad(
          StatusJayyidBg,
          StatusJayyid,
          Icons.Filled.CloudSync,
          "Menyinkronkan ($pendingWrites)",
        )
      else ->
        Quad(
          StatusMumtazBg,
          StatusMumtaz,
          Icons.Filled.CloudDone,
          "Tersinkron",
        )
    }

  Surface(
    color = bgColor,
    shape = RoundedCornerShape(999.dp),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = text,
        tint = fgColor,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = fgColor,
      )
    }
  }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun MarhalahFilterRow(
  selected: Marhalah?,
  onSelect: (Marhalah?) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(horizontal = 2.dp),
  ) {
    item {
      FilterChip(
        selected = selected == null,
        onClick = { onSelect(null) },
        label = { Text("Semua Jenjang") },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
      )
    }
    items(Marhalah.entries) { marhalah ->
      FilterChip(
        selected = selected == marhalah,
        onClick = { onSelect(marhalah) },
        label = { Text("Marhalah ${marhalah.label}") },
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
      )
    }
  }
}

@Composable
fun RolePill(
  role: UserRole,
  modifier: Modifier = Modifier,
) {
  val (bg, fg) =
    when (role) {
      UserRole.WALI_SANTRI -> StatusJayyidBg to StatusJayyid
      UserRole.ASATIDZ -> StatusMumtazBg to StatusMumtaz
      UserRole.PENGURUS -> StatusMaqbulBg to StatusMaqbul
    }
  Surface(color = bg, shape = RoundedCornerShape(999.dp), modifier = modifier) {
    Text(
      text = role.label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onAction != null) {
      TextButton(onClick = onAction) {
        Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
fun EmptyModuleState(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(18.dp),
    tonalElevation = 1.dp,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        modifier = Modifier.size(36.dp),
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
fun StatusBadge(
  text: String,
  backgroundColor: Color,
  textColor: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = backgroundColor,
    shape = RoundedCornerShape(8.dp),
    modifier = modifier,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = textColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}
