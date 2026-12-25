package com.sada.note.ui
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sada.note.theme.Cinema
import com.sada.note.data.Account
import com.sada.note.data.money
import java.time.LocalDate

@Composable
internal fun SalesWeek(sold:List<Account>){
    var today by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit){ while(true){kotlinx.coroutines.delay(60000);today=LocalDate.now()} }
    val days=(6 downTo 0).map { today.minusDays(it.toLong()) }
    val groups=remember(sold,today){sold.groupBy{it.dSold}}
    val values=days.map{groups[it.toString()].orEmpty().sumOf{a->a.price}}
    val peak=values.maxOrNull()?.coerceAtLeast(.01) ?: .01
    val t=Cinema.type
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit){ready=true}
    Spacer(Modifier.height(10.dp))
    Text("Выручка за 7 дней · "+money(values.sum())+" $",style=t.title,color=Color.White)
    Row(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
        days.forEachIndexed { i,day ->
            val h by animateFloatAsState(if(ready) (values[i]/peak).toFloat().coerceIn(0f,1f) else 0f,label="sales")
            Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally){
                Box(Modifier.fillMaxWidth().height(40.dp),contentAlignment=Alignment.BottomCenter){
                    Box(Modifier.fillMaxWidth().height((3+37*h).dp).background(
                        if(values[i]<=0) Color.White.copy(alpha=.24f) else if(i==6) Color(0xFF67F4C7) else Color(0xFF85BFFF),RoundedCornerShape(5.dp)))
                }
                Text(day.dayOfMonth.toString(),style=t.label,color=Color.White)
            }
        }
    }
}
