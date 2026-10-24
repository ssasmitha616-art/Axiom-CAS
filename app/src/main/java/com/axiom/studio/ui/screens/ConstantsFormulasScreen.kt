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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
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
import com.axiom.studio.constants.FormulaItem
import com.axiom.studio.constants.ScientificConstant
import com.axiom.studio.constants.ScientificConstantsDatabase
import com.axiom.studio.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConstantsFormulasScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) } // 0: Constants, 1: Formulas
    var searchQuery by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("All") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Scientific Constants", fontWeight = FontWeight.Bold) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Formulas Database", fontWeight = FontWeight.Bold) })
        }

        Column(modifier = Modifier.padding(16.dp)) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search Constants & Formulas...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category Chips
            val categories = if (selectedTab == 0) listOf("All", "Physics", "Chemistry") else listOf("All", "Physics", "Chemistry", "Mathematics")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (selectedTab == 0) {
                val filteredConstants = ScientificConstantsDatabase.CONSTANTS.filter { item ->
                    (categoryFilter == "All" || item.category.equals(categoryFilter, ignoreCase = true)) &&
                            (item.name.contains(searchQuery, ignoreCase = true) || item.symbol.contains(searchQuery, ignoreCase = true) || item.description.contains(searchQuery, ignoreCase = true))
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredConstants) { item ->
                        ConstantCard(item)
                    }
                }
            } else {
                val filteredFormulas = ScientificConstantsDatabase.FORMULAS.filter { item ->
                    (categoryFilter == "All" || item.category.equals(categoryFilter, ignoreCase = true)) &&
                            (item.title.contains(searchQuery, ignoreCase = true) || item.formula.contains(searchQuery, ignoreCase = true) || item.description.contains(searchQuery, ignoreCase = true))
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredFormulas) { item ->
                        FormulaCard(item)
                    }
                }
            }
        }
    }
}

@Composable
fun ConstantCard(item: ScientificConstant) {
    val context = LocalContext.current

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Constant Value", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Copied: $text", Toast.LENGTH_SHORT).show()
    }

    fun shareItem(item: ScientificConstant) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Studio Constant:\n${item.name} (${item.symbol}) = ${item.value} ${item.unit}\n\nDescription: ${item.description}")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Constant"))
    }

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
                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(item.category, fontSize = 12.sp, color = AmberGold, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${item.symbol} = ${item.value} ${item.unit}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(item.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { copyToClipboard("${item.value}") }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Value", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { shareItem(item) }) {
                    Icon(Icons.Default.Share, contentDescription = "Share Constant", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun FormulaCard(item: FormulaItem) {
    val context = LocalContext.current

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Formula", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Copied Formula!", Toast.LENGTH_SHORT).show()
    }

    fun shareFormula(item: FormulaItem) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, "Axiom Studio Formula:\n${item.title}\n${item.formula}\n\nVariables: ${item.variables}\n\n${item.description}")
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, "Share Formula"))
    }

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
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(item.category, fontSize = 12.sp, color = AmberGold, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.formula,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(item.description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Variables: ${item.variables}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { copyToClipboard(item.formula) }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy Formula", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = { shareFormula(item) }) {
                    Icon(Icons.Default.Share, contentDescription = "Share Formula", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
