package ru.mesh.expressive.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Полноэкранные экраны внутри основного окна, а не отдельные Dialog.
 *
 * Такой оверлей должен перехватывать касания фона, иначе тап по пустому
 * месту может уйти в док или экран под ним.
 *
 * Важно: вешать модификатор нужно на **отдельный слой позади контента**, а не
 * на общий `Surface`-предок. Предок с перехватом события ломает прокрутку
 * вложенных списков/колонок; слой-сосед этого не делает и всё равно ловит
 * касания там, где контент не кликабелен.
 */
fun Modifier.blockOverlayInput(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent().changes.forEach { it.consume() }
        }
    }
}