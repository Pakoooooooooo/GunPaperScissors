package com.pamage.gunpaperscissors.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MenuButton(
    text: String,
    onPress: () -> Unit,
    enabled: Boolean = true,
    notifications: Int = 0,
    textColor: Color = DarkGrey
) {
    val fontSize = remember(text) { mutableFloatStateOf(20f) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(50.dp)
    ) {
        Button(
            onClick = onPress,
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(3.dp, DarkGrey),
            modifier = Modifier.fillMaxSize(),
            colors = ButtonDefaults.buttonColors(containerColor = if (enabled) ActionRed else BackgroundColor),
            enabled = enabled
        ) {
            Text(
                text = text,
                color = textColor,
                fontSize = fontSize.floatValue.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalDisplayFont.current,
                maxLines = 1,
                softWrap = false,
                onTextLayout = { result ->
                    if (result.didOverflowWidth && fontSize.floatValue > 8f) {
                        fontSize.floatValue = (fontSize.floatValue - 0.5f).coerceAtLeast(8f)
                    }
                }
            )
        }
        if (notifications > 0) {
            val badgeFontSize = remember(notifications) { mutableFloatStateOf(14f) }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-12).dp)
                    .size(34.dp)
                    .background(BackgroundColor, CircleShape)
                    .padding(3.dp)
                    .background(ActionGreen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = notifications.toString(),
                    color = Color.White,
                    fontSize = badgeFontSize.floatValue.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { result ->
                        if (result.didOverflowWidth && badgeFontSize.floatValue > 4f) {
                            badgeFontSize.floatValue = (badgeFontSize.floatValue - 0.5f).coerceAtLeast(4f)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun InvitationButton(
    modifier: Modifier = Modifier,
    text: String,
    onPress: () -> Unit
) {
    Button(
        onClick = onPress,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(3.dp, DarkGrey),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = ActionGreen),
        enabled = true
    ) {
        Text(
            text,
            color = DarkGrey,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Preview
@Composable
fun MenuButtonEnabledPreview(){
    MenuButton(
        text = "Menu Button",
        {},
        true
    )
}

@Preview
@Composable
fun MenuButtonEnabledNotifPreview(){
    MenuButton(
        text = "Menu Button",
        {},
        true,
        notifications = 3
    )
}

@Preview
@Composable
fun MenuButtonEnabledNotif2Preview(){
    MenuButton(
        text = "Menu Button",
        {},
        true,
        notifications = 200
    )
}

@Preview
@Composable
fun MenuButtonDisabledPreview(){
    MenuButton(
        text = "Menu Button",
        {},
        false
    )
}

@Preview
@Composable
fun InvitationButtonPreview(){
    InvitationButton(
        modifier = Modifier,
        text = "Menu Button",
        {}
    )
}