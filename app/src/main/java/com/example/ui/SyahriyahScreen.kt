package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Marhalah
import com.example.data.PaymentMethod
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
fun SyahriyahScreen(
  activeRole: UserRole,
  selectedMarhalah: Marhalah?,
  onSelectMarhalah: (Marhalah?) -> Unit,
  santriList: List<Santri>,
  syahriyahList: List<SyahriyahInvoice>,
  onCreateInvoice: (Santri, String, Long, String) -> Unit,
  onSubmitPayment: (SyahriyahInvoice, PaymentMethod) -> Unit,
  onVerifyPayment: (SyahriyahInvoice, PaymentMethod) -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var invoiceToPay by remember { mutableStateOf<SyahriyahInvoice?>(null) }
  var invoiceReceipt by remember { mutableStateOf<SyahriyahInvoice?>(null) }

  val filteredInvoices =
    remember(syahriyahList, selectedMarhalah) {
      if (selectedMarhalah == null) syahriyahList
      else syahriyahList.filter { it.marhalahEnum == selectedMarhalah }
    }

  val totalLunas =
    filteredInvoices.filter { it.statusEnum == SyahriyahStatus.LUNAS }.sumOf { it.amountIdr }
  val totalTunggakan =
    filteredInvoices.filter { it.statusEnum != SyahriyahStatus.LUNAS }.sumOf { it.amountIdr }
  val waitingCount =
    filteredInvoices.count { it.statusEnum == SyahriyahStatus.MENUNGGU_VERIFIKASI }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Cashflow / Billing Summary Card
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors =
          CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text =
              if (activeRole == UserRole.PENGURUS) "Laporan Arus Kas & Syahriyah"
              else "Ringkasan Tagihan Syahriyah",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "Terkumpul (Lunas)",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = formatRupiah(totalLunas),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = StatusMumtaz,
                )
              }
            }
            Surface(
              color = MaterialTheme.colorScheme.surface,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "Tunggakan / Pending",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = formatRupiah(totalTunggakan),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (totalTunggakan > 0L) StatusMardud else StatusMumtaz,
                )
              }
            }
          }
          if (waitingCount > 0) {
            Text(
              text = "$waitingCount pembayaran digital menunggu verifikasi bendahara.",
              style = MaterialTheme.typography.bodySmall,
              color = StatusMaqbul,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }

    item {
      MarhalahFilterRow(selected = selectedMarhalah, onSelect = onSelectMarhalah)
    }

    if (activeRole == UserRole.PENGURUS && santriList.isNotEmpty()) {
      item {
        Button(
          onClick = { showCreateDialog = true },
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_terbitkan_tagihan"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Terbitkan Tagihan Syahriyah Bulanan")
        }
      }
    }

    item {
      SectionHeader(title = "Daftar Tagihan & Riwayat Pembayaran")
    }

    if (filteredInvoices.isEmpty()) {
      item {
        EmptyModuleState(
          icon = Icons.Filled.AccountBalanceWallet,
          title = "Belum ada tagihan syahriyah",
          subtitle = "Tagihan iuran bulanan santri akan muncul di sini.",
        )
      }
    } else {
      items(filteredInvoices, key = { it.id }) { invoice ->
        InvoiceCard(
          invoice = invoice,
          activeRole = activeRole,
          onPayClick = { invoiceToPay = invoice },
          onVerifyClick = {
            val method =
              if (invoice.paymentMethod.isNotBlank()) PaymentMethod.safeFrom(invoice.paymentMethod)
              else PaymentMethod.TUNAI
            onVerifyPayment(invoice, method)
          },
          onShowReceipt = { invoiceReceipt = invoice },
        )
      }
    }

    item { Spacer(modifier = Modifier.height(12.dp)) }
  }

  if (showCreateDialog && santriList.isNotEmpty()) {
    CreateInvoiceDialog(
      santriList = santriList,
      onDismiss = { showCreateDialog = false },
      onConfirm = { santri, month, amount, due ->
        onCreateInvoice(santri, month, amount, due)
        showCreateDialog = false
      },
    )
  }

  invoiceToPay?.let { inv ->
    PaymentDigitalDialog(
      invoice = inv,
      onDismiss = { invoiceToPay = null },
      onConfirmPayment = { method ->
        onSubmitPayment(inv, method)
        invoiceToPay = null
      },
    )
  }

  invoiceReceipt?.let { inv ->
    DigitalReceiptDialog(invoice = inv, onDismiss = { invoiceReceipt = null })
  }
}

@Composable
private fun InvoiceCard(
  invoice: SyahriyahInvoice,
  activeRole: UserRole,
  onPayClick: () -> Unit,
  onVerifyClick: () -> Unit,
  onShowReceipt: () -> Unit,
) {
  val (bg, fg) =
    when (invoice.statusEnum) {
      SyahriyahStatus.LUNAS -> StatusMumtazBg to StatusMumtaz
      SyahriyahStatus.MENUNGGU_VERIFIKASI -> StatusMaqbulBg to StatusMaqbul
      SyahriyahStatus.BELUM_BAYAR -> StatusMardudBg to StatusMardud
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
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = invoice.santriName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${invoice.billingMonth} • Marhalah ${invoice.marhalahEnum.label}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        StatusBadge(text = invoice.statusEnum.label, backgroundColor = bg, textColor = fg)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = formatRupiah(invoice.amountIdr),
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "Jatuh tempo: ${invoice.dueDate}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (invoice.paymentMethod.isNotBlank()) {
        val methodLabel = PaymentMethod.safeFrom(invoice.paymentMethod).label
        Text(
          text = "Metode: $methodLabel ${if (invoice.paidAtLabel.isNotBlank()) "• ${invoice.paidAtLabel}" else ""}",
          style = MaterialTheme.typography.labelSmall,
          color = StatusJayyid,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (invoice.statusEnum == SyahriyahStatus.BELUM_BAYAR) {
          Button(
            onClick = onPayClick,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Bayar QRIS / VA")
          }
        }

        if (activeRole == UserRole.PENGURUS && invoice.statusEnum != SyahriyahStatus.LUNAS) {
          OutlinedButton(
            onClick = onVerifyClick,
            modifier = Modifier.weight(1f).height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              if (invoice.statusEnum == SyahriyahStatus.MENUNGGU_VERIFIKASI) "Verifikasi Lunas"
              else "Terima Tunai"
            )
          }
        }

        if (invoice.statusEnum == SyahriyahStatus.LUNAS) {
          OutlinedButton(
            onClick = onShowReceipt,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(Icons.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Lihat Kwitansi Digital")
          }
        }
      }
    }
  }
}

