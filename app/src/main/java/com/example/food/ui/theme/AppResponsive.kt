package com.example.food.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class AppResponsiveDimensions(
    val touchTarget: Dp,
    val icon: Dp,
    val smallIcon: Dp,
    val screenPadding: Dp,
    val cardPadding: Dp,
    val bottomBarHeight: Dp,
    val activeIconSize: Dp,
    val mealImageSize: Dp
)

object AppResponsive {
    @Composable
    fun dimensions(): AppResponsiveDimensions {
        val width = LocalConfiguration.current.screenWidthDp
        return remember(width) {
            when {
                width < 360 -> AppResponsiveDimensions(
                    touchTarget = 48.dp,
                    icon = 20.dp,
                    smallIcon = 16.dp,
                    screenPadding = 12.dp,
                    cardPadding = 12.dp,
                    bottomBarHeight = 84.dp,
                    activeIconSize = 48.dp,
                    mealImageSize = 52.dp
                )
                width < 400 -> AppResponsiveDimensions(
                    touchTarget = 52.dp,
                    icon = 22.dp,
                    smallIcon = 18.dp,
                    screenPadding = 16.dp,
                    cardPadding = 16.dp,
                    bottomBarHeight = 88.dp,
                    activeIconSize = 52.dp,
                    mealImageSize = 56.dp
                )
                else -> AppResponsiveDimensions(
                    touchTarget = 56.dp,
                    icon = 24.dp,
                    smallIcon = 20.dp,
                    screenPadding = 20.dp,
                    cardPadding = 16.dp,
                    bottomBarHeight = 92.dp,
                    activeIconSize = 56.dp,
                    mealImageSize = 60.dp
                )
            }
        }
    }
}
