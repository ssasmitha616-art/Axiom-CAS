package com.axiom.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.axiom.studio.scripting.*
import com.axiom.studio.ui.theme.*

@Composable
fun ScriptSandboxScreen(
    modifier: Modifier = Modifier
) {
    var codeText by remember { mutableStateOf(ScriptInterpreter.PRESETS[0].code) }
    var consoleOutput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        Text("Developer Scripting Sandbox", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text("Built-in interpreter with variables, loops, math functions & console stdout.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(8.dp))

        // Preset Selector Row
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ScriptInterpreter.PRESETS) { preset ->
                SuggestionChip(
                    onClick = { codeText = preset.code },
                    label = { Text(preset.title) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Code Editor Box
        OutlinedTextField(
            value = codeText,
            onValueChange = { codeText = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("script_editor"),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace, fontSize = 14.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Run Button
        Button(
            onClick = {
                val interpreter = ScriptInterpreter()
                consoleOutput = interpreter.execute(codeText)
            },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
            modifier = Modifier.fillMaxWidth().testTag("run_script_button")
        ) {
            Text("▶ Run Script", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Terminal Output
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text("OUTPUT CONSOLE:", fontSize = 11.sp, color = AmberGold, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = consoleOutput.ifEmpty { "Console ready..." },
                    color = NeonEmerald,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
            }
        }
    }
}
