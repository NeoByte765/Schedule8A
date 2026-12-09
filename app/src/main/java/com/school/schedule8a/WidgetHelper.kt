package com.school.schedule8a

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

object WidgetHelper {
    fun scheduleNextMinuteTick(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ScheduleWidgetReceiver::class.java).apply {
            action = "com.school.schedule8a.ACTION_TICK"
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nextMinute = (System.currentTimeMillis() / 60_000L + 1L) * 60_000L + 200L
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingIntent)
    }

    fun createRingBitmap(progress: Float, ringColor: Int): Bitmap {
        val size = 140
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = 12f
        val pad = stroke / 2f + 4f
        val rect = RectF(pad, pad, size - pad, size - pad)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke
            color = android.graphics.Color.argb(65, 255, 255, 255)
        }
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND
            color = ringColor
        }
        canvas.drawArc(rect, 0f, 360f, false, bgPaint)
        canvas.drawArc(rect, -90f, 360f * progress.coerceIn(0.03f, 1f), false, fgPaint)
        return bmp
    }

    @Composable
    fun NextLessonCard(nextLesson: Lesson?, nextTimeLabel: String) {
        val panelDark = ColorProvider(Color(0xFF131418))
        val badgeBg = ColorProvider(Color(0xFF23252C))
        val textWhite = ColorProvider(Color(0xFFFFFFFF))
        val textMuted = ColorProvider(Color(0xFF9CA3AF))

        Column(
            modifier = GlanceModifier.width(124.dp).fillMaxHeight().background(panelDark).cornerRadius(18.dp).padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("далее", style = TextStyle(color = textMuted, fontSize = 11.sp))
            Spacer(GlanceModifier.height(6.dp))
            if (nextLesson != null) {
                Text(ScheduleRepository.getSubjectEmoji(nextLesson.name), style = TextStyle(fontSize = 24.sp))
                Spacer(GlanceModifier.height(4.dp))
                Text(nextLesson.name, style = TextStyle(color = textWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                Spacer(GlanceModifier.height(3.dp))
                Box(modifier = GlanceModifier.background(badgeBg).cornerRadius(8.dp).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text("КБ. ${nextLesson.room}", style = TextStyle(color = textWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                }
                if (nextTimeLabel.isNotEmpty()) {
                    Spacer(GlanceModifier.height(3.dp))
                    Text(nextTimeLabel, style = TextStyle(color = textMuted, fontSize = 10.sp))
                }
            } else {
                Text("🏠", style = TextStyle(fontSize = 24.sp))
                Spacer(GlanceModifier.height(4.dp))
                Text("Домой!", style = TextStyle(color = textWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}
