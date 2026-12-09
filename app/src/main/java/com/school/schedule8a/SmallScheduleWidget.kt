package com.school.schedule8a

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class SmallScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallScheduleWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.school.schedule8a.ACTION_TICK" ||
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED
        ) {
            WidgetHelper.scheduleNextMinuteTick(context)
            MainScope().launch { SmallScheduleWidget().updateAll(context) }
        }
    }
}

class SmallScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        WidgetHelper.scheduleNextMinuteTick(context)
        val status = ScheduleRepository.getCurrentStatus(LocalDateTime.now())
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

        val bgBlack = ColorProvider(Color(0xFF050507))
        val badgeBg = ColorProvider(Color(0xFF23252C))
        val textWhite = ColorProvider(Color(0xFFFFFFFF))
        val textMuted = ColorProvider(Color(0xFF9CA3AF))
        val accentGreen = ColorProvider(Color(0xFF4ADE80))
        val accentCyan = ColorProvider(Color(0xFF38BDF8))
        val dotDone = ColorProvider(Color(0xFF4ADE80))
        val dotTodo = ColorProvider(Color(0xFF374151))

        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize().background(bgBlack).cornerRadius(24.dp).padding(12.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    is ScheduleStatus.InClass -> {
                        Text("СЕЙЧАС УРОК", style = TextStyle(color = textWhite, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    provider = ImageProvider(WidgetHelper.createRingBitmap(status.progress, android.graphics.Color.parseColor("#4ADE80"))),
                                    contentDescription = null, modifier = GlanceModifier.size(40.dp)
                                )
                                Text(ScheduleRepository.getSubjectEmoji(status.current.name), style = TextStyle(fontSize = 16.sp))
                            }
                            Spacer(GlanceModifier.width(7.dp))
                            Column {
                                Text(status.current.name, style = TextStyle(color = textWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                                Spacer(GlanceModifier.height(2.dp))
                                Box(modifier = GlanceModifier.background(badgeBg).cornerRadius(6.dp).padding(horizontal = 5.dp, vertical = 1.dp)) {
                                    Text("КБ. ${status.current.room}", style = TextStyle(color = textWhite, fontSize = 9.sp, fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                        Spacer(GlanceModifier.height(5.dp))
                        Text("${status.minutesLeft} мин.", style = TextStyle(color = textWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                        val nextStr = status.next?.let { "далее: ${it.name} (${it.room})" } ?: "последний урок"
                        Text(nextStr, style = TextStyle(color = textMuted, fontSize = 10.sp), maxLines = 1)
                        Spacer(GlanceModifier.height(5.dp))
                        Row {
                            for (i in 0 until status.totalToday) {
                                Box(modifier = GlanceModifier.size(6.dp).cornerRadius(3.dp).background(if (i <= status.currentIndex) dotDone else dotTodo)) {}
                                if (i < status.totalToday - 1) Spacer(GlanceModifier.width(3.dp))
                            }
                        }
                    }
                    is ScheduleStatus.Break -> {
                        Text("ПЕРЕМЕНА", style = TextStyle(color = accentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.height(5.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    provider = ImageProvider(WidgetHelper.createRingBitmap(status.progress, android.graphics.Color.parseColor("#38BDF8"))),
                                    contentDescription = null, modifier = GlanceModifier.size(40.dp)
                                )
                                Text("☕", style = TextStyle(fontSize = 16.sp))
                            }
                            Spacer(GlanceModifier.width(7.dp))
                            Column {
                                Text(status.next.name, style = TextStyle(color = textWhite, fontSize = 13.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                                Text("КБ. ${status.next.room} • ${status.nextBell.start.format(timeFmt)}", style = TextStyle(color = textMuted, fontSize = 10.sp))
                            }
                        }
                        Spacer(GlanceModifier.height(5.dp))
                        Text("${status.minutesLeft} мин.", style = TextStyle(color = textWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.height(5.dp))
                        Row {
                            for (i in 0 until status.totalToday) {
                                Box(modifier = GlanceModifier.size(6.dp).cornerRadius(3.dp).background(if (i < status.passedCount) dotDone else dotTodo)) {}
                                if (i < status.totalToday - 1) Spacer(GlanceModifier.width(3.dp))
                            }
                        }
                    }
                    is ScheduleStatus.BeforeSchool -> {
                        Text("СКОРО УРОКИ", style = TextStyle(color = accentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.height(6.dp))
                        Text("Через ${status.minutesUntil} мин.", style = TextStyle(color = textWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold))
                        Text("1-й: ${status.next.name} (${status.next.room})", style = TextStyle(color = textMuted, fontSize = 11.sp), maxLines = 1)
                    }
                    is ScheduleStatus.AfterSchool -> {
                        Text("УРОКИ ВСЁ", style = TextStyle(color = accentGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                        Spacer(GlanceModifier.height(6.dp))
                        Text("Свободен", style = TextStyle(color = textWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold))
                        val tmr = status.tomorrowFirst?.let { "${status.tomorrowLabel}: ${it.name} (${it.room})" } ?: "Отдыхай!"
                        Text(tmr, style = TextStyle(color = textMuted, fontSize = 10.sp), maxLines = 1)
                    }
                }
            }
        }
    }
}
