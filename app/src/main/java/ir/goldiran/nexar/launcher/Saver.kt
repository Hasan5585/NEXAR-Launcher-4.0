@file:OptIn(ExperimentalTvMaterial3Api::class)

package ir.goldiran.nexar.launcher

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text

/** Dim, slowly drifting clock (prevents screen burn-in). Any key dismisses it. */
@Composable
fun ScreenSaver(time: String, date: String, line: String) {
    val t = rememberInfiniteTransition(label = "saver")
    val dx by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(40_000, easing = LinearEasing), RepeatMode.Reverse), label = "dx")
    val dy by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(27_000, easing = LinearEasing), RepeatMode.Reverse), label = "dy")
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Column(Modifier.offset(x = (dx * 160).dp, y = (dy * 70).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(time, color = Color(0xFFD9D2C0), fontSize = 110.sp)
            Text(date, color = Color(0xFF8D8A99), fontSize = 22.sp)
            if (line.isNotEmpty()) Text(line, color = Color(0xFF6F6C7A), fontSize = 16.sp)
        }
    }
}
