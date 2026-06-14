package com.belonozhko.notetakingapp.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 1. Модель данных для слайда
data class OnboardingPage(
    val title: String,
    val description: String,
    val imageRes: String // Пока используем String, позже заменим на ресурсы KMP
)

@Composable
fun OnboardingScreen(
    onGoogleSignInClick: () -> Unit
) {
    // 2. Подготовка данных (здесь будут твои 4 слайда)
    val pages = listOf(
        OnboardingPage("Сохраняй и делись заметками", "Описание первого слайда...", "image1"),
        OnboardingPage("Второй слайд", "Описание второго...", "image2"),
        OnboardingPage("Третий слайд", "Описание третьего...", "image3"),
        OnboardingPage("Четвертый слайд", "Описание четвертого...", "image4")
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // 3. Красивый двухцветный заголовок
        Text(
            text = buildAnnotatedString {
                append("Добро пожаловать\nв ")
                withStyle(style = SpanStyle(color = Color(0xFF6750A4))) { // Фиолетовый цвет "Inno"
                    append("Inno")
                }
                withStyle(style = SpanStyle(color = Color.Black)) {
                    append("Notes!")
                }
            },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp
        )

        Spacer(modifier = Modifier.weight(1f))

        // 4. Сам слайдер
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { position ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Здесь будет картинка. Пока просто заглушка-квадрат.
                Box(
                    modifier = Modifier
                        .size(200.dp)
                        .background(Color.LightGray, RoundedCornerShape(16.dp))
                )

                Spacer(modifier = Modifier.height(48.dp))

                Text(
                    text = pages[position].title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 5. Индикаторы страниц (точки)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(pages.size) { iteration ->
                val color = if (pagerState.currentPage == iteration) Color(0xFF6750A4) else Color.LightGray
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(color)
                        .size(8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 6. Главная кнопка
        Button(
            onClick = { onGoogleSignInClick() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B61FF)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Продолжить через Google",
                fontSize = 16.sp,
                color = Color.White
            )
        }
    }
}