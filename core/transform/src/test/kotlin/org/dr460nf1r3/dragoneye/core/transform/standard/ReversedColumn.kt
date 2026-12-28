package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.transform.rowsAt

internal fun Column.reversed(): Column = rowsAt(IntArray(size) { size - 1 - it })
