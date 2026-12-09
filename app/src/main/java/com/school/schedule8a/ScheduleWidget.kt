package com.school.schedule8a

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class ScheduleWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScheduleWidget()
}

class ScheduleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = LocalDateTime.now()
        val status = ScheduleRepository.getCurrentStatus(now)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

        val bgBlack = ColorProvider(Color(0xFF000000))
        val cardDark = ColorProvider(Color(0xFF141416))
        val textWhite = ColorProvider(Color(0xFFFFFFFF))
        val textGray = ColorProvider(Color(0xFF9E9EA6))
        val accentGreen = ColorProvider(Color(0xFF34D399))
        val accentBlue = ColorProvider(Color(0xFF60A5FA))

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(bgBlack)
                    .cornerRadius(20.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (status) {
                    is ScheduleStatus.InClass -> {
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "СЕЙЧАС • ${status.bell.start.format(timeFmt)}–${status.bell.end.format(timeFmt)}",
                                style = TextStyle(color = accentGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(GlanceModifier.defaultWeight())
                            Text(
                                text = "осталось ${status.minutesLeft} мин",
                                style = TextStyle(color = textGray, fontSize = 11.sp)
                            )
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = "${status.current.number}. ${status.current.name} (каб. ${status.current.room})",
                            style = TextStyle(color = textWhite, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(GlanceModifier.height(8.dp))
                        Box(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(cardDark)
                                .cornerRadius(12.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            val nextText = if (status.next != null && status.nextBell != null) {
                                "Дальше: ${status.next.name} (каб. ${status.next.room}) в ${status.nextBell.start.format(timeFmt)}"
                            } else {
                                "Это последний урок на сегодня!"
                            }
                            Text(text = nextText, style = TextStyle(color = textGray, fontSize = 12.sp))
                        }
                    }

                    is ScheduleStatus.Break -> {
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            Text(
                                text = "ПЕРЕМЕНА",
                                style = TextStyle(color = accentBlue, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(GlanceModifier.defaultWeight())
                            Text(
                                text = "до звонка ${status.minutesLeft} мин",
                                style = TextStyle(color = textGray, fontSize = 12.sp)
                            )
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        Text(
                            text = "Следующий: ${status.next.number}. ${status.next.name} (каб. ${status.next.room})",
                            style = TextStyle(color = textWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Начало в ${status.nextBell.start.format(timeFmt)}",
                            style = TextStyle(color = textGray, fontSize = 12.sp)
                        )
                    }

                    is ScheduleStatus.BeforeSchool -> {
                        Text(
                            text = "ДО НАЧАЛА УРОКОВ • ${status.minutesUntil} мин",
                            style = TextStyle(color = accentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(GlanceModifier.height(6.dp))
                        Text(
                            text = "1-й урок: ${status.next.name} (каб. ${status.next.room})",
                            style = TextStyle(color = textWhite, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Начало в ${status.nextBell.start.format(timeFmt)}",
                            style = TextStyle(color = textGray, fontSize = 12.sp)
                        )
                    }

                    is ScheduleStatus.AfterSchool -> {
                        Text(
                            text = "УРОКИ ОКОНЧЕНЫ",
                            style = TextStyle(color = textGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                        Spacer(GlanceModifier.height(6.dp))
                        val nextInfo = status.tomorrowFirst?.let {
                            "${status.tomorrowLabel} 1-й урок: ${it.name} (каб. ${it.room})"
                        } ?: "Отдыхай!"
                        Text(
                            text = nextInfo,
                            style = TextStyle(color = textWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
