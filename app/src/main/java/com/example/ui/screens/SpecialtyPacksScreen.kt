package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CurriculumSyncManager
import com.example.data.SpecialtyPackDescriptor
import com.example.data.room.FluentPathDatabase
import com.example.ui.theme.AppThemedCard
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecialtyPacksScreen(
    syncManager: CurriculumSyncManager,
    onBack: () -> Unit,
    onPackStatusChanged: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val roomDb = remember { FluentPathDatabase.getInstance(context) }
    val scope = rememberCoroutineScope()

    var catalog by remember { mutableStateOf<List<SpecialtyPackDescriptor>>(emptyList()) }
    var busyPackId by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val installedSources by roomDb.curriculumDao().observeInstalledPackSources()
        .collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(Unit) {
        catalog = syncManager.fetchSpecialtyPackCatalog()
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("حزم التخصصات عند الطلب", fontWeight = FontWeight.Bold)
                        Text(
                            "On-Demand Vocabulary Packs (Firestore → Room)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("specialty_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "حمّل فقط ما تحتاجه دون زيادة حجم التطبيق",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "كل حزمة تُحفظ في قاعدة البيانات المحلية وتُضاف لبطاقات المراجعة المتباعدة (SM-2) ويمكن حذفها في أي وقت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            statusMessage?.let { msg ->
                item {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            items(catalog, key = { it.id }) { pack ->
                val isInstalled = "pack_${pack.id}" in installedSources
                val isBusy = busyPackId == pack.id
                AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pack.titleAr, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text("${pack.titleEn} · ${pack.levelRange}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (isInstalled) {
                                Surface(shape = MaterialTheme.shapes.small, color = SuccessGreenBg) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                                        Text("مثبتة", color = SuccessGreen, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Text(
                            pack.descriptionAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${pack.wordCount} مصطلح · ~${pack.estimatedSizeKb} KB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isInstalled) {
                                OutlinedButton(
                                    onClick = {
                                        if (!isBusy) {
                                            busyPackId = pack.id
                                            scope.launch {
                                                syncManager.deleteSpecialtyPack(pack.id)
                                                    .onSuccess {
                                                        statusMessage = "تم حذف حزمة ${pack.titleAr} بنجاح."
                                                        onPackStatusChanged(statusMessage!!)
                                                    }
                                                busyPackId = null
                                            }
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.height(44.dp).testTag("delete_pack_${pack.id}")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text("حذف الحزمة")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        if (!isBusy) {
                                            busyPackId = pack.id
                                            scope.launch {
                                                syncManager.downloadSpecialtyPack(pack.id)
                                                    .onSuccess { count ->
                                                        statusMessage = "تم تحميل ${pack.titleAr} ($count مصطلح) وإضافتها لجدول المراجعة."
                                                        onPackStatusChanged(statusMessage!!)
                                                    }
                                                    .onFailure {
                                                        statusMessage = "تعذر التحميل: ${it.localizedMessage}"
                                                    }
                                                busyPackId = null
                                            }
                                        }
                                    },
                                    enabled = !isBusy,
                                    modifier = Modifier.height(44.dp).testTag("download_pack_${pack.id}")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                    } else {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("تحميل الحزمة")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
