package com.belonozhko.notetakingapp.presentation.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import notetakingapp.shared.generated.resources.Res
import com.belonozhko.notetakingapp.presentation.theme.IconInactive
import notetakingapp.shared.generated.resources.img_onboard_1
import notetakingapp.shared.generated.resources.img_onboard_2
import notetakingapp.shared.generated.resources.img_onboard_3
import notetakingapp.shared.generated.resources.img_onboard_4
import notetakingapp.shared.generated.resources.onboarding_start
import notetakingapp.shared.generated.resources.onboarding_page1_title
import notetakingapp.shared.generated.resources.onboarding_page2_title
import notetakingapp.shared.generated.resources.onboarding_page3_title
import notetakingapp.shared.generated.resources.onboarding_page4_title
import notetakingapp.shared.generated.resources.onboarding_page_indicator
import notetakingapp.shared.generated.resources.onboarding_welcome_inno
import notetakingapp.shared.generated.resources.onboarding_welcome_notes
import notetakingapp.shared.generated.resources.onboarding_welcome_text
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource


@Composable
fun OnboardingScreen(
    onContinueClicked: () -> Unit
) {
    val pages = listOf(
        OnboardingPage(
            title = stringResource(Res.string.onboarding_page1_title),
            imageRes = Res.drawable.img_onboard_1
        ),
        OnboardingPage(
            title = stringResource(Res.string.onboarding_page2_title),
            imageRes = Res.drawable.img_onboard_2
        ),
        OnboardingPage(
            title = stringResource(Res.string.onboarding_page3_title),
            imageRes = Res.drawable.img_onboard_3
        ),
        OnboardingPage(
            title = stringResource(Res.string.onboarding_page4_title),
            imageRes = Res.drawable.img_onboard_4
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(top = 88.dp, bottom = 48.dp, start = 24.dp, end = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            text = buildAnnotatedString {
                append(stringResource(Res.string.onboarding_welcome_text))
                withStyle(style = SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                    append(stringResource(Res.string.onboarding_welcome_inno))
                }
                append(stringResource(Res.string.onboarding_welcome_notes))
            },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp,
            color = MaterialTheme.colorScheme.onBackground
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { position ->
            // Картинка и подпись — одна группа по центру: раньше подпись прижималась к точкам,
            // а между ней и картинкой оставалась пустота на полэкрана.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Image(
                    painter = painterResource(pages[position].imageRes),
                    // Картинка декоративная: подпись под ней читается отдельно.
                    contentDescription = null,
                    // На низких экранах и с крупным шрифтом картинка сжимается, а подпись не обрезается.
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .sizeIn(maxWidth = 220.dp, maxHeight = 220.dp)
                        .aspectRatio(1f)
                )

                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    text = pages[position].title,
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                    // Ровные строки без «висящего» последнего слова.
                    style = TextStyle(lineBreak = LineBreak.Heading)
                )
            }
        }

        PageIndicator(pageCount = pages.size, currentPage = pagerState.currentPage)

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onContinueClicked,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = stringResource(Res.string.onboarding_start),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Индикатор страниц: активная — вытянутая фиолетовая, остальные — точки.
 * Страницы листаются свайпом, поэтому точки не кликабельные: цель касания 12dp была бы слишком мелкой.
 */
@Composable
private fun PageIndicator(pageCount: Int, currentPage: Int) {
    val description = stringResource(Res.string.onboarding_page_indicator, currentPage + 1, pageCount)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clearAndSetSemantics { contentDescription = description }
    ) {
        repeat(pageCount) { index ->
            val isActive = index == currentPage
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(if (isActive) 24.dp else 8.dp)
                    .clip(CircleShape)
                    .background(if (isActive) MaterialTheme.colorScheme.primary else IconInactive.copy(alpha = 0.5f))
            )
        }
    }
}
