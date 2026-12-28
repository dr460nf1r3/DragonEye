package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.Serializable

@Serializable
internal data class RegressionOptions(
    val modelType: String = "linear",
    val degree: Int = 2,
    val xFieldName: String? = null,
    val yFieldName: String? = null,
    val predictionCount: Int = 100,
)
