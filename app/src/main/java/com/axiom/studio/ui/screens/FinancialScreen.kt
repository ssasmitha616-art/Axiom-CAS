package com.axiom.studio.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.export.ReportExporter
import com.axiom.studio.financial.*
import com.axiom.studio.history.CalculationHistoryManager
import com.axiom.studio.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var finTab by remember { mutableStateOf(0) }
    // 0 = TVM, 1 = Amortization, 2 = Cash Flow (NPV/IRR), 3 = SIP / Investment, 4 = Depreciation & Break-Even, 5 = Black-Scholes, 6 = Live Currency

    // TVM State
    var tvmTarget by remember { mutableStateOf(TvmVariable.PMT) }
    var tvmN by remember { mutableStateOf("360") }
    var tvmIY by remember { mutableStateOf("6.5") }
    var tvmPV by remember { mutableStateOf("-300000") }
    var tvmPMT by remember { mutableStateOf("") }
    var tvmFV by remember { mutableStateOf("0") }
    var tvmCompounding by remember { mutableStateOf(12) } // 12 = monthly, 1 = annual
    var tvmTiming by remember { mutableStateOf(Timing.END) }
    var tvmResultText by remember { mutableStateOf("") }
    var tvmErrorMessage by remember { mutableStateOf<String?>(null) }

    // Amortization State
    var amortPrincipal by remember { mutableStateOf("300000") }
    var amortRate by remember { mutableStateOf("6.5") }
    var amortMonths by remember { mutableStateOf("360") }
    var amortSchedule by remember { mutableStateOf<List<AmortizationScheduleRow>>(emptyList()) }

    // Cash Flow State
    var initialInv by remember { mutableStateOf("100000") }
    var discountRate by remember { mutableStateOf("10") }
    var cashFlowsText by remember { mutableStateOf("25000, 30000, 35000, 40000, 45000") }
    var npvValue by remember { mutableStateOf<Double?>(null) }
    var irrValue by remember { mutableStateOf<Double?>(null) }
    var piValue by remember { mutableStateOf<Double?>(null) }
    var paybackValue by remember { mutableStateOf<Double?>(null) }
    var breakdownList by remember { mutableStateOf<List<CashFlowYearDetail>>(emptyList()) }

    // SIP / Investment State
    var sipMonthly by remember { mutableStateOf("10000") }
    var sipLumpsum by remember { mutableStateOf("50000") }
    var sipRate by remember { mutableStateOf("12") }
    var sipYears by remember { mutableStateOf("15") }
    var sipStepUp by remember { mutableStateOf("5") }
    var sipInflation by remember { mutableStateOf("5") }
    var sipSummary by remember { mutableStateOf<InvestmentSummary?>(null) }

    // Depreciation & Break-Even State
    var finSubTab4 by remember { mutableStateOf(0) } // 0 = Depreciation, 1 = Break-Even
    var depCost by remember { mutableStateOf("50000") }
    var depSalvage by remember { mutableStateOf("5000") }
    var depYears by remember { mutableStateOf("5") }
    var depMethod by remember { mutableStateOf(DepreciationMethod.STRAIGHT_LINE) }
    var depSchedule by remember { mutableStateOf<List<DepreciationRow>>(emptyList()) }

    var beFixedCosts by remember { mutableStateOf("200000") }
    var bePricePerUnit by remember { mutableStateOf("50") }
    var beVarCostPerUnit by remember { mutableStateOf("30") }
    var beUnitsResult by remember { mutableStateOf<Double?>(null) }
    var beRevResult by remember { mutableStateOf<Double?>(null) }

    // Black-Scholes Options State
    var spotPrice by remember { mutableStateOf("100.0") }
    var strikePrice by remember { mutableStateOf("105.0") }
    var timeToExp by remember { mutableStateOf("1.0") }
    var riskFreeRate by remember { mutableStateOf("5.0") }
    var volatility by remember { mutableStateOf("20.0") }
    var optionRes by remember { mutableStateOf<OptionResult?>(null) }

    // Live Currency State
    var curAmount by remember { mutableStateOf("100") }
    var fromCurr by remember { mutableStateOf("USD") }
    var toCurr by remember { mutableStateOf("LKR") }
    var convertedVal by remember { mutableStateOf(30250.0) }
    var isFetchingRates by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun shareText(text: String) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Studio Financial Report:\n$text")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Financial Analysis"))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ScrollableTabRow(
            selectedTabIndex = finTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = AmberGold,
            edgePadding = 12.dp
        ) {
            Tab(selected = finTab == 0, onClick = { finTab = 0 }) {
                Text(text = "TVM Solver", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 1, onClick = { finTab = 1 }) {
                Text(text = "Loan Amortization", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 2, onClick = { finTab = 2 }) {
                Text(text = "NPV / IRR", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 3, onClick = { finTab = 3 }) {
                Text(text = "SIP & Wealth", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 4, onClick = { finTab = 4 }) {
                Text(text = "Depreciation / BE", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 5, onClick = { finTab = 5 }) {
                Text(text = "Black-Scholes", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 6, onClick = { finTab = 6 }) {
                Text(text = "Live Currency", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            when (finTab) {
                0 -> {
                    // TVM Solver
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Time Value of Money (TVM)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Select the target variable to solve for, then enter values.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Solve For Target Variable:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AmberGold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                        ) {
                            TvmVariable.values().forEach { v ->
                                FilterChip(
                                    selected = tvmTarget == v,
                                    onClick = { tvmTarget = v; tvmErrorMessage = null },
                                    label = { Text(v.name, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberGold,
                                        selectedLabelColor = Color.Black
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        if (tvmTarget != TvmVariable.N) {
                            OutlinedTextField(value = tvmN, onValueChange = { tvmN = it }, label = { Text("N (Periods / Months)") }, modifier = Modifier.fillMaxWidth())
                        }
                        if (tvmTarget != TvmVariable.I_Y) {
                            OutlinedTextField(value = tvmIY, onValueChange = { tvmIY = it }, label = { Text("I/Y (Annual Interest Rate %)") }, modifier = Modifier.fillMaxWidth())
                        }
                        if (tvmTarget != TvmVariable.PV) {
                            OutlinedTextField(value = tvmPV, onValueChange = { tvmPV = it }, label = { Text("PV (Present Value, e.g. -300000)") }, modifier = Modifier.fillMaxWidth())
                        }
                        if (tvmTarget != TvmVariable.PMT) {
                            OutlinedTextField(value = tvmPMT, onValueChange = { tvmPMT = it }, label = { Text("PMT (Payment per Period)") }, modifier = Modifier.fillMaxWidth())
                        }
                        if (tvmTarget != TvmVariable.FV) {
                            OutlinedTextField(value = tvmFV, onValueChange = { tvmFV = it }, label = { Text("FV (Future Value)") }, modifier = Modifier.fillMaxWidth())
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Compounding Frequency:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilterChip(
                                        selected = tvmCompounding == 12,
                                        onClick = { tvmCompounding = 12 },
                                        label = { Text("Monthly", fontSize = 11.sp) }
                                    )
                                    FilterChip(
                                        selected = tvmCompounding == 1,
                                        onClick = { tvmCompounding = 1 },
                                        label = { Text("Annual", fontSize = 11.sp) }
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Payment Timing:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FilterChip(
                                        selected = tvmTiming == Timing.END,
                                        onClick = { tvmTiming = Timing.END },
                                        label = { Text("END", fontSize = 11.sp) }
                                    )
                                    FilterChip(
                                        selected = tvmTiming == Timing.BEGIN,
                                        onClick = { tvmTiming = Timing.BEGIN },
                                        label = { Text("BEGIN", fontSize = 11.sp) }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                tvmErrorMessage = null
                                val n = tvmN.toDoubleOrNull() ?: 0.0
                                val iy = tvmIY.toDoubleOrNull() ?: 0.0
                                val pv = tvmPV.toDoubleOrNull() ?: 0.0
                                val pmt = tvmPMT.toDoubleOrNull() ?: 0.0
                                val fv = tvmFV.toDoubleOrNull() ?: 0.0

                                try {
                                    val solved = TvmSolver.solve(
                                        target = tvmTarget,
                                        n = n,
                                        iY = iy,
                                        pv = pv,
                                        pmt = pmt,
                                        fv = fv,
                                        compoundingPerYear = tvmCompounding,
                                        timing = tvmTiming
                                    )

                                    tvmResultText = when (tvmTarget) {
                                        TvmVariable.N -> "N = %.2f Periods (%.2f Years)".format(solved, solved / tvmCompounding)
                                        TvmVariable.I_Y -> "I/Y = %.4f%% Annual Rate".format(solved)
                                        TvmVariable.PV -> "PV = $%.2f".format(solved)
                                        TvmVariable.PMT -> "PMT = $%.2f".format(solved)
                                        TvmVariable.FV -> "FV = $%.2f".format(solved)
                                    }
                                    CalculationHistoryManager.addRecord(context, "TVM (${tvmTarget.name})", tvmResultText, "Finance")
                                } catch (e: Exception) {
                                    tvmErrorMessage = e.localizedMessage ?: "Invalid input values for TVM calculation."
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().testTag("tvm_solve_button")
                        ) {
                            Text("Solve TVM (${tvmTarget.name})", fontWeight = FontWeight.Bold)
                        }

                        tvmErrorMessage?.let { err ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = CoralRed.copy(alpha = 0.2f)), modifier = Modifier.fillMaxWidth()) {
                                Text(err, color = CoralRed, modifier = Modifier.padding(12.dp), fontSize = 13.sp)
                            }
                        }

                        if (tvmResultText.isNotEmpty() && tvmErrorMessage == null) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("SOLVED RESULT", fontSize = 11.sp, color = AmberGold, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = tvmResultText,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(onClick = { shareText("TVM Calculation Result:\n$tvmResultText") }) {
                                        Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    // Loan Amortization
                    Column {
                        Text("Loan Amortization Schedule", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Calculate monthly payments (EMI) and view full schedule breakdown.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = amortPrincipal, onValueChange = { amortPrincipal = it }, label = { Text("Loan Principal ($)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = amortRate, onValueChange = { amortRate = it }, label = { Text("Interest Rate (%)") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = amortMonths, onValueChange = { amortMonths = it }, label = { Text("Loan Duration (Months, e.g. 360)") }, modifier = Modifier.fillMaxWidth())

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val p = amortPrincipal.toDoubleOrNull() ?: 300000.0
                                val r = amortRate.toDoubleOrNull() ?: 6.5
                                val m = amortMonths.toIntOrNull() ?: 360
                                amortSchedule = AmortizationCalculator.generateSchedule(p, r, m)
                                CalculationHistoryManager.addRecord(context, "Amortization ($p at $r%)", "Schedule generated for $m months", "Finance")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = DarkBackground),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Generate Schedule", fontWeight = FontWeight.Bold)
                        }

                        if (amortSchedule.isNotEmpty()) {
                            val totalPayment = amortSchedule.sumOf { it.payment }
                            val totalInterest = amortSchedule.sumOf { it.interestPaid }
                            val monthlyEmi = amortSchedule.firstOrNull()?.payment ?: 0.0

                            Spacer(modifier = Modifier.height(12.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("MONTHLY EMI", fontSize = 10.sp, color = AmberGold, fontWeight = FontWeight.Bold)
                                            Text("$%.2f".format(monthlyEmi), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                                        }
                                        Column {
                                            Text("TOTAL INTEREST", fontSize = 10.sp, color = AmberGold, fontWeight = FontWeight.Bold)
                                            Text("$%.2f".format(totalInterest), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CoralRed, fontFamily = FontFamily.Monospace)
                                        }
                                        Column {
                                            Text("TOTAL PAYABLE", fontSize = 10.sp, color = AmberGold, fontWeight = FontWeight.Bold)
                                            Text("$%.2f".format(totalPayment), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        val p = amortPrincipal.toDoubleOrNull() ?: 300000.0
                                        val r = amortRate.toDoubleOrNull() ?: 6.5
                                        val m = amortMonths.toIntOrNull() ?: 360
                                        val file = ReportExporter.generateAmortizationPdf(context, amortSchedule, p, r, m / 12)
                                        file?.let { ReportExporter.shareFile(context, it, "application/pdf") }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export PDF", fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val file = ReportExporter.generateAmortizationCsv(context, amortSchedule)
                                        ReportExporter.shareFile(context, file, "text/csv")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Export CSV", fontSize = 12.sp)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(amortSchedule) { row ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Mo ${row.month}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                                            Text("Pmt: $%.2f".format(row.payment), color = AmberGold, fontSize = 12.sp)
                                            Text("Prin: $%.2f".format(row.principalPaid), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                                            Text("Int: $%.2f".format(row.interestPaid), color = CoralRed, fontSize = 12.sp)
                                            Text("Bal: $%.0f".format(row.remainingBalance), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // Cash Flow Analysis (NPV & IRR)
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Cash Flow Analysis (NPV & IRR)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Evaluates Net Present Value, Internal Rate of Return & Discounted Cash Flows.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(value = initialInv, onValueChange = { initialInv = it }, label = { Text("Initial Investment Outflow ($)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = discountRate, onValueChange = { discountRate = it }, label = { Text("Discount Rate (%)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(
                            value = cashFlowsText,
                            onValueChange = { cashFlowsText = it },
                            label = { Text("Annual Cash Inflows (comma or space separated)") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val inv = initialInv.toDoubleOrNull() ?: 100000.0
                                val r = discountRate.toDoubleOrNull() ?: 10.0
                                val cfs = cashFlowsText.split(Regex("[,\\s]+")).mapNotNull { it.trim().toDoubleOrNull() }

                                val npv = CashFlowAnalytics.calculateNPV(r, inv, cfs)
                                val irr = CashFlowAnalytics.calculateIRR(inv, cfs)
                                val pi = CashFlowAnalytics.calculateProfitabilityIndex(r, inv, cfs)
                                val payback = CashFlowAnalytics.calculatePaybackPeriod(inv, cfs)
                                val breakdown = CashFlowAnalytics.generateYearlyBreakdown(r, inv, cfs)

                                npvValue = npv
                                irrValue = irr
                                piValue = pi
                                paybackValue = payback
                                breakdownList = breakdown

                                CalculationHistoryManager.addRecord(context, "NPV/IRR Analysis", "NPV = $%.2f | IRR = %.2f%%".format(npv, irr), "Finance")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Calculate NPV & IRR", fontWeight = FontWeight.Bold)
                        }

                        npvValue?.let { npv ->
                            val irr = irrValue ?: 0.0
                            val pi = piValue ?: 0.0
                            val payback = paybackValue ?: 0.0

                            Spacer(modifier = Modifier.height(16.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("NPV & IRR SUMMARY", fontWeight = FontWeight.Bold, color = AmberGold, fontSize = 13.sp)
                                        IconButton(onClick = {
                                            shareText("Cash Flow Analysis:\nNPV: $%.2f\nIRR: %.2f%%\nProfitability Index: %.2f\nPayback Period: ${if (payback.isNaN()) "N/A" else "%.2f Years".format(payback)}".format(npv, irr, pi))
                                        }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("Net Present Value (NPV):", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$%.2f".format(npv), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = if (npv >= 0) NeonEmerald else CoralRed, fontFamily = FontFamily.Monospace)
                                        }
                                        Column {
                                            Text("Internal Rate of Return (IRR):", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("%.2f%%".format(irr), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AmberGold, fontFamily = FontFamily.Monospace)
                                        }
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Profitability Index (PI): %.2f".format(pi), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Payback: ${if (payback.isNaN()) "No payback" else "%.2f Years".format(payback)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                val inv = initialInv.toDoubleOrNull() ?: 100000.0
                                                val r = discountRate.toDoubleOrNull() ?: 10.0
                                                val cfs = cashFlowsText.split(Regex("[,\\s]+")).mapNotNull { it.trim().toDoubleOrNull() }
                                                val file = ReportExporter.generateCashFlowPdf(context, npv, irr, inv, r, cfs)
                                                file?.let { ReportExporter.shareFile(context, it, "application/pdf") }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Export PDF Report", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val inv = initialInv.toDoubleOrNull() ?: 100000.0
                                                val r = discountRate.toDoubleOrNull() ?: 10.0
                                                val cfs = cashFlowsText.split(Regex("[,\\s]+")).mapNotNull { it.trim().toDoubleOrNull() }
                                                val file = ReportExporter.generateCashFlowCsv(context, npv, irr, inv, r, cfs)
                                                ReportExporter.shareFile(context, file, "text/csv")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Export CSV Report", fontSize = 12.sp)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("DISCOUNTED CASH FLOW BREAKDOWN:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        breakdownList.forEach { item ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text("Yr ${item.year}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                                                    Text("Inflow: $%.2f".format(item.cashFlow), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                                    Text("PV: $%.2f".format(item.discountedValue), fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = AmberGold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    // SIP & Wealth Growth Calculator
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("SIP & Investment Growth Calculator", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Calculate long-term wealth accumulation for SIP, Lumpsum, Step-up & Inflation.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = sipMonthly, onValueChange = { sipMonthly = it }, label = { Text("Monthly Deposit ($)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = sipLumpsum, onValueChange = { sipLumpsum = it }, label = { Text("Initial Lumpsum ($)") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = sipRate, onValueChange = { sipRate = it }, label = { Text("Expected Return (% p.a.)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = sipYears, onValueChange = { sipYears = it }, label = { Text("Duration (Years)") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = sipStepUp, onValueChange = { sipStepUp = it }, label = { Text("Annual Step-Up (%)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = sipInflation, onValueChange = { sipInflation = it }, label = { Text("Expected Inflation (%)") }, modifier = Modifier.weight(1f))
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val deposit = sipMonthly.toDoubleOrNull() ?: 10000.0
                                val lump = sipLumpsum.toDoubleOrNull() ?: 0.0
                                val rate = sipRate.toDoubleOrNull() ?: 12.0
                                val years = sipYears.toIntOrNull() ?: 15
                                val stepUp = sipStepUp.toDoubleOrNull() ?: 0.0
                                val inf = sipInflation.toDoubleOrNull() ?: 5.0

                                val summary = InvestmentCalculator.calculateInvestment(
                                    monthlyDeposit = deposit,
                                    initialLumpsum = lump,
                                    annualReturnPercent = rate,
                                    durationYears = years,
                                    annualStepUpPercent = stepUp,
                                    annualInflationPercent = inf
                                )
                                sipSummary = summary
                                CalculationHistoryManager.addRecord(context, "SIP Growth ($deposit/mo, $years yrs)", "Total Value: $%.2f".format(summary.totalValue), "Finance")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().testTag("sip_calculate_button")
                        ) {
                            Text("Calculate Wealth Projection", fontWeight = FontWeight.Bold)
                        }

                        sipSummary?.let { summary ->
                            Spacer(modifier = Modifier.height(16.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("WEALTH ACCUMULATION SUMMARY", fontWeight = FontWeight.Bold, color = AmberGold, fontSize = 12.sp)
                                        IconButton(onClick = {
                                            shareText("SIP Wealth Projection:\nTotal Invested: $%.2f\nEstimated Returns: $%.2f\nTotal Value: $%.2f\nInflation Adjusted Real Value: $%.2f".format(summary.totalInvested, summary.estimatedReturns, summary.totalValue, summary.inflationAdjustedTotal))
                                        }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("TOTAL INVESTED", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$%.2f".format(summary.totalInvested), fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                        }
                                        Column {
                                            Text("ESTIMATED RETURNS", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$%.2f".format(summary.estimatedReturns), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = NeonEmerald, fontFamily = FontFamily.Monospace)
                                        }
                                    }

                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("NOMINAL TOTAL VALUE", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$%.2f".format(summary.totalValue), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AmberGold, fontFamily = FontFamily.Monospace)
                                        }
                                        Column {
                                            Text("INFLATION ADJUSTED REAL VALUE", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$%.2f".format(summary.inflationAdjustedTotal), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text("YEAR-BY-YEAR GROWTH TABLE:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        summary.yearlyBreakdown.forEach { item ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                shape = RoundedCornerShape(4.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("Yr ${item.year}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                                    Text("Inv: $%.0f".format(item.totalInvested), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                    Text("Val: $%.0f".format(item.futureValue), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AmberGold, fontFamily = FontFamily.Monospace)
                                                    Text("Real: $%.0f".format(item.inflationAdjustedValue), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    // Depreciation & Break-Even Analysis
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        TabRow(selectedTabIndex = finSubTab4, containerColor = MaterialTheme.colorScheme.surface) {
                            Tab(selected = finSubTab4 == 0, onClick = { finSubTab4 = 0 }) {
                                Text("Depreciation Schedule", modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Tab(selected = finSubTab4 == 1, onClick = { finSubTab4 = 1 }) {
                                Text("Break-Even Analysis", modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (finSubTab4 == 0) {
                            // Depreciation
                            Text("Asset Depreciation Calculator", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = depCost, onValueChange = { depCost = it }, label = { Text("Initial Cost ($)") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = depSalvage, onValueChange = { depSalvage = it }, label = { Text("Salvage Value ($)") }, modifier = Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(value = depYears, onValueChange = { depYears = it }, label = { Text("Useful Life (Years)") }, modifier = Modifier.fillMaxWidth())

                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Depreciation Method:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AmberGold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                FilterChip(
                                    selected = depMethod == DepreciationMethod.STRAIGHT_LINE,
                                    onClick = { depMethod = DepreciationMethod.STRAIGHT_LINE },
                                    label = { Text("Straight Line", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = depMethod == DepreciationMethod.DECLINING_BALANCE,
                                    onClick = { depMethod = DepreciationMethod.DECLINING_BALANCE },
                                    label = { Text("Declining Bal", fontSize = 11.sp) }
                                )
                                FilterChip(
                                    selected = depMethod == DepreciationMethod.SUM_OF_YEARS_DIGITS,
                                    onClick = { depMethod = DepreciationMethod.SUM_OF_YEARS_DIGITS },
                                    label = { Text("Sum-Digits", fontSize = 11.sp) }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val cost = depCost.toDoubleOrNull() ?: 50000.0
                                    val salvage = depSalvage.toDoubleOrNull() ?: 5000.0
                                    val life = depYears.toIntOrNull() ?: 5
                                    depSchedule = DepreciationBreakEven.generateDepreciationSchedule(cost, salvage, life, depMethod)
                                    CalculationHistoryManager.addRecord(context, "Depreciation ($cost)", "${depMethod.name} $life yrs", "Finance")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Generate Depreciation Schedule", fontWeight = FontWeight.Bold)
                            }

                            if (depSchedule.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("SCHEDULE BREAKDOWN", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = AmberGold)
                                        Spacer(modifier = Modifier.height(8.dp))

                                        depSchedule.forEach { row ->
                                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                                Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("Yr ${row.year}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                                    Text("Exp: $%.0f".format(row.depreciationExpense), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                    Text("Accum: $%.0f".format(row.accumulatedDepreciation), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                    Text("Book: $%.0f".format(row.bookValue), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AmberGold, fontFamily = FontFamily.Monospace)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Break-Even Analysis
                            Text("Break-Even Point Calculator", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(value = beFixedCosts, onValueChange = { beFixedCosts = it }, label = { Text("Fixed Costs ($)") }, modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = bePricePerUnit, onValueChange = { bePricePerUnit = it }, label = { Text("Price per Unit ($)") }, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = beVarCostPerUnit, onValueChange = { beVarCostPerUnit = it }, label = { Text("Variable Cost/Unit ($)") }, modifier = Modifier.weight(1f))
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val fc = beFixedCosts.toDoubleOrNull() ?: 200000.0
                                    val price = bePricePerUnit.toDoubleOrNull() ?: 50.0
                                    val vc = beVarCostPerUnit.toDoubleOrNull() ?: 30.0

                                    beUnitsResult = DepreciationBreakEven.calculateBreakEvenUnits(fc, price, vc)
                                    beRevResult = DepreciationBreakEven.calculateBreakEvenRevenue(fc, price, vc)

                                    CalculationHistoryManager.addRecord(context, "Break-Even", "Units: %.0f | Rev: $%.2f".format(beUnitsResult, beRevResult), "Finance")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Calculate Break-Even Point", fontWeight = FontWeight.Bold)
                            }

                            beUnitsResult?.let { units ->
                                val rev = beRevResult ?: 0.0
                                val price = bePricePerUnit.toDoubleOrNull() ?: 50.0
                                val vc = beVarCostPerUnit.toDoubleOrNull() ?: 30.0
                                val margin = price - vc
                                val marginRatio = if (price > 0) (margin / price) * 100.0 else 0.0

                                Spacer(modifier = Modifier.height(16.dp))
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("BREAK-EVEN SUMMARY", fontWeight = FontWeight.Bold, color = AmberGold, fontSize = 12.sp)
                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column {
                                                Text("BREAK-EVEN UNITS", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("%.0f Units".format(units), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                                            }
                                            Column {
                                                Text("BREAK-EVEN REVENUE", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("$%.2f".format(rev), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AmberGold, fontFamily = FontFamily.Monospace)
                                            }
                                        }

                                        HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                                        Text("Unit Contribution Margin: $%.2f".format(margin), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Contribution Margin Ratio: %.2f%%".format(marginRatio), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
                5 -> {
                    // Black-Scholes Options Pricing & Greeks
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Black-Scholes Options & Greeks", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Calculate European Call/Put option prices & risk sensitivities.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = spotPrice, onValueChange = { spotPrice = it }, label = { Text("Spot Price (S)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = strikePrice, onValueChange = { strikePrice = it }, label = { Text("Strike Price (K)") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = timeToExp, onValueChange = { timeToExp = it }, label = { Text("Time (Years)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = riskFreeRate, onValueChange = { riskFreeRate = it }, label = { Text("Rate (%)") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(value = volatility, onValueChange = { volatility = it }, label = { Text("Volatility / Vol (%)") }, modifier = Modifier.fillMaxWidth())

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val s = spotPrice.toDoubleOrNull() ?: 100.0
                                val k = strikePrice.toDoubleOrNull() ?: 105.0
                                val t = timeToExp.toDoubleOrNull() ?: 1.0
                                val r = (riskFreeRate.toDoubleOrNull() ?: 5.0) / 100.0
                                val vol = (volatility.toDoubleOrNull() ?: 20.0) / 100.0

                                val res = BlackScholesEngine.calculateOption(s, k, t, r, vol)
                                optionRes = res
                                CalculationHistoryManager.addRecord(context, "Option S=$s K=$k", "Call $%.2f | Put $%.2f".format(res.callPrice, res.putPrice), "Finance")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Calculate Option Pricing", fontWeight = FontWeight.Bold)
                        }

                        optionRes?.let { res ->
                            Spacer(modifier = Modifier.height(16.dp))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("BLACK-SCHOLES PRICING", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        IconButton(onClick = {
                                            shareText("Black-Scholes Pricing:\nCall Price: $%.4f\nPut Price: $%.4f\nDelta (Call): %.4f\nGamma: %.4f\nVega: %.4f\nTheta (Call): %.4f".format(res.callPrice, res.putPrice, res.deltaCall, res.gamma, res.vega, res.thetaCall))
                                        }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Call Price: $%.4f".format(res.callPrice), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                                        Text("Put Price: $%.4f".format(res.putPrice), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AmberGold, fontFamily = FontFamily.Monospace)
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                                    Text("OPTION GREEKS (SENSITIVITIES):", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Delta (Call): %.4f | Delta (Put): %.4f".format(res.deltaCall, res.deltaPut), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                    Text("Gamma: %.6f".format(res.gamma), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                    Text("Vega (1%% Vol): %.4f".format(res.vega), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                    Text("Theta (Call/Day): %.4f | Theta (Put/Day): %.4f".format(res.thetaCall, res.thetaPut), fontSize = 13.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
                6 -> {
                    // Live Currency Exchange Rates & Converter
                    LaunchedEffect(Unit) {
                        LiveCurrencyService.init(context)
                        convertedVal = LiveCurrencyService.convertCurrency(curAmount.toDoubleOrNull() ?: 100.0, fromCurr, toCurr)
                    }

                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Live Currency Rates & Converter", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                Text("Real-time global currency exchange with offline cache", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    isFetchingRates = true
                                    val success = LiveCurrencyService.fetchLiveRates(context)
                                    isFetchingRates = false
                                    if (success) {
                                        Toast.makeText(context, "Live exchange rates updated!", Toast.LENGTH_SHORT).show()
                                        convertedVal = LiveCurrencyService.convertCurrency(curAmount.toDoubleOrNull() ?: 100.0, fromCurr, toCurr)
                                    } else {
                                        Toast.makeText(context, "Using cached exchange rates.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) {
                                if (isFetchingRates) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Live Rates", tint = AmberGold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = curAmount,
                            onValueChange = {
                                curAmount = it
                                val amt = it.toDoubleOrNull() ?: 0.0
                                convertedVal = LiveCurrencyService.convertCurrency(amt, fromCurr, toCurr)
                            },
                            label = { Text("Amount") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = fromCurr,
                                onValueChange = {
                                    fromCurr = it.uppercase()
                                    val amt = curAmount.toDoubleOrNull() ?: 0.0
                                    convertedVal = LiveCurrencyService.convertCurrency(amt, fromCurr, toCurr)
                                },
                                label = { Text("From Currency (e.g. USD, LKR)") },
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = {
                                    val temp = fromCurr
                                    fromCurr = toCurr
                                    toCurr = temp
                                    val amt = curAmount.toDoubleOrNull() ?: 0.0
                                    convertedVal = LiveCurrencyService.convertCurrency(amt, fromCurr, toCurr)
                                },
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Swap Currencies", tint = AmberGold)
                            }

                            OutlinedTextField(
                                value = toCurr,
                                onValueChange = {
                                    toCurr = it.uppercase()
                                    val amt = curAmount.toDoubleOrNull() ?: 0.0
                                    convertedVal = LiveCurrencyService.convertCurrency(amt, fromCurr, toCurr)
                                },
                                label = { Text("To Currency (e.g. LKR, EUR)") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("CONVERTED VALUE:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "%.2f %s".format(convertedVal, toCurr),
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberGold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Exchange Rate: 1 %s = %.4f %s".format(fromCurr, LiveCurrencyService.convertCurrency(1.0, fromCurr, toCurr), toCurr), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("POPULAR CURRENCY CODES:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        val supportedList = LiveCurrencyService.getSupportedCurrencies()
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("USD", "LKR", "EUR", "GBP", "JPY", "INR", "AUD", "CAD").forEach { code ->
                                FilterChip(
                                    selected = fromCurr == code || toCurr == code,
                                    onClick = {
                                        if (fromCurr != code) {
                                            toCurr = code
                                        } else {
                                            fromCurr = code
                                        }
                                        val amt = curAmount.toDoubleOrNull() ?: 0.0
                                        convertedVal = LiveCurrencyService.convertCurrency(amt, fromCurr, toCurr)
                                    },
                                    label = { Text(code, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
