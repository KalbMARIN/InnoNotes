package com.belonozhko.notetakingapp.presentation.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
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
    val coroutineScope = rememberCoroutineScope()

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
                withStyle(style = SpanStyle(color = Color.Black)) {
                    append(stringResource(Res.string.onboarding_welcome_notes))
                }
            },
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp
        )

        Spacer(modifier = Modifier.height(16.dp))


        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { position ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {

                Image(
                    painter = painterResource(pages[position].imageRes),
                    contentDescription = pages[position].title,
                    modifier = Modifier.size(220.dp)
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    modifier = Modifier.padding(horizontal = 48.dp),
                    text = pages[position].title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))


        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(pages.size) { iteration ->
                val color = if (pagerState.currentPage == iteration) MaterialTheme.colorScheme.primary else IconInactive
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color)
                        .clickable {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(iteration)
                            }
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))


        Button(
            onClick = onContinueClicked,
            modifier = Modifier
                .width(266.dp)
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                text = stringResource(Res.string.onboarding_start),
                fontSize = 16.sp,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}