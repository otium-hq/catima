package protect.card_locker.otiumpay

import androidx.activity.OnBackPressedDispatcher
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import protect.card_locker.R
import protect.card_locker.compose.CatimaTopAppBar

@Composable
fun WalletScreen(store: PaymentCardStore, engine: WalletEngine, onBackPressedDispatcher: OnBackPressedDispatcher) {
    var cards by remember { mutableStateOf(emptyList<PaymentCard>()) }
    var selectedId by remember { mutableStateOf(0L) }
    var taps by remember { mutableStateOf(emptyList<PaymentTap>()) }
    var lastRecord by remember { mutableStateOf<PaymentRecord?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    fun reload() {
        val all = store.list()
        cards = all
        val current = all.firstOrNull { it.id == selectedId } ?: all.firstOrNull { it.isDefault } ?: all.firstOrNull()
        selectedId = current?.id ?: 0L
        taps = current?.let { store.taps(it.id) } ?: emptyList()
    }

    LaunchedEffect(Unit) {
        if (store.list().isEmpty()) {
            val demo = DemoIssuer.TEST_ONLY_CARD
            store.add("OTIUM PAY", demo.pan.takeLast(4), demo.expiry, "TEST CARDHOLDER")
        }
        reload()
    }

    val current = cards.firstOrNull { it.id == selectedId }
    Scaffold(topBar = { CatimaTopAppBar(stringResource(R.string.wallet), onBackPressedDispatcher) }) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).padding(16.dp).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (cards.size > 1) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cards.forEach { c ->
                        FilterChip(selected = c.id == selectedId, onClick = { selectedId = c.id; reload() }, label = { Text("•••• " + c.last4) })
                    }
                }
            }
            if (current != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().testTag("otium_pay_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(current.scheme, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.wallet_demo_badge), style = MaterialTheme.typography.labelSmall)
                        Text("•••• •••• •••• " + current.last4, style = MaterialTheme.typography.headlineSmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(current.holder, style = MaterialTheme.typography.bodyMedium)
                            Text("valid thru " + current.expiry.takeLast(2) + "/" + current.expiry.take(2), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (current.isDefault || current.locked) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (current.isDefault) Text(stringResource(R.string.wallet_default), style = MaterialTheme.typography.labelSmall)
                                if (current.locked) Text(stringResource(R.string.wallet_locked), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !current.locked,
                        onClick = {
                            val record = engine.pay(1234)
                            store.recordTap(current.id, record.atc, record.amountCents, record.code, System.currentTimeMillis())
                            lastRecord = record
                            reload()
                        },
                        modifier = Modifier.testTag("otium_pay_button")
                    ) { Text(stringResource(R.string.wallet_pay_button)) }
                }
                lastRecord?.let { record ->
                    Text(
                        text = if (record.approved) stringResource(R.string.wallet_approved, formatCents(record.amountCents))
                        else stringResource(R.string.wallet_declined, record.code),
                        color = if (record.approved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.testTag("otium_pay_result")
                    )
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAdd = true }) { Text(stringResource(R.string.wallet_add)) }
                    OutlinedButton(onClick = { store.setDefault(current.id); reload() }) { Text(stringResource(R.string.wallet_set_default)) }
                    OutlinedButton(onClick = { store.setLocked(current.id, !current.locked); reload() }) {
                        Text(stringResource(if (current.locked) R.string.wallet_unlock else R.string.wallet_lock))
                    }
                    OutlinedButton(onClick = { store.remove(current.id); lastRecord = null; selectedId = 0L; reload() }) { Text(stringResource(R.string.wallet_remove)) }
                }
            }
            if (taps.isNotEmpty()) {
                Text(stringResource(R.string.wallet_history), style = MaterialTheme.typography.titleSmall)
                taps.forEach { tap ->
                    val r = tap.record
                    Text("ATC " + r.atc + " · " + formatCents(r.amountCents) + " · " + (if (r.approved) "approved" else "declined " + r.code))
                }
            }
        }
    }
    if (showAdd) {
        AddCardDialog(onDismiss = { showAdd = false }) { scheme, last4, expiry, holder ->
            store.add(scheme, last4, expiry, holder)
            showAdd = false
            reload()
        }
    }
}

@Composable
private fun AddCardDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var scheme by remember { mutableStateOf("") }
    var last4 by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf("") }
    var holder by remember { mutableStateOf("") }
    val valid = scheme.isNotBlank() && holder.isNotBlank() && last4.length == 4 && last4.all { it.isDigit() } && expiry.length == 4 && expiry.all { it.isDigit() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wallet_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(scheme, { scheme = it }, label = { Text(stringResource(R.string.wallet_field_scheme)) })
                OutlinedTextField(last4, { last4 = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.wallet_field_last4)) })
                OutlinedTextField(expiry, { expiry = it.filter(Char::isDigit).take(4) }, label = { Text(stringResource(R.string.wallet_field_expiry)) })
                OutlinedTextField(holder, { holder = it }, label = { Text(stringResource(R.string.wallet_field_holder)) })
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(scheme, last4, expiry, holder) }) { Text(stringResource(R.string.wallet_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.wallet_cancel)) } }
    )
}

private fun formatCents(cents: Long): String = "$" + cents / 100 + "." + "%02d".format(cents % 100)
