package ru.mesh.expressive.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Полноэкранные экраны внутри основного окна, а не отдельные Dialog.
 *
 * Такой оверлей должен перехватывать касания фона, иначе тап по пустому
 * месту может уйти в док или экран под ним. Дочерние элементы получают
 * события раньше: в Main-проходе они обрабатываются снизу вверх.
 */
fun Modifier.blockOverlayInput(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent().changes.forEach { it.consume() }
        }
    }
}