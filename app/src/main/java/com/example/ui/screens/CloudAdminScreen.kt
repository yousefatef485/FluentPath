package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.UserProgressRepository
import com.example.ui.theme.AppThemedCard
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudAdminScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val firestore = remember { UserProgressRepository.createConfiguredFirestore(context) }

    var status by remember { mutableStateOf<String?>(null) }

    // Publish Word State
    var wordEn by remember { mutableStateOf("") }
    var wordPhonetic by remember { mutableStateOf("") }
    var wordAr by remember { mutableStateOf("") }
    var wordLevel by remember { mutableStateOf("B1") }
    var wordExample by remember { mutableStateOf("") }

    // Publish Book State
    var bookTitle by remember { mutableStateOf("") }
    var bookArTitle by remember { mutableStateOf("") }
    var bookBodyEn by remember { mutableStateOf("") }

    // Publish Latest Release Config
    var releaseVersionName by remember { mutableStateOf(BuildConfig.VERSION_NAME) }
    var releaseVersionCode by remember { mutableStateOf(BuildConfig.VERSION_CODE.toString()) }
    var releaseDownloadUrl by remember { mutableStateOf("") }
    var releaseNotes by remember { mutableStateOf("") }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("لوحة النشر السحابي المخفية (Admin)", fontWeight = FontWeight.Bold)
                        Text("Firestore Content & OTA Release Publisher", style = MaterialTheme.typography.labelSmall)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            status?.let { msg ->
                item {
                    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                        Text(msg, modifier = Modifier.padding(12.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item {
                AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("1. نشر مفردة جديدة في curriculum_updates", fontWeight = FontWeight.Bold)
                        OutlinedTextField(wordEn, { wordEn = it }, label = { Text("الكلمة الإنجليزية") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(wordPhonetic, { wordPhonetic = it }, label = { Text("النطق الصوتي IPA") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(wordAr, { wordAr = it }, label = { Text("المعنى بالعربية") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(wordLevel, { wordLevel = it }, label = { Text("المستوى (A1..C2)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(wordExample, { wordExample = it }, label = { Text("جملة مثال") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val payload = mapOf(
                                            "kind" to "vocab",
                                            "word" to wordEn.trim(),
                                            "phonetic" to wordPhonetic.trim(),
                                            "arabic" to wordAr.trim(),
                                            "level" to wordLevel.trim().ifBlank { "B1" },
                                            "exampleEn" to wordExample.trim(),
                                            "updatedAtMs" to System.currentTimeMillis()
                                        )
                                        firestore.collection("curriculum_updates").document(UUID.randomUUID().toString().take(12)).set(payload).await()
                                    }.onSuccess {
                                        status = "تم نشر الكلمة \"$wordEn\" إلى السحابة بنجاح!"
                                        wordEn = ""; wordPhonetic = ""; wordAr = ""; wordExample = ""
                                    }.onFailure { status = "فشل النشر: ${it.localizedMessage}" }
                                }
                            },
                            enabled = wordEn.isNotBlank() && wordAr.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("نشر الكلمة للمتعلمين")
                        }
                    }
                }
            }

            item {
                AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("2. نشر كتاب سحابي في cloud_books", fontWeight = FontWeight.Bold)
                        OutlinedTextField(bookTitle, { bookTitle = it }, label = { Text("عنوان الكتاب") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(bookArTitle, { bookArTitle = it }, label = { Text("العنوان العربي") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(bookBodyEn, { bookBodyEn = it }, label = { Text("نص الكتاب الإنجليزي") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val payload = mapOf(
                                            "title" to bookTitle.trim(),
                                            "arabicTitle" to bookArTitle.trim().ifBlank { bookTitle.trim() },
                                            "contentEn" to bookBodyEn.trim(),
                                            "level" to "B1",
                                            "updatedAtMs" to System.currentTimeMillis()
                                        )
                                        firestore.collection("cloud_books").document(UUID.randomUUID().toString().take(12)).set(payload).await()
                                    }.onSuccess {
                                        status = "تم رفع الكتاب السحابي بنجاح!"
                                        bookTitle = ""; bookArTitle = ""; bookBodyEn = ""
                                    }.onFailure { status = "تعذر الرفع: ${it.localizedMessage}" }
                                }
                            },
                            enabled = bookTitle.isNotBlank() && bookBodyEn.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("نشر الكتاب في المكتبة")
                        }
                    }
                }
            }

            item {
                AppThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("3. تحديث إشعار الإصدار app_config/latest_release", fontWeight = FontWeight.Bold)
                        OutlinedTextField(releaseVersionName, { releaseVersionName = it }, label = { Text("Version Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(releaseVersionCode, { releaseVersionCode = it }, label = { Text("Version Code") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(releaseDownloadUrl, { releaseDownloadUrl = it }, label = { Text("APK Direct URL (GitHub Releases)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(releaseNotes, { releaseNotes = it }, label = { Text("ملاحظات التحديث") }, modifier = Modifier.fillMaxWidth())
                        Button(
                            onClick = {
                                scope.launch {
                                    runCatching {
                                        val payload = mapOf(
                                            "versionName" to releaseVersionName.trim(),
                                            "versionCode" to (releaseVersionCode.toLongOrNull() ?: 1L),
                                            "apkUrl" to releaseDownloadUrl.trim(),
                                            "downloadUrl" to releaseDownloadUrl.trim(),
                                            "releaseNotes" to releaseNotes.trim()
                                        )
                                        firestore.collection("app_config").document("latest_release").set(payload).await()
                                    }.onSuccess {
                                        status = "تم تحديث app_config/latest_release بنجاح!"
                                    }.onFailure { status = "فشل تحديث الإصدار: ${it.localizedMessage}" }
                                }
                            },
                            enabled = releaseDownloadUrl.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("حفظ بيانات التحديث التلقائي")
                        }
                    }
                }
            }
        }
    }
}
