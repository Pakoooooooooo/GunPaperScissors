package com.pamage.gunpaperscissors.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import com.pamage.gunpaperscissors.ui.PlayerPP
import com.pamage.gunpaperscissors.ui.theme.BackgroundColor
import com.pamage.gunpaperscissors.ui.theme.LocalDisplayFont
import com.pamage.gunpaperscissors.ui.theme.ActionRed
import com.pamage.gunpaperscissors.ui.theme.MenuButton
import com.pamage.gunpaperscissors.ui.theme.ShiFuMiPlusTheme
import com.pamage.gunpaperscissors.AppLanguage
import com.pamage.gunpaperscissors.R
import com.pamage.gunpaperscissors.domain.normalizedClothesIndex
import com.pamage.gunpaperscissors.domain.randomClothesIndex

@Composable
fun NameScreen(
    initial: String = "",
    initialBackgroundIndex: Int? = null,
    initialSkinIndex: Int? = null,
    initialClothesIndex: Int? = null,
    selectedLanguage: String = AppLanguage.DEFAULT_LANGUAGE,
    onLanguageSelected: (String) -> Unit = {},
    onConfirm: (String, Int, Int, Int) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(initial) }
    var backgroundIndex by rememberSaveable {
        mutableIntStateOf(initialBackgroundIndex ?: (0..6).random())
    }
    var skinIndex by rememberSaveable {
        mutableIntStateOf(initialSkinIndex ?: (0..6).random())
    }
    var clothesIndex by rememberSaveable {
        mutableIntStateOf(
            initialClothesIndex?.let { normalizedClothesIndex(backgroundIndex, it) }
                ?: randomClothesIndex(backgroundIndex)
        )
    }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .background(BackgroundColor)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(30.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            Row (
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                PlayerPP(
                    Modifier.size(150.dp),
                    backgroundIndex = backgroundIndex,
                    skinIndex = skinIndex,
                    clothesIndex = clothesIndex
                )
            }
            Spacer(modifier = Modifier.height(50.dp))
            Text(
                stringResource(R.string.choose_your_name),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalDisplayFont.current,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(5.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 20) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.secondary
                    )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.language),
                        modifier = Modifier.padding(end = 8.dp),
                        fontFamily = LocalDisplayFont.current,
                        color = ActionRed
                    )
                    OutlinedButton(
                        onClick = { languageMenuExpanded = true },
                        border = BorderStroke(1.dp, ActionRed),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ActionRed)
                    ) {
                        Text(
                            text = AppLanguage.supportedLanguages.firstOrNull { it.tag == selectedLanguage }?.nativeName
                                ?: AppLanguage.supportedLanguages.first().nativeName,
                            color = ActionRed
                        )
                    }
                }
                DropdownMenu(
                    expanded = languageMenuExpanded,
                    onDismissRequest = { languageMenuExpanded = false },
                    modifier = Modifier.height(320.dp)
                ) {
                    AppLanguage.supportedLanguages.forEach { language ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = language.nativeName,
                                    color = ActionRed
                                )
                            },
                            onClick = {
                                languageMenuExpanded = false
                                if (language.tag != selectedLanguage) onLanguageSelected(language.tag)
                            }
                        )
                    }
                }
            }
            MenuButton(
                stringResource(R.string.confirm),
                {
                    if (name.isNotBlank()) {
                        onConfirm(name.trim(), backgroundIndex, skinIndex, clothesIndex)
                    }
                },
                name.isNotBlank()
            )
            Spacer(modifier = Modifier.height(120.dp))
        }
    }
}

@Preview
@Composable
fun NameScreenPreview(){
    ShiFuMiPlusTheme(darkTheme = false, dynamicColor = false) {
        NameScreen(
            "Jeanne-Alexandra"
        ) { _, _, _, _ -> }
    }
}