package com.axiom.studio.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.ai.OfflineMathEngine
import com.axiom.studio.ai.OfflineSolution
import com.axiom.studio.history.CalculationHistoryManager
import com.axiom.studio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineSolverScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var commandInput by remember { mutableStateOf("solve 2x + 6 = 18") }
    var solution by remember { mutableStateOf<OfflineSolution?>(OfflineMathEngine.solveCommand(commandInput)) }

    val presetCommands = listOf(
        "solve 2x + 6 = 18",
        "derive sin(x) + x^2",
        "integrate x^3 - 2x",
        "stats 12, 18, 25, 30, 42",
        "convert 100 km to mi",
        "constant c"
    )

    fun runSolve(cmd: String) {
        if (cmd.isBlank()) return
        commandInput = cmd
        val res = OfflineMathEngine.solveCommand(cmd)
        solution = res
        CalculationHistoryManager.addRecord(context, cmd, res.mainResult, "Offline Solver")
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Math Solution", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Solution Copied!", Toast.LENGTH_SHORT).show()
    }

    fun shareSolution(sol: OfflineSolution) {
        val stepsStr = sol.steps.joinToString("\n") { "• ${it.title}: ${it.detail}" }
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Offline Math Solver:\nQuery: ${sol.query}\nResult: ${sol.mainResult}\n\nSteps:\n$stepsStr")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Math Solution"))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Offline Smart Math Command Solver", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text("100% Offline worked math solutions. Type any command or expression.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(12.dp))

        // Preset Shortcut Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presetCommands) { cmd ->
                SuggestionChip(
                    onClick = { runSolve(cmd) },
                    label = { Text(cmd, fontSize = 12.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Command Input Field with Send Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                label = { Text("Command (e.g. solve 2x + 6 = 18)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            IconButton(
                onClick = { runSolve(commandInput) },
                colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Solve", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Worked Solution Card
        solution?.let { sol ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(sol.category, fontWeight = FontWeight.Bold, color = AmberGold, fontSize = 13.sp)
                        Row {
                            IconButton(onClick = { copyToClipboard("${sol.query}\n${sol.mainResult}") }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { shareSolution(sol) }) {
                                Icon(Icons.Default.Share, contentDescription = "Share", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text("COMMAND: ${sol.query}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Spacer(modifier = Modifier.height(12.dp))

                    // Prominent Result Box
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("ANSWER RESULT:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = sol.mainResult,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (sol.steps.isNotEmpty()) {
                        Text("STEP-BY-STEP WORKED SOLUTION:", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            sol.steps.forEach { step ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(step.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(step.detail, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }

                    if (sol.tips.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Note: ${sol.tips}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
