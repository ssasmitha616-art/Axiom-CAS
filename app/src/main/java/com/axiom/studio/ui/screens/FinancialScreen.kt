package com.axiom.studio.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    var finTab by remember { mutableStateOf(0) } // 0 = TVM, 1 = Amortization, 2 = Cash Flow (NPV/IRR), 3 = Black-Scholes Options, 4 = Live Currency

    // TVM State
    var nVal by remember { mutableStateOf("360") } // 30 yr mortgage
    var iYVal by remember { mutableStateOf("6.5") }
    var pvVal by remember { mutableStateOf("-300000") }
    var pmtVal by remember { mutableStateOf("") }
    var fvVal by remember { mutableStateOf("0") }
    var tvmResult by remember { mutableStateOf("") }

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

    // Black-Scholes Options State
    var spotPrice by remember { mutableStateOf("100.0") }
    var strikePrice by remember { mutableStateOf("105.0") }
    var timeToExp by remember { mutableStateOf("1.0") } // 1 year
    var riskFreeRate by remember { mutableStateOf("5.0") } // 5%
    var volatility by remember { mutableStateOf("20.0") } // 20%
    var optionRes by remember { mutableStateOf<OptionResult?>(null) }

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
                Text(text = "Amortization", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 2, onClick = { finTab = 2 }) {
                Text(text = "NPV / IRR", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 3, onClick = { finTab = 3 }) {
                Text(text = "Black-Scholes Options", modifier = Modifier.padding(12.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Tab(selected = finTab == 4, onClick = { finTab = 4 }) {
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
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Time Value of Money (TVM)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Leave ONE field empty and tap Calculate to solve for it.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(value = nVal, onValueChange = { nVal = it }, label = { Text("N (Periods / Months)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = iYVal, onValueChange = { iYVal = it }, label = { Text("I/Y (Annual Interest Rate %)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pvVal, onValueChange = { pvVal = it }, label = { Text("PV (Present Value)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = pmtVal, onValueChange = { pmtVal = it }, label = { Text("PMT (Payment per Period)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = fvVal, onValueChange = { fvVal = it }, label = { Text("FV (Future Value)") }, modifier = Modifier.fillMaxWidth())

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val n = nVal.toDoubleOrNull()
                                val iy = iYVal.toDoubleOrNull()
                                val pv = pvVal.toDoubleOrNull()
                                val pmt = pmtVal.toDoubleOrNull()
                                val fv = fvVal.toDoubleOrNull()

                                try {
                                    val solved = TvmSolver.solve(n, iy, pv, pmt, fv)
                                    val varName = when {
                                        n == null -> "N"
                                        iy == null -> "I/Y"
                                        pv == null -> "PV"
                                        pmt == null -> "PMT"
                                        else -> "FV"
                                    }
                                    tvmResult = "$varName = %.4f".format(solved)
                                    CalculationHistoryManager.addRecord(context, "TVM ($varName)", tvmResult, "Finance")
                                } catch (e: Exception) {
                                    tvmResult = "Error: ${e.localizedMessage}"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().testTag("tvm_solve_button")
                        ) {
                            Text("Calculate TVM", fontWeight = FontWeight.Bold)
                        }

                        if (tvmResult.isNotEmpty()) {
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
                                    Text(
                                        text = tvmResult,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberGold
                                    )
                                    IconButton(onClick = { shareText("TVM Calculation Result:\n$tvmResult") }) {
                                        Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column {
                        Text("Loan Amortization Schedule", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = amortPrincipal, onValueChange = { amortPrincipal = it }, label = { Text("Principal ($)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = amortRate, onValueChange = { amortRate = it }, label = { Text("Rate (%)") }, modifier = Modifier.weight(1f))
                        }
                        OutlinedTextField(value = amortMonths, onValueChange = { amortMonths = it }, label = { Text("Months") }, modifier = Modifier.fillMaxWidth())

                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val p = amortPrincipal.toDoubleOrNull() ?: 300000.0
                                val r = amortRate.toDoubleOrNull() ?: 6.5
                                val m = amortMonths.toIntOrNull() ?: 360
                                amortSchedule = AmortizationCalculator.generateSchedule(p, r, m)
                                CalculationHistoryManager.addRecord(context, "Amortization ($p at $r%)", "Monthly Schedule generated", "Finance")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = DarkBackground),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Generate Schedule", fontWeight = FontWeight.Bold)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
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
                                Text("Export PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val file = ReportExporter.generateAmortizationCsv(context, amortSchedule)
                                    ReportExporter.shareFile(context, file, "text/csv")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Export CSV")
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        LazyColumn(modifier = Modifier.weight(1f)) {
                            items(amortSchedule.take(120)) { row ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Mo ${row.month}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Pmt: $%.2f".format(row.payment), color = AmberGold)
                                        Text("Prin: $%.2f".format(row.principalPaid), color = MaterialTheme.colorScheme.primary)
                                        Text("Int: $%.2f".format(row.interestPaid), color = CoralRed)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Cash Flow Analysis (NPV & IRR)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Evaluates Net Present Value, Internal Rate of Return & Discounted Cash Flows.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(value = initialInv, onValueChange = { initialInv = it }, label = { Text("Initial Outflow ($)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = discountRate, onValueChange = { discountRate = it }, label = { Text("Discount Rate (%)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = cashFlowsText, onValueChange = { cashFlowsText = it }, label = { Text("Annual Cash Inflows (comma separated)") }, modifier = Modifier.fillMaxWidth())

                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val inv = initialInv.toDoubleOrNull() ?: 100000.0
                                val r = discountRate.toDoubleOrNull() ?: 10.0
                                val cfs = cashFlowsText.split(",").mapNotNull { it.trim().toDoubleOrNull() }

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
                                            shareText("Cash Flow Analysis:\nNPV: $%.2f\nIRR: %.2f%%\nProfitability Index: %.2f\nPayback Period: %.2f Years".format(npv, irr, pi, payback))
                                        }) {
                                            Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("Net Present Value (NPV):", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("$%.2f".format(npv), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace)
                                        }
                                        Column {
                                            Text("Internal Rate of Return (IRR):", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("%.2f%%".format(irr), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AmberGold, fontFamily = FontFamily.Monospace)
                                        }
                                    }

                                    Divider(modifier = Modifier.padding(vertical = 12.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Profitability Index (PI): %.2f".format(pi), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Payback: %.2f Years".format(payback), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                val inv = initialInv.toDoubleOrNull() ?: 100000.0
                                                val r = discountRate.toDoubleOrNull() ?: 10.0
                                                val cfs = cashFlowsText.split(",").mapNotNull { it.trim().toDoubleOrNull() }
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
                                                val cfs = cashFlowsText.split(",").mapNotNull { it.trim().toDoubleOrNull() }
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
                    // Black-Scholes Options Pricing & Greeks
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text("Black-Scholes Options & Greeks", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Text("Calculate European Call/Put option prices & risk sensitivities.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = spotPrice, onValueChange = { spotPrice = it }, label = { Text("Spot Price (S)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = strikePrice, onValueChange = { strikePrice = it }, label = { Text("Strike (K)") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = timeToExp, onValueChange = { timeToExp = it }, label = { Text("Time (Years)") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = riskFreeRate, onValueChange = { riskFreeRate = it }, label = { Text("Rate (%)") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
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
                                    Divider(modifier = Modifier.padding(vertical = 10.dp))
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
                4 -> {
                    // Live Currency Exchange Rates & Converter
                    var curAmount by remember { mutableStateOf("100") }
                    var fromCurr by remember { mutableStateOf("USD") }
                    var toCurr by remember { mutableStateOf("LKR") }
                    var convertedVal by remember { mutableStateOf(30250.0) }
                    var isFetching by remember { mutableStateOf(false) }
                    val scope = rememberCoroutineScope()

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
                                Text("Real-time global currency API with offline cache", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    isFetching = true
                                    val success = LiveCurrencyService.fetchLiveRates(context)
                                    isFetching = false
                                    if (success) {
                                        Toast.makeText(context, "Live exchange rates updated!", Toast.LENGTH_SHORT).show()
                                        convertedVal = LiveCurrencyService.convertCurrency(curAmount.toDoubleOrNull() ?: 100.0, fromCurr, toCurr)
                                    } else {
                                        Toast.makeText(context, "Using cached offline rates.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) {
                                if (isFetching) {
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

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = fromCurr,
                                onValueChange = {
                                    fromCurr = it.uppercase()
                                    val amt = curAmount.toDoubleOrNull() ?: 0.0
                                    convertedVal = LiveCurrencyService.convertCurrency(amt, fromCurr, toCurr)
                                },
                                label = { Text("From Currency (e.g. USD, EUR, LKR)") },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = toCurr,
                                onValueChange = {
                                    toCurr = it.uppercase()
                                    val amt = curAmount.toDoubleOrNull() ?: 0.0
                                    convertedVal = LiveCurrencyService.convertCurrency(amt, fromCurr, toCurr)
                                },
                                label = { Text("To Currency (e.g. LKR, GBP, JPY)") },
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
                                Text("Rate: 1 %s = %.4f %s".format(fromCurr, LiveCurrencyService.convertCurrency(1.0, fromCurr, toCurr), toCurr), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text("AVAILABLE CURRENCY CODES:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("USD, LKR, EUR, GBP, JPY, AUD, CAD, CHF, INR, CNY, BRL, SGD, AED, SAR, KRW", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
