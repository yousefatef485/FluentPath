package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity as glanceStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import com.example.MainActivity
import com.example.data.AppSettingsStore
import com.example.data.CurriculumData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar

private val EXTRA_TARGET_KEY = ActionParameters.Key<String>("EXTRA_NAV_TARGET")

class FluentPathGlanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val settings = AppSettingsStore(context).getSnapshot()
        val words = CurriculumData.allVocabWords
        val dayIndex = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val word = words[dayIndex % words.size]

        provideContent {
            GlanceWidgetBody(
                wordEn = word.word,
                wordAr = word.arabicMeaning,
                streakDays = settings.guestStreakDays,
                xp = settings.guestXp
            )
        }
    }

    @Composable
    private fun GlanceWidgetBody(
        wordEn: String,
        wordAr: String,
        streakDays: Long,
        xp: Long
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(Color(0xFF0C2D48))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "FluentPath · كلمة اليوم",
                    style = TextStyle(color = ColorProvider(Color(0xFF7DD3FC)), fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = "🔥 $streakDays  ⭐ $xp",
                    style = TextStyle(color = ColorProvider(Color(0xFFFDE047)), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }

            Spacer(GlanceModifier.height(6.dp))

            Text(
                text = wordEn,
                style = TextStyle(color = ColorProvider(Color.White), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                text = wordAr,
                style = TextStyle(color = ColorProvider(Color(0xFFBAE6FD)), fontSize = 14.sp)
            )

            Spacer(GlanceModifier.height(10.dp))

            Row(modifier = GlanceModifier.fillMaxWidth()) {
                Button(
                    text = "📷 الكاميرا",
                    onClick = actionStartActivity<MainActivity>(
                        actionParametersOf(EXTRA_TARGET_KEY to "camera")
                    ),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ColorProvider(Color(0xFF0284C7)),
                        contentColor = ColorProvider(Color.White)
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(GlanceModifier.width(8.dp))
                Button(
                    text = "📖 القارئ",
                    onClick = actionStartActivity<MainActivity>(
                        actionParametersOf(EXTRA_TARGET_KEY to "reader")
                    ),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ColorProvider(Color(0xFF0E7490)),
                        contentColor = ColorProvider(Color.White)
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }
}

class FluentPathGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FluentPathGlanceWidget()
}
