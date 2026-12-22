package com.astrochat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astrochat.ui.reportchip.TodayHeaderWithReportChip
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var visit by remember { mutableIntStateOf(0) }
            var name by remember { mutableIntStateOf(0) }
            var balance by remember { mutableIntStateOf(0) }
            var loop by remember { mutableIntStateOf(0) }

            LaunchedEffect(loop) {
                while (loop == 1) {
                    delay(6500)
                    visit++
                }
            }

            Column(
                Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFDFBF7))
                    .padding(top = 32.dp),
            ) {
                TodayHeaderWithReportChip(
                    userName = if (name == 0) "Mansi" else "Priyadarshini",
                    balance = if (balance == 0) "\u20B90" else "\u20B912,345",
                    hasReadyReport = true,
                    visitId = visit,
                    onMenu = {}, onReports = {}, onChat = {}, onWallet = {},
                )
                Spacer(Modifier.height(32.dp))
                Column(
                    Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Btn("Replay") { visit++ }
                    Btn(if (loop == 0) "Loop on" else "Loop off") { loop = 1 - loop; visit++ }
                    Btn(if (name == 0) "Long name (RC.2b)" else "Short name") { name = 1 - name; visit++ }
                    Btn(if (balance == 0) "Big balance" else "Zero balance") { balance = 1 - balance; visit++ }
                    BasicText(
                        "Plays 2 s after load. Tap Replay to see it again.",
                        style = TextStyle(fontSize = 12.sp, color = Color(0xFF667085)),
                    )
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun Btn(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .background(Color(0xFF1D2939), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        BasicText(
            text,
            style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        )
    }
}
