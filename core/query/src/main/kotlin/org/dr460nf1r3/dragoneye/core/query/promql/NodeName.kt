package org.dr460nf1r3.dragoneye.core.query.promql

/** The nodes of the grammar that more than one place needs. */
internal object NodeName {
    const val BRACES: String = "LabelMatchers"
    const val FUNCTION_BODY: String = "FunctionCallBody"
    const val IDENTIFIER: String = "Identifier"
    const val LABEL: String = "LabelName"
    const val MATCHER: String = "UnquotedLabelMatcher"
    const val QUERY: String = "PromQL"
    const val QUOTED_LABEL: String = "QuotedLabelName"
    const val QUOTED_MATCHER: String = "QuotedLabelMatcher"
    const val RANGE: String = "MatrixSelector"
    const val SELECTOR: String = "VectorSelector"
    const val TEXT: String = "StringLiteral"
}
