package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financial.*
import com.example.ui.theme.*

@Composable
fun FinancialScreen(
    modifier: Modifier = Modifier
) {
    var finTab by remember { mutableStateOf(0) } // 0 = TVM, 1 = Amortization, 2 = Cash Flow (NPV/IRR)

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
    var npvResult by remember { mutableStateOf("") }
    var irrResult by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        TabRow(
            selectedTabIndex = finTab,
            containerColor = DarkSurface,
            contentColor = AmberGold
        ) {
            Tab(selected = finTab == 0, onClick = { finTab = 0 }) {
                Text(
                    text = "TVM Solver",
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Tab(selected = finTab == 1, onClick = { finTab = 1 }) {
                Text(
                    text = "Amortization",
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Tab(selected = finTab == 2, onClick = { finTab = 2 }) {
                Text(
                    text = "NPV / IRR",
                    modifier = Modifier.padding(12.dp),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            when (finTab) {
                0 -> {
                    Text("Time Value of Money (TVM)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Leave ONE field empty and tap Calculate to solve for it.", fontSize = 12.sp, color = TextSecondary)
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
                            } catch (e: Exception) {
                                tvmResult = "Error: ${e.localizedMessage}"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = DarkBackground),
                        modifier = Modifier.fillMaxWidth().testTag("tvm_solve_button")
                    ) {
                        Text("Calculate TVM", fontWeight = FontWeight.Bold)
                    }

                    if (tvmResult.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = DarkSurface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tvmResult,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberGold,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                1 -> {
                    Text("Loan Amortization Schedule", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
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
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = DarkBackground),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Generate Schedule", fontWeight = FontWeight.Bold)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(modifier = Modifier.weight(1f)) {
                        items(amortSchedule.take(120)) { row ->
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkSurface)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Mo ${row.month}", fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text("Pmt: $%.2f".format(row.payment), color = AmberGold)
                                    Text("Prin: $%.2f".format(row.principalPaid), color = NeonCyan)
                                    Text("Int: $%.2f".format(row.interestPaid), color = CoralRed)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Text("Cash Flow Analysis (NPV & IRR)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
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

                            npvResult = "NPV: $%.2f".format(npv)
                            irrResult = "IRR: %.2f%%".format(irr)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = DarkBackground),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Analyze Cash Flow", fontWeight = FontWeight.Bold)
                    }

                    if (npvResult.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = DarkSurface), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(npvResult, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                                Text(irrResult, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AmberGold)
                            }
                        }
                    }
                }
            }
        }
    }
}
