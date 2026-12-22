package com.astrochat.ui.reportchip

/*
 * Sample: the Today header with the report chip wired in.
 * Order: Hamburger · Namaste/Name ............ Report · Chat · Wallet
 *
 * Shows how to:
 *  1. play the chip once per app visit while a report is ready (visitId),
 *  2. fall back to "no label" when the header has no room (RC.2b),
 *  3. fade the greeting in step with the chip.
 *
 * Replace R with your app's R class, and the greeting / wallet bits with your
 * existing header components. Only the ReportChip parts are new.
 */

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.astrochat.R // TODO: your app's R

/** Smallest gap allowed between the hamburger and the open chip. Below this → RC.2b (no label). */
private val MIN_GAP_TO_MENU = 16.dp

@Composable
fun TodayHeaderWithReportChip(
    userName: String,
    balance: String,
    hasReadyReport: Boolean,
    /** Bump on every app visit (app comes to foreground). See README. */
    visitId: Int,
    onMenu: () -> Unit,
    onReports: () -> Unit,
    onChat: () -> Unit,
    onWallet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chip = rememberReportChipState()
    val label = stringResource(R.string.report_chip_ready)
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelPx = remember(label) {
        measurer.measure(label, ReportChipTokens.LabelStyle, maxLines = 1, softWrap = false).size.width
    }

    var menuEndPx by remember { mutableFloatStateOf(0f) }
    var rightStartClosedPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(visitId, hasReadyReport) {
        if (!hasReadyReport) return@LaunchedEffect
        delay(ReportChipTiming.DELAY_AFTER_TODAY_LOADS)
        // How much the chip grows when it opens
        val growPx = labelPx + with(density) {
            (ReportChipTokens.LabelGap + ReportChipTokens.PadStartOpen - ReportChipTokens.PadClosed).toPx()
        }
        val roomPx = rightStartClosedPx - growPx - menuEndPx
        val fits = rightStartClosedPx > 0f && roomPx >= with(density) { MIN_GAP_TO_MENU.toPx() }
        chip.play(showLabel = fits)
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 16.dp),
    ) {
        // Left: hamburger + greeting
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_hamburger),
                contentDescription = "Menu",
                modifier = Modifier
                    .size(19.dp, 16.dp)
                    .clickable(onClick = onMenu)
                    .onGloballyPositioned { menuEndPx = it.positionInRoot().x + it.size.width },
            )
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier.graphicsLayer {
                    alpha = chip.greetingAlpha.value
                    translationX = -ReportChipTokens.GreetingShift.toPx() * chip.greetingShift.value
                },
            ) {
                // TODO: use your existing greeting styles
                BasicText("Namaste", style = TextStyle(fontSize = 11.sp, color = Color(0xFF475467)))
                BasicText(
                    userName,
                    style = TextStyle(
                        fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Serif, color = Color(0xFF344054),
                    ),
                )
            }
        }

        // Right: Report · Chat · Wallet. Anchored to the end, so the chip grows to the left.
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .onGloballyPositioned { if (!chip.isPlaying) rightStartClosedPx = it.positionInRoot().x },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReportChip(
                state = chip,
                bookIcon = painterResource(R.drawable.ic_report_book),
                label = label,
                contentDescription = stringResource(R.string.report_chip_cd),
                onClick = onReports,
            )
            Box(
                Modifier
                    .size(34.dp)
                    .background(Color.White, CircleShape)
                    .border(1.dp, ReportChipTokens.Gray300, CircleShape)
                    .clickable(onClick = onChat),
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.ic_chat), contentDescription = "Chat", modifier = Modifier.size(20.dp))
            }
            Row(
                Modifier
                    .height(34.dp)
                    .background(Color.White, CircleShape)
                    .border(1.dp, ReportChipTokens.Gray300, CircleShape)
                    .clickable(onClick = onWallet)
                    .padding(start = 9.dp, end = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(painterResource(R.drawable.ic_wallet), contentDescription = null, modifier = Modifier.size(19.dp, 16.dp))
                Spacer(Modifier.width(4.dp))
                BasicText(
                    balance,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1D2939)),
                )
                Spacer(Modifier.width(9.dp))
                Image(painterResource(R.drawable.ic_wallet_plus), contentDescription = "Add money", modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Preview(widthDp = 360, showBackground = true)
@Composable
private fun TodayHeaderPreview() {
    var visit by remember { mutableIntStateOf(0) }
    var big by remember { mutableIntStateOf(0) }
    Column {
        TodayHeaderWithReportChip(
            userName = "Mansi",
            balance = if (big == 0) "₹0" else "₹12,345",
            hasReadyReport = true,
            visitId = visit,
            onMenu = {}, onReports = {}, onChat = {}, onWallet = {},
        )
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            BasicText("Replay", Modifier.clickable { visit++ })
            BasicText("Toggle ₹0 / ₹12,345", Modifier.clickable { big = 1 - big; visit++ })
        }
    }
}
