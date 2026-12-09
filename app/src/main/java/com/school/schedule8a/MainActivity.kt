package com.school.schedule8a

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScheduleApp()
        }
    }
}

@Composable
fun ScheduleApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val monday = remember { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
    val days = remember { (0L..4L).map { monday.plusDays(it) } }
    val dayNames = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница")
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

    LaunchedEffect(Unit) {
        ScheduleWidget().updateAll(context)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF000000)) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Расписание 8А", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    val weekType = if (ScheduleRepository.isNativeLitWeek(today)) "Неделя с Род. лит-рой" else "Неделя с Музыкой"
                    Text(weekType, color = Color(0xFF34D399), fontSize = 13.sp)
                }
                Button(
                    onClick = { scope.launch { ScheduleWidget().updateAll(context) } },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F1F23))
                ) {
                    Text("Обновить виджет", color = Color.White, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(days.indices.toList()) { idx ->
                    val date = days[idx]
                    val isToday = date == today
                    val lessons = ScheduleRepository.getLessonsForDate(date)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isToday) Color(0xFF18181B) else Color(0xFF0E0E10)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isToday) "${dayNames[idx]} (Сегодня)" else dayNames[idx],
                                color = if (isToday) Color(0xFF60A5FA) else Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            lessons.forEach { lesson ->
                                val bell = ScheduleRepository.bells.first { it.number == lesson.number }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${lesson.number}. ${lesson.name}",
                                        color = Color(0xFFE4E4E7),
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "каб. ${lesson.room} • ${bell.start.format(timeFmt)}–${bell.end.format(timeFmt)}",
                                        color = Color(0xFF9E9EA6),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
