package com.pamage.gunpaperscissors.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MenuButton(text: String, onPress: () -> Unit, enabled: Boolean = true) {
    val fontSize = remember(text) { mutableFloatStateOf(20f) }
    Button(
        onClick = onPress,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(3.dp, DarkGrey),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(50.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (enabled) ActionRed else BackgroundColor),
        enabled = enabled
    ) {
        Text(
            text = text,
            color = DarkGrey,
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
}

@Composable
fun InvitationButton(text: String, onPress: () -> Unit) {
    Button(
        onClick = onPress,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(3.dp, DarkGrey),
        modifier = Modifier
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
        text = "Menu Button",
        {}
    )
}