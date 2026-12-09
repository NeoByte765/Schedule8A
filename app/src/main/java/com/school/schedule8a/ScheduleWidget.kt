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

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScheduleWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == "com.school.schedule8a.ACTION_TICK" ||
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_TIME_CHANGED
        ) {
            WidgetHelper.scheduleNextMinuteTick(context)
            MainScope().launch { ScheduleWidget().updateAll(context) }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetHelper.scheduleNextMinuteTick(context)
    }
}

class ScheduleWidget : GlanceAppWidget() {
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
                                        provider = ImageProvider(WidgetHelper.createRingBitmap(status.progress, android.graphics.Color.parseColor("#4ADE80"))),
                                        contentDescription = null, modifier = GlanceModifier.size(48.dp)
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
                            Row {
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
                                        provider = ImageProvider(WidgetHelper.createRingBitmap(status.progress, android.graphics.Color.parseColor("#38BDF8"))),
                                        contentDescription = null, modifier = GlanceModifier.size(48.dp)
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
                            Spacer(GlanceModifier.height(8.dp))
                            Text("Через ${status.minutesUntil} мин.", style = TextStyle(color = textWhite, fontSize = 19.sp, fontWeight = FontWeight.Bold))
                            Text("Начало в ${status.nextBell.start.format(timeFmt)}", style = TextStyle(color = textMuted, fontSize = 11.sp))
                            Spacer(GlanceModifier.height(8.dp))
                            Row {
                                repeat(status.totalToday) { idx ->
                                    Box(modifier = GlanceModifier.size(7.dp).cornerRadius(4.dp).background(dotTodo)) {}
                                    if (idx < status.totalToday - 1) Spacer(GlanceModifier.width(4.dp))
                                }
                            }
                        }
                        is ScheduleStatus.AfterSchool -> {
                            Text("УРОКИ ВСЁ", style = TextStyle(color = accentGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            Spacer(GlanceModifier.height(8.dp))
                            Text("Свободен", style = TextStyle(color = textWhite, fontSize = 20.sp, fontWeight = FontWeight.Bold))
                            Text("Отдыхай до завтра", style = TextStyle(color = textMuted, fontSize = 11.sp))
                        }
                    }
                }
                when (status) {
                    is ScheduleStatus.InClass -> WidgetHelper.NextLessonCard(status.next, status.nextBell?.start?.format(timeFmt) ?: "")
                    is ScheduleStatus.Break -> WidgetHelper.NextLessonCard(status.next, status.nextBell.start.format(timeFmt))
                    is ScheduleStatus.BeforeSchool -> WidgetHelper.NextLessonCard(status.next, status.nextBell.start.format(timeFmt))
                    is ScheduleStatus.AfterSchool -> WidgetHelper.NextLessonCard(status.tomorrowFirst, status.tomorrowLabel)
                }
            }
        }
    }
}
