package protect.card_locker.otiumpay

import android.os.Bundle
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import protect.card_locker.CatimaComponentActivity
import protect.card_locker.R
import protect.card_locker.compose.CatimaTopAppBar
import protect.card_locker.compose.theme.CatimaTheme

/** OTIUM Pay's wallet demo: a card face, a simulated tap and the issuer's confirmation. All on the phone. */
class WalletActivity : CatimaComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fixedEdgeToEdge()
        val engine = WalletEngine()
        setContent {
            CatimaTheme {
                WalletScreen(engine, onBackPressedDispatcher)
            }
        }
    }
}

@Composable
fun WalletScreen(engine: WalletEngine, onBackPressedDispatcher: OnBackPressedDispatcher) {
    val records = remember { mutableStateOf(engine.records) }
    val card = engine.issuer.card
    Scaffold(
        topBar = { CatimaTopAppBar(stringResource(R.string.wallet), onBackPressedDispatcher) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("otium_pay_card"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.wallet_card_scheme), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.wallet_demo_badge), style = MaterialTheme.typography.labelSmall)
                    Text("•••• •••• •••• " + card.pan.takeLast(4), style = MaterialTheme.typography.headlineSmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.wallet_card_holder), style = MaterialTheme.typography.bodyMedium)
                        Text("valid thru " + card.expiry.take(2) + "/" + card.expiry.takeLast(2), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { engine.pay(1234); records.value = engine.records.toList() }, modifier = Modifier.testTag("otium_pay_button")) {
                    Text(stringResource(R.string.wallet_pay_button))
                }
            }
            val last = records.value.firstOrNull()
            if (last != null) {
                Text(
                    text = if (last.approved) stringResource(R.string.wallet_approved, formatCents(last.amountCents))
                    else stringResource(R.string.wallet_declined, last.code),
                    color = if (last.approved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("otium_pay_result")
                )
            }
            if (records.value.size > 1) {
                Text(stringResource(R.string.wallet_history), style = MaterialTheme.typography.titleSmall)
                records.value.drop(1).forEach { Text("ATC " + it.atc + " · " + formatCents(it.amountCents) + " · " + it.code) }
            }
        }
    }
}

private fun formatCents(cents: Long): String = "$" + cents / 100 + "." + "%02d".format(cents % 100)
