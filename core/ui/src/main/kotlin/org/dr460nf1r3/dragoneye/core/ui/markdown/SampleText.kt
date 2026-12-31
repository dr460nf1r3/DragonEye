package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.dr460nf1r3.dragoneye.core.ui.button.SecondButton

private val SAMPLE =
    """
    ## Cause

    The disk of **web-1** is full, so `nginx` cannot write its log. See the [runbook](https://example.org/disk).

    - 14:02 the free space reaches **0 bytes**
      - only `/var` is affected
    - 14:05 the first `5xx` answers

    1. Remove the old logs
    2. Check the rotation

    ```promql
    node_filesystem_avail_bytes{instance="web-1:9100", mountpoint="/var"} / node_filesystem_size_bytes
    ```

    | Instance | Free | State | Answers with an error in the last hour |
    | --- | --- | --- | --- |
    | web-1 | 0 % | **full** | 1,204 |
    | web-2 | 38 % | ok | 3 |

    ![pixel](https://example.org/pixel.png) and <b>HTML</b> stay text.
    """.trimIndent()

@Composable
internal fun SampleText(modifier: Modifier = Modifier) {
    FormattedContent(formattedText(SAMPLE), modifier) { SecondButton("Show query", onClick = {}) }
}
