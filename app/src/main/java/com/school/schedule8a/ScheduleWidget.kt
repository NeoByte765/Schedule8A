package com.school.schedule8a

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScheduleWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.school.schedule8a.ACTION_TICK" ||
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED
        ) {
            scheduleNextMinuteTick(context)
            MainScope().launch { ScheduleWidget().updateAll(context) }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleNextMinuteTick(context)
    }

    companion object {
        fun scheduleNextMinuteTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ScheduleWidgetReceiver::class.java).apply {
                action = "com.school.schedule8a.ACTION_TICK"
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val now = System.currentTimeMillis()
            val nextMinute = (now / 60_000L + 1L) * 60_000L + 200L
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pendingIntent)
        }
    }
}

class ScheduleWidget : GlanceAppWidget() {

    private fun createRingBitmap(progress: Float, ringColor: Int): Bitmap {
        val size = 140
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val stroke = 12f
        val pad = stroke / 2f + 4f
        val rect = RectF(pad, pad, size - pad, size - pad)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = android.graphics.Color.argb(65, 255, 255, 255)
        }
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
            color = ringColor
        }
        canvas.drawArc(rect, 0f, 360f, false, bgPaint)
        canvas.drawArc(rect, -90f, 360f * progress.coerceIn(0.03f, 1f), false, fgPaint)
        return bmp
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        ScheduleWidgetReceiver.scheduleNextMinuteTick(context)
        val now = LocalDateTime.now()
        val status = ScheduleRepository.getCurrentStatus(now)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

        val bgBlack = ColorProvider(Color(0xFF050507))
        val panelDark = ColorProvider(Color(0xFF131418))
        val badgeBg = ColorProvider(Color(0xFF23252C))
        val textWhite = ColorProvider(Color(0xFFFFFFFF))
        val textMuted = ColorProvider(Color(0xFF9CA3AF))
        val accentGreen = ColorProvider(Color(0xFF4ADE80))
        val accentCyan = ColorProvider(Color(0xFF38BDF8))
        val dotDone = ColorProvider(Color(0xFF4ADE80))
        val dotTodo = ColorProvider(Color(0xFF374151))

        provideContent {
            Row(
                modifier = GlanceModifier.fillMaxSize().background(bgBlack).cornerRadius(24.dp).padding(12.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (status) {
                        is ScheduleStatus.InClass -> {
                            Text("СЕЙЧАС УРОК", style = TextStyle(color = textWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            Spacer(GlanceModifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        provider = ImageProvider(createRingBitmap(status.progress, android.graphics.Color.parseColor("#4ADE80"))),
                                        contentDescription = null,
                                        modifier = GlanceModifier.size(48.dp)
                                    )
                                    Text(ScheduleRepository.getSubjectEmoji(status.current.name), style = TextStyle(fontSize = 19.sp))
                                }
                                Spacer(GlanceModifier.width(8.dp))
                                Column {
                                    Text(status.current.name, style = TextStyle(color = textWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                                    Spacer(GlanceModifier.height(3.dp))
                                    Box(modifier = GlanceModifier.background(badgeBg).cornerRadius(8.dp).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                        Text("КБ. ${status.current.room}", style = TextStyle(color = textWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                            Spacer(GlanceModifier.height(6.dp))
                            Text("${status.minutesLeft} мин.", style = TextStyle(color = textWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                            Text("до ${status.bell.end.format(timeFmt)}", style = TextStyle(color = textMuted, fontSize = 11.sp))
                            Spacer(GlanceModifier.height(6.dp))
                            Row(horizontalAlignment = Alignment.Start) {
                                for (i in 0 until status.totalToday) {
                                    Box(modifier = GlanceModifier.size(7.dp).cornerRadius(4.dp).background(if (i <= status.currentIndex) dotDone else dotTodo)) {}
                                    if (i < status.totalToday - 1) Spacer(GlanceModifier.width(4.dp))
                                }
                            }
                        }
                        is ScheduleStatus.Break -> {
                            Text("ПЕРЕМЕНА", style = TextStyle(color = accentCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            Spacer(GlanceModifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(contentAlignment = Alignment.Center) {
                                    Image(
                                        provider = ImageProvider(createRingBitmap(status.progress, android.graphics.Color.parseColor("#38BDF8"))),
                                        contentDescription = null,
                                        modifier = GlanceModifier.size(48.dp)
                                    )
                                    Text("☕", style = TextStyle(fontSize = 19.sp))
                                }
                                Spacer(GlanceModifier.width(8.dp))
                                Column {
                                    Text("Отдых", style = TextStyle(color = textWhite, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                    Text("Звонок в ${status.nextBell.start.format(timeFmt)}", style = TextStyle(color = textMuted, fontSize = 11.sp))
                                }
                            }
                            Spacer(GlanceModifier.height(6.dp))
                            Text("${status.minutesLeft} мин.", style = TextStyle(color = textWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                            Text("Сегодня", style = TextStyle(color = textMuted, fontSize = 11.sp))
                            Spacer(GlanceModifier.height(6.dp))
                            Row {
                                for (i in 0 until status.totalToday) {
                                    Box(modifier = GlanceModifier.size(7.dp).cornerRadius(4.dp).background(if (i < status.passedCount) dotDone else dotTodo)) {}
                                    if (i < status.totalToday - 1) Spacer(GlanceModifier.width(4.dp))
                                }
                            }
                        }
                        is ScheduleStatus.BeforeSchool -> {
                            Text("СКОРО УРОКИ", style = TextStyle(color = accentCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold))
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
}
    }