@Composable
private fun PaymentDigitalDialog(
  invoice: SyahriyahInvoice,
  onDismiss: () -> Unit,
  onConfirmPayment: (PaymentMethod) -> Unit,
) {
  var method by remember { mutableStateOf(PaymentMethod.QRIS) }
  val qrForeground = MaterialTheme.colorScheme.onSurface

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Pembayaran Syahriyah Digital") },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "${invoice.santriName} • ${invoice.billingMonth}",
          style = MaterialTheme.typography.titleSmall,
        )
        Text(
          text = formatRupiah(invoice.amountIdr),
          style = MaterialTheme.typography.headlineSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = method == PaymentMethod.QRIS,
            onClick = { method = PaymentMethod.QRIS },
            label = { Text("QRIS") },
          )
          FilterChip(
            selected = method == PaymentMethod.VIRTUAL_ACCOUNT,
            onClick = { method = PaymentMethod.VIRTUAL_ACCOUNT },
            label = { Text("Virtual Account") },
          )
        }

        if (method == PaymentMethod.QRIS) {
          Surface(
            color = Color.White,
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 2.dp,
            modifier = Modifier.size(148.dp),
          ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
              val grid = 9
              val cell = size.width / grid
              val pattern =
                listOf(
                  "111010111",
                  "101001101",
                  "111010111",
                  "000101000",
                  "101110101",
                  "010011010",
                  "111010101",
                  "101001010",
                  "111011101",
                )
              for (r in 0 until grid) {
                for (c in 0 until grid) {
                  if (pattern[r][c] == '1') {
                    drawRect(
                      color = qrForeground,
                      topLeft = Offset(c * cell, r * cell),
                      size = Size(cell * 0.9f, cell * 0.9f),
                    )
                  }
                }
              }
            }
          }
          Text(
            text = "NMID: ID1026001849201 • Al-Hikam Salafiyah",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Surface(
            color = StatusJayyidBg,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "BSI Virtual Account Syahriyah",
                style = MaterialTheme.typography.labelMedium,
                color = StatusJayyid,
              )
              Text(
                text = "9008 4412 0026 ${invoice.id.takeLast(4).uppercase().ifBlank { "1001" }}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = StatusJayyid,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = { onConfirmPayment(method) }) {
        Text("Konfirmasi Sudah Bayar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Tutup") }
    },
  )
}

@Composable
private fun DigitalReceiptDialog(
  invoice: SyahriyahInvoice,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Kwitansi Digital Syahriyah") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Madrasah Diniyah Al-Hikam Salafiyah",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider()
        ReceiptRow("No. Kwitansi", invoice.receiptNumber.ifBlank { "KW-ALH-2026" })
        ReceiptRow("Nama Santri", invoice.santriName)
        ReceiptRow("Marhalah", invoice.marhalahEnum.label)
        ReceiptRow("Bulan Tagihan", invoice.billingMonth)
        ReceiptRow("Nominal", formatRupiah(invoice.amountIdr))
        ReceiptRow("Metode", PaymentMethod.safeFrom(invoice.paymentMethod).label)
        ReceiptRow("Tanggal Lunas", invoice.paidAtLabel.ifBlank { todayShortLabel() })
        ReceiptRow("Status", "LUNAS TERVERIFIKASI")
      }
    },
    confirmButton = {
      Button(onClick = onDismiss) { Text("Selesai") }
    },
  )
}

@Composable
private fun ReceiptRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodySmall,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
private fun CreateInvoiceDialog(
  santriList: List<Santri>,
  onDismiss: () -> Unit,
  onConfirm: (Santri, String, Long, String) -> Unit,
) {
  var selectedSantri by remember { mutableStateOf(santriList.first()) }
  var billingMonth by remember { mutableStateOf("Januari 2027") }
  var amount by remember { mutableStateOf("150000") }
  var dueDate by remember { mutableStateOf("10 Jan 2027") }

  val parsedAmount = amount.toLongOrNull() ?: 0L

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Terbitkan Tagihan Syahriyah") },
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
        OutlinedTextField(
          value = billingMonth,
          onValueChange = { billingMonth = it },
          label = { Text("Bulan Tagihan") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it.filter(Char::isDigit).take(8) },
          label = { Text("Nominal (IDR)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = dueDate,
          onValueChange = { dueDate = it },
          label = { Text("Tanggal Jatuh Tempo") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(selectedSantri, billingMonth, parsedAmount, dueDate) },
        enabled = billingMonth.trim().length >= 3 && parsedAmount >= 1000L && dueDate.trim().length >= 4,
      ) {
        Text("Terbitkan")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Batal") }
    },
  )
}
