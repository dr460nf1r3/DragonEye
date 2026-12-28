package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class ConsoleOutputTest {
    private val rule = ConsoleOutput(Config.empty)

    @Test
    fun `finds output that goes past the project logger`() {
        rule.assertFinds(
            """fun report() = println("loaded")""",
            """fun report() = print("loaded")""",
            """fun report() = kotlin.io.println("loaded")""",
            """fun report() = System.out.println("loaded")""",
            "val stream = System.err",
            """import android.util.Log; fun report() = Log.d("Table", "loaded")""",
            """fun report() = android.util.Log.d("Table", "loaded")""",
            correction = "Use the project logger",
        )
    }

    @Test
    fun `accepts output to another target`() {
        rule.assertAccepts(
            """fun report(writer: PrintWriter) = writer.println("loaded")""",
            """import com.example.Log; fun report() = Log.d("loaded")""",
            "fun newline() = System.lineSeparator()",
        )
    }
}
