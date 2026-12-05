package ru.mesh.expressive.ui.viewmodel

import ru.mesh.expressive.data.repository.CdzAttemptInfoView
import ru.mesh.expressive.data.repository.CdzResultTaskView

data class CdzResultUiState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val title: String = "Результат ЦДЗ",
    val url: String? = null,
    val info: CdzAttemptInfoView? = null,
    val tasks: List<CdzResultTaskView> = emptyList(),
    val error: String? = null
)
