package com.lockemup.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockemup.app.data.DefaultTargetApps
import com.lockemup.app.ui.theme.CanvasOffWhite
import com.lockemup.app.ui.theme.ChromeBlack
import com.lockemup.app.ui.theme.InkPrimary
import com.lockemup.app.ui.theme.InkSecondary
import com.lockemup.app.ui.theme.TtInterphases
import com.lockemup.app.util.InstalledAppInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetAppsSheet(
    installedApps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    onTogglePackage: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val allApps = remember(installedApps) {
        val byPkg = linkedMapOf<String, InstalledAppInfo>()
        DefaultTargetApps.FRIENDLY_NAMES.forEach { (pkg, name) ->
            byPkg[pkg] = InstalledAppInfo(pkg, name)
        }
        installedApps.forEach { app ->
            byPkg[app.packageName] = app
        }
        byPkg.values.sortedWith(
            compareByDescending<InstalledAppInfo> { it.packageName in selectedPackages }
                .thenBy { it.label.lowercase() }
        )
    }

    val filtered = remember(allApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allApps
        else allApps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CanvasOffWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pilih Aplikasi Target",
                    fontFamily = TtInterphases,
                    color = InkPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onResetDefaults) {
                    Text(
                        text = "Reset Default",
                        fontFamily = TtInterphases,
                        fontWeight = FontWeight.SemiBold,
                        color = ChromeBlack
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(50),
                placeholder = {
                    Text(
                        text = "Cari aplikasi (TikTok, Instagram...)",
                        fontFamily = TtInterphases,
                        color = InkSecondary
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = InkSecondary) }
            )

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onTogglePackage(app.packageName) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onTogglePackage(app.packageName) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ChromeBlack,
                                checkmarkColor = Color.White
                            )
                        )
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            Text(
                                text = app.label,
                                fontFamily = TtInterphases,
                                color = InkPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = app.packageName,
                                fontFamily = TtInterphases,
                                color = InkSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                    HorizontalDivider(color = Color(0xFFE5E5E2))
                }
            }
        }
    }
}
