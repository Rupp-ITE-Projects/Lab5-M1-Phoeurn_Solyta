package com.example.hooligan

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier

sealed interface NavKey {
    data object Dashboard : NavKey
    data class Detail(val expenseId: String) : NavKey
    data class Form(val expenseId: String? = null) : NavKey // null = Add, non-null = Edit
}


private fun navKeyToString(key: NavKey): String = when (key) {
    is NavKey.Dashboard -> "dashboard"
    is NavKey.Detail -> "detail:${key.expenseId}"
    is NavKey.Form -> if (key.expenseId != null) "form:${key.expenseId}" else "form"
}

private fun stringToNavKey(str: String): NavKey = when {
    str == "dashboard" -> NavKey.Dashboard
    str.startsWith("detail:") -> NavKey.Detail(str.removePrefix("detail:"))
    str.startsWith("form:") -> NavKey.Form(str.removePrefix("form:"))
    str == "form" -> NavKey.Form(null)
    else -> NavKey.Dashboard
}

@Composable
fun rememberNavBackStack(initialKey: NavKey = NavKey.Dashboard): SnapshotStateList<NavKey> {
    return rememberSaveable(
        saver = listSaver(
            save = { list -> list.map { navKeyToString(it) } },
            restore = { restored -> restored.map { stringToNavKey(it) }.toMutableStateList() }
        )
    ) {
        listOf(initialKey).toMutableStateList()
    }
}

@Composable
fun NavDisplay(
    backStack: SnapshotStateList<NavKey>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (NavKey) -> Unit
) {
    // Intercept hardware / gesture back button
    BackHandler(enabled = backStack.size > 1) {
        onBack()
    }

    val currentKey = backStack.lastOrNull() ?: NavKey.Dashboard

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentKey,
            transitionSpec = {
                // Detail screen slides in from right and slides out to right
                if (targetState is NavKey.Detail || (targetState is NavKey.Form && initialState is NavKey.Detail)) {
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> fullWidth },
                        animationSpec = tween(350)
                    ) togetherWith slideOutHorizontally(
                        targetOffsetX = { fullWidth -> -fullWidth / 3 },
                        animationSpec = tween(350)
                    )
                } else if (initialState is NavKey.Detail || initialState is NavKey.Form) {
                    slideInHorizontally(
                        initialOffsetX = { fullWidth -> -fullWidth / 3 },
                        animationSpec = tween(350)
                    ) togetherWith slideOutHorizontally(
                        targetOffsetX = { fullWidth -> fullWidth },
                        animationSpec = tween(350)
                    )
                } else {
                    fadeIn(animationSpec = tween(250)) togetherWith fadeOut(animationSpec = tween(250))
                }
            },
            label = "NavDisplayTransition"
        ) { key ->
            content(key)
        }
    }
}