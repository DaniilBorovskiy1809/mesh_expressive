package ru.mesh.expressive.ui.components

import android.app.Application
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.mesh.expressive.MeshApplication
import ru.mesh.expressive.feature.cdz.CdzNativeScreen
import ru.mesh.expressive.feature.cdz.CdzSolveViewModel
import ru.mesh.expressive.ui.viewmodel.MeshMainViewModel

/**
 * Полноэкранное нативное окно решения ЦДЗ (порт MESHFOSS `CdzNativeActivity`).
 *
 * Основное действие «Выполнить/Открыть» в карточке теста открывает именно его.
 * Отдельная кнопка «Встроенный браузер» открывает тот же запуск в WebView.
 */
@Composable
fun CdzSolveDialog(viewModel: MeshMainViewModel) {
    val launch by viewModel.activeCdzSolve.collectAsState()
    val current = launch ?: return

    val context = LocalContext.current
    val application = (context.applicationContext as? Application)
        ?: (MeshApplication.appContext as? Application)
        ?: return

    val solveViewModel: CdzSolveViewModel = viewModel(
        key = "cdz-solve-${current.nonce}",
        factory = CdzSolveViewModel.Factory(
            app = application,
            sessionManager = viewModel.sessionManager,
            url = current.url,
        ),
    )

    Dialog(
        onDismissRequest = { viewModel.closeCdzSolve() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            CdzNativeScreen(
                viewModel = solveViewModel,
                onClose = { viewModel.closeCdzSolve() },
                onOpenResult = { url -> viewModel.openCdzResult(url) },
                onOpenInBrowser = {
                    viewModel.closeCdzSolve()
                    viewModel.openTestInAppBrowser(current.url, current.title)
                },
            )
        }
    }
}