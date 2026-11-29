package dev.shipit.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bad = Color(0xFFFF6B6B)
private val Good = Color(0xFF5BD68A)
private val Muted = Color(0xFFB0B0B8)

private enum class Tab(val label: String) {
    Sdk("SDK levels"),
    Libraries("Libraries"),
    Lines("Line count"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    ReportScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ReportScreen() {
    val context = LocalContext.current
    val report = remember { BuildReport.load(context) }
    var tab by rememberSaveable { mutableStateOf(Tab.Sdk) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .semantics { testTagsAsResourceId = true }
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        Text(
            text = Variant.LABEL,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Muted,
        )
        Text(
            text = Variant.TITLE,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 34.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(Variant.SUBTITLE, fontSize = 17.sp, color = Muted)
        Spacer(Modifier.height(16.dp))
        DriftCard(report)
        Spacer(Modifier.height(16.dp))
        TabRow(selected = tab, onSelect = { tab = it })
        Spacer(Modifier.height(16.dp))
        when (tab) {
            Tab.Sdk -> SdkSection(report)
            Tab.Libraries -> LibrarySection(report)
            Tab.Lines -> LineSection(report)
        }
    }
}

@Composable
private fun DriftCard(report: BuildReport) {
    val count = report.driftCount
    val color = if (count == 0) Good else Bad
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drift-card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "$count",
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = color,
            )
            Text(
                text = "settings disagree across " +
                    "${report.modules.size} feature modules",
                fontSize = 18.sp,
            )
        }
    }
}

@Composable
private fun TabRow(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tab.entries.forEach { tab ->
            val modifier = Modifier
                .weight(1f)
                .testTag("tab-${tab.name.lowercase()}")
            if (tab == selected) {
                Button(onClick = { onSelect(tab) }, modifier = modifier) {
                    Text(tab.label, fontSize = 15.sp, maxLines = 1)
                }
            } else {
                OutlinedButton(
                    onClick = { onSelect(tab) },
                    modifier = modifier,
                ) {
                    Text(tab.label, fontSize = 15.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SdkSection(report: BuildReport) {
    val usualMin = majority(report.modules.map { it.minSdk })
    val usualCompile = majority(report.modules.map { it.compileSdk })
    SectionTitle("SDK levels per module")
    report.modules.forEach { module ->
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(module.shortName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            ValueLine(
                label = "minSdk",
                value = "${module.minSdk}",
                ok = module.minSdk == usualMin,
            )
            ValueLine(
                label = "compileSdk",
                value = "${module.compileSdk}",
                ok = module.compileSdk == usualCompile,
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    StatusLine(
        ok = !report.minSdkDrifted && !report.compileSdkDrifted,
        okText = "All modules use the same SDK levels",
        badText = "Modules disagree on SDK levels",
    )
}

@Composable
private fun LibrarySection(report: BuildReport) {
    SectionTitle("Declared versions per module")
    report.libraries.forEach { row ->
        val usual = majority(row.declaredByModule.values.toList())
        Column(Modifier.padding(vertical = 8.dp)) {
            Text(
                text = row.library.substringAfter(':'),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
            row.declaredByModule.forEach { (path, version) ->
                ValueLine(
                    label = path.substringAfterLast(':'),
                    value = version,
                    ok = version == usual,
                )
            }
            val resolved = row.resolved ?: "not in APK"
            Text(
                text = "Resolved in this APK: $resolved",
                fontSize = 17.sp,
                fontFamily = FontFamily.Monospace,
                color = Muted,
            )
            StatusLine(
                ok = !row.drifted,
                okText = "One version declared",
                badText = "Modules declare different versions",
            )
        }
    }
}

@Composable
private fun LineSection(report: BuildReport) {
    SectionTitle("Lines of build config")
    report.modules.forEach { module ->
        ValueLine(
            label = "${module.shortName}/build.gradle.kts",
            value = "${module.buildFileLines}",
            ok = true,
        )
    }
    Spacer(Modifier.height(12.dp))
    Text("Shared files", fontSize = 20.sp, fontWeight = FontWeight.Bold)
    if (report.sharedFiles.isEmpty()) {
        Text(Variant.SHARED_EMPTY, fontSize = 17.sp, color = Muted)
    } else {
        report.sharedFiles.forEach { file ->
            ValueLine(
                label = file.path.substringAfterLast('/'),
                value = "${file.lines}",
                ok = true,
            )
        }
    }
    Spacer(Modifier.height(12.dp))
    val perModule = report.modules.firstOrNull()?.buildFileLines ?: 0
    TotalLine("Module build files", report.moduleLines)
    TotalLine("Shared files", report.sharedLines)
    TotalLine("Lines per new module", perModule)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

@Composable
private fun ValueLine(label: String, value: String, ok: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 17.sp, fontFamily = FontFamily.Monospace)
        Text(
            text = value,
            fontSize = 17.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = if (ok) Color.Unspecified else Bad,
        )
    }
}

@Composable
private fun TotalLine(label: String, value: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 19.sp)
        Text("$value", fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatusLine(ok: Boolean, okText: String, badText: String) {
    Text(
        text = if (ok) okText else badText,
        fontSize = 17.sp,
        fontWeight = FontWeight.Bold,
        color = if (ok) Good else Bad,
    )
}

private fun <T> majority(values: List<T>): T? =
    values.groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
