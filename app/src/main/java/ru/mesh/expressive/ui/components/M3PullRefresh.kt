package ru.mesh.expressive.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Pull-to-refresh для Material3 1.2.x.
 *
 * Держим индикатор всегда в композиции: если добавлять/убирать его по
 * `progress`, контейнер появляется и исчезает рывком — визуально «мигает».
 *
 * Жест и программное обновление разделены флагом [startedProgrammatically]:
 * `startRefresh()` сам меняет `state.isRefreshing`, и без флага это повторно
 * вызывало `onRefresh()` (двойной запрос и мигание данных).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressivePullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val state = rememberPullToRefreshState()
    var startedProgrammatically by remember { mutableStateOf(false) }

    LaunchedEffect(state.isRefreshing) {
        if (state.isRefreshing) {
            if (startedProgrammatically) {
                startedProgrammatically = false
            } else {
                onRefresh()
            }
        }
    }

    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            if (!state.isRefreshing) {
                startedProgrammatically = true
                state.startRefresh()
            }
        } else if (state.isRefreshing) {
            // Быстрый ответ из кэша не должен выглядеть как вспышка:
            // даём индикатору минимум ~250 мс, затем плавно закрываем.
            delay(250)
            state.endRefresh()
        }
    }

    Box(
        modifier = if (enabled) modifier.nestedScroll(state.nestedScrollConnection) else modifier
    ) {
        content()

        PullToRefreshContainer(
            state = state,
            modifier = Modifier.align(Alignment.TopCenter),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}