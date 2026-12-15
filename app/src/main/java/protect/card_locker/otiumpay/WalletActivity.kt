package protect.card_locker.otiumpay

import android.os.Bundle
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import protect.card_locker.CatimaComponentActivity
import protect.card_locker.DBHelper
import protect.card_locker.compose.theme.CatimaTheme

/** OTIUM Pay's wallet demo: stored card metadata, a simulated tap and the issuer's confirmation. All on the phone. */
class WalletActivity : CatimaComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fixedEdgeToEdge()
        val store = PaymentCardStore(DBHelper(applicationContext).writableDatabase)
        setContent {
            CatimaTheme {
                WalletScreen(store, WalletEngine(), onBackPressedDispatcher)
            }
        }
    }
}
