package org.dr460nf1r3.dragoneye.core.query.promql

// The tables that the generator of Lezer made from the grammar of Prometheus. To update them, copy the values of
// `src/parser.js` in the npm package of the new version, and run `PromqlTreeTest` with trees of that version.

/** Ported from `src/parser.js` of `@prometheus-io/lezer-promql` 0.313.3 (Apache-2.0). */
internal object PromqlTables {
    /** The ID of a node is its place in this list. The first one is an error. */
    const val NODE_NAMES: String =
        "⚠ Bool Ignoring On GroupLeft GroupRight Offset Atan2 Avg Bottomk Count CountValues Group Max Min " +
            "Quantile LimitK LimitRatio Stddev Stdvar Sum Topk By Without And Or Unless StartFn EndFn AtStart AtEnd " +
            "Smoothed Anchored Fill FillLeft FillRight LineComment PromQL AggregateExpr AggregateOp " +
            "AggregateModifier GroupingLabels LabelName QuotedLabelName StringLiteral FunctionCallBody BinaryExpr " +
            "Pow BoolModifier MatchingModifierClause FillModifier FillClause NumberDurationLiteral FillLeftClause " +
            "FillRightClause Mul Div Mod Add Sub Eql Gte Gtr TrimUpper TrimLower Lte Lss Neq FunctionCall " +
            "FunctionIdentifier AbsentOverTime Identifier Absent Abs Acos Acosh Asin Asinh Atan Atanh AvgOverTime " +
            "Ceil Changes Clamp ClampMax ClampMin Cos Cosh CountOverTime DaysInMonth DayOfMonth DayOfWeek DayOfYear " +
            "Deg Delta Deriv Exp FirstOverTime Floor HistogramCount HistogramFraction HistogramQuantile " +
            "HistogramQuantiles HistogramStdDev HistogramStdVar HistogramSum HistogramAvg DoubleExponentialSmoothing " +
            "Hour Idelta Increase Info Irate LabelReplace LabelJoin LastOverTime Ln Log10 Log2 MadOverTime " +
            "MaxOverTime MinOverTime TsOfFirstOverTime TsOfMaxOverTime TsOfMinOverTime TsOfLastOverTime Minute Month " +
            "Pi PredictLinear PresentOverTime QuantileOverTime Rad Rate Resets Round Scalar Sgn Sin Sinh Sort " +
            "SortDesc SortByLabel SortByLabelDesc Range Step Sqrt StddevOverTime StdvarOverTime SumOverTime Tan Tanh " +
            "Timestamp Time Vector Year MatrixSelector NumberDurationLiteralInDurationContext OffsetExpr " +
            "AnchoredExpr SmoothedExpr ParenExpr SubqueryExpr UnaryExpr UnaryOp VectorSelector LabelMatchers " +
            "UnquotedLabelMatcher MatchOp EqlSingle EqlRegex NeqRegex QuotedLabelMatcher StepInvariantExpr At " +
            "AtModifierPreprocessors MetricName"

    /** The functions, in the order of their tokens. */
    const val FUNCTIONS: String =
        "absent_over_time absent abs acos acosh asin asinh atan atanh avg_over_time ceil changes clamp clamp_max " +
            "clamp_min cos cosh count_over_time days_in_month day_of_month day_of_week day_of_year deg delta deriv " +
            "exp first_over_time floor histogram_count histogram_fraction histogram_quantile histogram_quantiles " +
            "histogram_stddev histogram_stdvar histogram_sum histogram_avg double_exponential_smoothing hour idelta " +
            "increase info irate label_replace label_join last_over_time ln log10 log2 mad_over_time max_over_time " +
            "min_over_time ts_of_first_over_time ts_of_max_over_time ts_of_min_over_time ts_of_last_over_time minute " +
            "month pi predict_linear present_over_time quantile_over_time rad rate resets round scalar sgn sin sinh " +
            "sort sort_desc sort_by_label sort_by_label_desc range step sqrt stddev_over_time stdvar_over_time " +
            "sum_over_time tan tanh timestamp time vector year"

    const val STATES: String =
        "=WOYQPOOO(dQPOOOOQO'#DT'#DTO(iQPO'#DSOOQO'#Db'#DbO(tQPO'#FvQ0XQQOOOOQO'#Ds'#DsO(oQPO'#DrOYQPO'#FsOYQPO'#" +
            "FuO1rQSO'#FxO1}QQO'#FwOOQO'#Fw'#FwOOQO'#G]'#G]OOQO'#Dt'#DtOOQO'#Dv'#DvOOQO'#Dw'#DwOOQO'#Dx'#DxOOQO'#Dy'#" +
            "DyOOQO'#Dz'#DzOOQO'#D{'#D{OOQO'#D|'#D|OOQO'#D}'#D}OOQO'#EO'#EOOOQO'#EP'#EPOOQO'#EQ'#EQOOQO'#ER'#EROOQO'#" +
            "ES'#ESOOQO'#ET'#ETOOQO'#EU'#EUOOQO'#EV'#EVOOQO'#EW'#EWOOQO'#EX'#EXOOQO'#EY'#EYOOQO'#EZ'#EZOOQO'#E['#E[OO" +
            "QO'#E]'#E]OOQO'#E^'#E^OOQO'#E_'#E_OOQO'#E`'#E`OOQO'#Ea'#EaOOQO'#Eb'#EbOOQO'#Ec'#EcOOQO'#Ed'#EdOOQO'#Ee'#" +
            "EeOOQO'#Ef'#EfOOQO'#Eg'#EgOOQO'#Eh'#EhOOQO'#Ei'#EiOOQO'#Ej'#EjOOQO'#Ek'#EkOOQO'#El'#ElOOQO'#Em'#EmOOQO'#" +
            "En'#EnOOQO'#Eo'#EoOOQO'#Ep'#EpOOQO'#Eq'#EqOOQO'#Er'#ErOOQO'#Es'#EsOOQO'#Et'#EtOOQO'#Eu'#EuOOQO'#Ev'#EvOO" +
            "QO'#Ew'#EwOOQO'#Ex'#ExOOQO'#Ey'#EyOOQO'#Ez'#EzOOQO'#E{'#E{OOQO'#E|'#E|OOQO'#E}'#E}OOQO'#FO'#FOOOQO'#FP'#" +
            "FPOOQO'#FQ'#FQOOQO'#FR'#FROOQO'#FS'#FSOOQO'#FT'#FTOOQO'#FU'#FUOOQO'#FV'#FVOOQO'#FW'#FWOOQO'#FX'#FXOOQO'#" +
            "FY'#FYOOQO'#FZ'#FZOOQO'#F['#F[OOQO'#F]'#F]OOQO'#F^'#F^OOQO'#F_'#F_OOQO'#F`'#F`OOQO'#Fa'#FaOOQO'#Fb'#FbOO" +
            "QO'#Fc'#FcOOQO'#Fd'#FdOOQO'#Fe'#FeOOQO'#Ff'#FfOOQO'#Fg'#FgOOQO'#Fh'#FhOOQO'#Fi'#FiOOQO'#Fj'#FjOOQO'#Fk'#" +
            "FkOOQO'#Fl'#FlOOQO'#Fm'#FmQOQPOOO3tQPO'#DUO3yQPO'#DZO(oQPO,59nO4QQQO,59nOOQO,59|,59|O5zQPO,59vO5zQPO,59v" +
            "O5zQPO,59vO5zQPO,59vO5zQPO,59vO=hQPO,5<YO=hQPO,5<[OOQO,5<],5<]OOQO,5<^,5<^O>[QPO,5<kOOQO,5:^,5:^O>fQQO,5" +
            "<_O>mQQO,5<aOOQO'#DX'#DXO@aQPO'#FyO@oQPO,5<dOOQO,5<d,5<dO@{QPO,5<dOOQO,5<c,5<cOATQSO'#DVOOQO,59p,59pOOQO" +
            ",59u,59uOA`QQO,59uOOQO1G/Y1G/YOOQO'#D^'#D^O3tQPO'#D_OAjQPO'#DaOAoQPO'#DcOAtQPO'#DdOOQO'#D`'#D`OITQPO'#D`" +
            "OI[QPO'#D`OOQO'#Ga'#GaOIcQPO'#GaO!!vQPO'#GaOYQPO1G/bOYQPO1G/bOYQPO1G/bOYQPO1G/bOYQPO1G/bOOQO'#Fo'#FoO!#Q" +
            "QPO'#FoO!#]QSO1G1tOOQO1G1v1G1vO!#eQPO'#DbOOQO'#GR'#GROOQO1G2V1G2VO!#pQPO1G2VOOQO1G1y1G1yOOQO'#Fz'#FzO!#u" +
            "QPO,5<eO!#zQPO,5<jO!\$PQSO1G2OO!\$[QPO1G2OOOQO1G2O1G2OOOQO,59q,59qO!\$dQPO,59qOYQPO'#GUO!\$lQPO1G/aOOQO1" +
            "G/a1G/aO!\$tQPO,59yO=yQPO,59{O=yQPO,59}O=yQPO,5:OOOQO,59z,59zOOQO,5<{,5<{O!,_QPO,5<{O!5YQQO7+\$|O!5jQQO7" +
            "+\$|O!7UQQO7+\$|O!7rQQO7+\$|O!9gQQO7+\$|OOQO,5<Z,5<ZOOQO7+'`7+'`O!:WQPO7+'fO!:_QPO7+'qOOQO1G2P1G2POOQO1G" +
            "2U1G2UO!:dQPO,5<qOOQO,5<q,5<qOOQO7+'j7+'jO!:xQSO7+'jOOQO-E:T-E:TO!;TQSO1G/]O!;`QPO1G/]OOQO1G/]1G/]O!;hQQ" +
            "O,5<pOOQO-E:S-E:SOOQO7+\${7+\${O!;rQPO1G/eO!CVQPO1G/gO!C[QPO1G/iO!CaQPO1G/jOOQO1G2g1G2gOOQO<<KQ<<KQO!CfQ" +
            "PO<<KQOOQO<<K]<<K]OOQO<<KU<<KUP!CkQSO'#GVOOQO,5<o,5<oOOQO7+\$w7+\$wO!CsQSO7+\$wOOQO-E:R-E:ROOQO7+%P7+%PO" +
            "OQO7+%R7+%ROOQO7+%T7+%TOOQO7+%U7+%UOOQOAN@lAN@lOOQO<<Hc<<HcP!DOQSO'#GT"

    const val STATE_DATA: String =
        "!DW~O%OOStOS~OWQOXQOYQOZQO[QO]QO^QO_QO`QOaQObQOcQOdQOeQOkVOlVO|^O!i[O\${SO\$|SO%QXO%UTO%VTO%WSO%X_O%Y`O%" +
            "ZaO%[bO%]cO%^dO%_eO%`fO%agO%bhO%ciO%djO%ekO%flO%gmO%hnO%ioO%jpO%kqO%lrO%msO%ntO%ouO%pvO%qwO%rxO%syO%tzO%" +
            "u{O%v|O%w}O%x!OO%y!PO%z!QO%{!RO%|!SO%}!TO&O!UO&P!VO&Q!WO&R!XO&S!YO&T!ZO&U![O&V!]O&W!^O&X!_O&Y!`O&Z!aO&[!" +
            "bO&]!cO&^!dO&_!eO&`!fO&a!gO&b!hO&c!iO&d!jO&e!kO&f!lO&g!mO&h!nO&i!oO&j!pO&k!qO&l!rO&m!sO&n!tO&o!uO&p!vO&q" +
            "!wO&r!xO&s!yO&t!zO&u!{O&v!|O&w!}O&x#OO&y#PO&z#QO&{#RO&|#SO&}#TO'O#UO'P#VO'TZO~O!i#WO~Of#XOg#XO%Q#YO~O\${" +
            "#]O\$|#]O%W#]OW\$jXX\$jXY\$jXZ\$jX[\$jX]\$jX^\$jX_\$jX`\$jXa\$jXb\$jXc\$jXd\$jXe\$jXk\$jXl\$jX|\$jX!i\$j" +
            "X\${\$jX\$|\$jX%Q\$jX%U\$jX%V\$jX%W\$jX%X\$jX%Y\$jX%Z\$jX%[\$jX%]\$jX%^\$jX%_\$jX%`\$jX%a\$jX%b\$jX%c\$j" +
            "X%d\$jX%e\$jX%f\$jX%g\$jX%h\$jX%i\$jX%j\$jX%k\$jX%l\$jX%m\$jX%n\$jX%o\$jX%p\$jX%q\$jX%r\$jX%s\$jX%t\$jX%" +
            "u\$jX%v\$jX%w\$jX%x\$jX%y\$jX%z\$jX%{\$jX%|\$jX%}\$jX&O\$jX&P\$jX&Q\$jX&R\$jX&S\$jX&T\$jX&U\$jX&V\$jX&W" +
            "\$jX&X\$jX&Y\$jX&Z\$jX&[\$jX&]\$jX&^\$jX&_\$jX&`\$jX&a\$jX&b\$jX&c\$jX&d\$jX&e\$jX&f\$jX&g\$jX&h\$jX&i\$" +
            "jX&j\$jX&k\$jX&l\$jX&m\$jX&n\$jX&o\$jX&p\$jX&q\$jX&r\$jX&s\$jX&t\$jX&u\$jX&v\$jX&w\$jX&x\$jX&y\$jX&z\$jX" +
            "&{\$jX&|\$jX&}\$jX'O\$jX'P\$jX'T\$jX~OU#dOV#^Oh#aOi#bOj#aOo#fOp#eO!P#^O!X#^O!Y#^O!Z#^O![#_O!]#_O!^#`O!_#" +
            "`O!`#`O!a#`O!b#`O!c#`O!d#`O!e#`O\$t#gO'Q#cO~Oz#lO|#kO'U#nO~O'TZOU\$kXV\$kXh\$kXi\$kXj\$kXo\$kXp\$kX!P\$k" +
            "X!X\$kX!Y\$kX!Z\$kX![\$kX!]\$kX!^\$kX!_\$kX!`\$kX!a\$kX!b\$kX!c\$kX!d\$kX!e\$kX\$t\$kX\$z\$kX'Q\$kX%S\$k" +
            "X%R\$kX~O%Q#qO~O%S#sO~PYOf#XOg#XOUvaVvahvaivajvaovapva!Pva!Xva!Yva!Zva![va!]va!^va!_va!`va!ava!bva!cva!d" +
            "va!eva\$tva\$zva'Qva%Sva%Rva~OP#vOQ#wOR#wOq#xOr#yOs#zOW%TPX%TPY%TPZ%TP[%TP]%TP^%TP_%TP`%TPa%TPb%TPc%TPd%" +
            "TPe%TPk%TPl%TP|%TP!i%TP\${%TP\$|%TP%Q%TP%U%TP%V%TP%W%TP%X%TP%Y%TP%Z%TP%[%TP%]%TP%^%TP%_%TP%`%TP%a%TP%b%T" +
            "P%c%TP%d%TP%e%TP%f%TP%g%TP%h%TP%i%TP%j%TP%k%TP%l%TP%m%TP%n%TP%o%TP%p%TP%q%TP%r%TP%s%TP%t%TP%u%TP%v%TP%w%" +
            "TP%x%TP%y%TP%z%TP%{%TP%|%TP%}%TP&O%TP&P%TP&Q%TP&R%TP&S%TP&T%TP&U%TP&V%TP&W%TP&X%TP&Y%TP&Z%TP&[%TP&]%TP&^" +
            "%TP&_%TP&`%TP&a%TP&b%TP&c%TP&d%TP&e%TP&f%TP&g%TP&h%TP&i%TP&j%TP&k%TP&l%TP&m%TP&n%TP&o%TP&p%TP&q%TP&r%TP&" +
            "s%TP&t%TP&u%TP&v%TP&w%TP&x%TP&y%TP&z%TP&{%TP&|%TP&}%TP'O%TP'P%TP'T%TP~O\${\$WO\$|\$WO%U\$XO%V\$XO%W\$WO~" +
            "O\${SO\$|SO%U\$[O%V\$[O%WSO~Om\$]On\$]O~P=yO%S\$`O~P0XO!P#^OU\$iaV\$iah\$iai\$iaj\$iao\$iap\$ia!X\$ia!Y" +
            "\$ia!Z\$ia![\$ia!]\$ia!^\$ia!_\$ia!`\$ia!a\$ia!b\$ia!c\$ia!d\$ia!e\$ia\$t\$ia\$z\$ia'Q\$ia%S\$ia%R\$ia~O" +
            "!e\$aO\$o\$aO\$p\$aO\$q\$aO~O!e\$aO\$o\$aO\$p\$aO\$q\$aO%R\$dO'U\$fO~Oz\$hO|#kO%S\$gO~O%R\$iO%S\$kO~P0XO" +
            "%Q\$mO~O%Q\$nO~O%Q\$oO~OW!SXX!SXY!SXZ!SX[!SX]!SX^!SX_!SX`!SXa!SXb!SXc!SXd!SXe!SXk!SXl!SX|!SX!i!SX\${!SX" +
            "\$|!SX%Q!SX%U!SX%V!SX%W!SX%X!SX%Y!SX%Z!SX%[!SX%]!SX%^!SX%_!SX%`!SX%a!SX%b!SX%c!SX%d!SX%e!SX%f!SX%g!SX%h!" +
            "SX%i!SX%j!SX%k!SX%l!SX%m!SX%n!SX%o!SX%p!SX%q!SX%r!SX%s!SX%t!SX%u!SX%v!SX%w!SX%x!SX%y!SX%z!SX%{!SX%|!SX%}" +
            "!SX&O!SX&P!SX&Q!SX&R!SX&S!SX&T!SX&U!SX&V!SX&W!SX&X!SX&Y!SX&Z!SX&[!SX&]!SX&^!SX&_!SX&`!SX&a!SX&b!SX&c!SX&" +
            "d!SX&e!SX&f!SX&g!SX&h!SX&i!SX&j!SX&k!SX&l!SX&m!SX&n!SX&o!SX&p!SX&q!SX&r!SX&s!SX&t!SX&u!SX&v!SX&w!SX&x!SX" +
            "&y!SX&z!SX&{!SX&|!SX&}!SX'O!SX'P!SX'T!SX~Os#zO~PAyOr#yO~PAyOq#xOr#yOs#zOW%TXX%TXY%TXZ%TX[%TX]%TX^%TX_%TX" +
            "`%TXa%TXb%TXc%TXd%TXe%TXk%TXl%TX|%TX!i%TX\${%TX\$|%TX%Q%TX%U%TX%V%TX%W%TX%X%TX%Y%TX%Z%TX%[%TX%]%TX%^%TX%" +
            "_%TX%`%TX%a%TX%b%TX%c%TX%d%TX%e%TX%f%TX%g%TX%h%TX%i%TX%j%TX%k%TX%l%TX%m%TX%n%TX%o%TX%p%TX%q%TX%r%TX%s%TX" +
            "%t%TX%u%TX%v%TX%w%TX%x%TX%y%TX%z%TX%{%TX%|%TX%}%TX&O%TX&P%TX&Q%TX&R%TX&S%TX&T%TX&U%TX&V%TX&W%TX&X%TX&Y%T" +
            "X&Z%TX&[%TX&]%TX&^%TX&_%TX&`%TX&a%TX&b%TX&c%TX&d%TX&e%TX&f%TX&g%TX&h%TX&i%TX&j%TX&k%TX&l%TX&m%TX&n%TX&o%" +
            "TX&p%TX&q%TX&r%TX&s%TX&t%TX&u%TX&v%TX&w%TX&x%TX&y%TX&z%TX&{%TX&|%TX&}%TX'O%TX'P%TX'T%TX~OQ#wOR#wO~PIcO\$" +
            "{\$xO\$|\$xO%W\$xO~O'R\$yO'S\$zO~O\${#]O\$|#]O%W#]O~O%Q\${O~O|\$|O~O|\$}O~Oz#lO|#kO'U%QO~O%R%RO'U%QO~O%R" +
            "%TO%S%VO~O%R\$iO%S%YO~OS%ZOT%ZOW!RaX!RaY!RaZ!Ra[!Ra]!Ra^!Ra_!Ra`!Raa!Rab!Rac!Rad!Rae!Rak!Ral!Raq!Rar!Ras" +
            "!Ra|!Ra!i!Ra\${!Ra\$|!Ra%Q!Ra%U!Ra%V!Ra%W!Ra%X!Ra%Y!Ra%Z!Ra%[!Ra%]!Ra%^!Ra%_!Ra%`!Ra%a!Ra%b!Ra%c!Ra%d!Ra" +
            "%e!Ra%f!Ra%g!Ra%h!Ra%i!Ra%j!Ra%k!Ra%l!Ra%m!Ra%n!Ra%o!Ra%p!Ra%q!Ra%r!Ra%s!Ra%t!Ra%u!Ra%v!Ra%w!Ra%x!Ra%y!R" +
            "a%z!Ra%{!Ra%|!Ra%}!Ra&O!Ra&P!Ra&Q!Ra&R!Ra&S!Ra&T!Ra&U!Ra&V!Ra&W!Ra&X!Ra&Y!Ra&Z!Ra&[!Ra&]!Ra&^!Ra&_!Ra&`!" +
            "Ra&a!Ra&b!Ra&c!Ra&d!Ra&e!Ra&f!Ra&g!Ra&h!Ra&i!Ra&j!Ra&k!Ra&l!Ra&m!Ra&n!Ra&o!Ra&p!Ra&q!Ra&r!Ra&s!Ra&t!Ra&u" +
            "!Ra&v!Ra&w!Ra&x!Ra&y!Ra&z!Ra&{!Ra&|!Ra&}!Ra'O!Ra'P!Ra'T!Ra~Oq#xOr#yOs#zOW%TaX%TaY%TaZ%Ta[%Ta]%Ta^%Ta_%Ta" +
            "`%Taa%Tab%Tac%Tad%Tae%Tak%Tal%Ta|%Ta!i%Ta\${%Ta\$|%Ta%Q%Ta%U%Ta%V%Ta%W%Ta%X%Ta%Y%Ta%Z%Ta%[%Ta%]%Ta%^%Ta%" +
            "_%Ta%`%Ta%a%Ta%b%Ta%c%Ta%d%Ta%e%Ta%f%Ta%g%Ta%h%Ta%i%Ta%j%Ta%k%Ta%l%Ta%m%Ta%n%Ta%o%Ta%p%Ta%q%Ta%r%Ta%s%Ta" +
            "%t%Ta%u%Ta%v%Ta%w%Ta%x%Ta%y%Ta%z%Ta%{%Ta%|%Ta%}%Ta&O%Ta&P%Ta&Q%Ta&R%Ta&S%Ta&T%Ta&U%Ta&V%Ta&W%Ta&X%Ta&Y%T" +
            "a&Z%Ta&[%Ta&]%Ta&^%Ta&_%Ta&`%Ta&a%Ta&b%Ta&c%Ta&d%Ta&e%Ta&f%Ta&g%Ta&h%Ta&i%Ta&j%Ta&k%Ta&l%Ta&m%Ta&n%Ta&o%" +
            "Ta&p%Ta&q%Ta&r%Ta&s%Ta&t%Ta&u%Ta&v%Ta&w%Ta&x%Ta&y%Ta&z%Ta&{%Ta&|%Ta&}%Ta'O%Ta'P%Ta'T%Ta~O!P#^OU!Oqh!Oqi!" +
            "Oqj!Oqo!Oqp!Oq![!Oq!]!Oq!^!Oq!_!Oq!`!Oq!a!Oq!b!Oq!c!Oq!d!Oq!e!Oq\$t!Oq\$z!Oq'Q!Oq%S!Oq%R!Oq~OV!Oq!X!Oq!Y" +
            "!Oq!Z!Oq~P!3rOV#^O!X#^O!Y#^O!Z#^O~P!3rOV#^O!P#^O!X#^O!Y#^O!Z#^O![#_O!]#_OU!Oqh!Oqi!Oqj!Oqo!Oqp!Oq\$t!Oq" +
            "\$z!Oq'Q!Oq%S!Oq%R!Oq~O!^!Oq!_!Oq!`!Oq!a!Oq!b!Oq!c!Oq!d!Oq!e!Oq~P!5zO!^#`O!_#`O!`#`O!a#`O!b#`O!c#`O!d#`O" +
            "!e#`O~P!5zOV#^Oh#aOj#aO!P#^O!X#^O!Y#^O!Z#^O![#_O!]#_O!^#`O!_#`O!`#`O!a#`O!b#`O!c#`O!d#`O!e#`O~OU!Oqi!Oqo" +
            "!Oqp!Oq\$t!Oq\$z!Oq'Q!Oq%S!Oq%R!Oq~P!8`O'R%`O~P=hO%S%bO~O!e\$aO\$o\$aO\$p\$aO\$q\$aO%R\$ya'U\$ya~Oz#lO|#" +
            "kO'U%cO~Oz%eO|#kO%S%fO~O%R%gO%S%fO~O%R\$xa%S\$xa~P0XO%Q#qOW!RiX!RiY!RiZ!Ri[!Ri]!Ri^!Ri_!Ri`!Ria!Rib!Ric!" +
            "Rid!Rie!Rik!Ril!Riq!Rir!Ris!Ri|!Ri!i!Ri\${!Ri\$|!Ri%U!Ri%V!Ri%W!Ri%X!Ri%Y!Ri%Z!Ri%[!Ri%]!Ri%^!Ri%_!Ri%`!" +
            "Ri%a!Ri%b!Ri%c!Ri%d!Ri%e!Ri%f!Ri%g!Ri%h!Ri%i!Ri%j!Ri%k!Ri%l!Ri%m!Ri%n!Ri%o!Ri%p!Ri%q!Ri%r!Ri%s!Ri%t!Ri%u" +
            "!Ri%v!Ri%w!Ri%x!Ri%y!Ri%z!Ri%{!Ri%|!Ri%}!Ri&O!Ri&P!Ri&Q!Ri&R!Ri&S!Ri&T!Ri&U!Ri&V!Ri&W!Ri&X!Ri&Y!Ri&Z!Ri&" +
            "[!Ri&]!Ri&^!Ri&_!Ri&`!Ri&a!Ri&b!Ri&c!Ri&d!Ri&e!Ri&f!Ri&g!Ri&h!Ri&i!Ri&j!Ri&k!Ri&l!Ri&m!Ri&n!Ri&o!Ri&p!Ri" +
            "&q!Ri&r!Ri&s!Ri&t!Ri&u!Ri&v!Ri&w!Ri&x!Ri&y!Ri&z!Ri&{!Ri&|!Ri&}!Ri'O!Ri'P!Ri'T!Ri~O%S%jO~O%S%kO~O%S%lO~O'" +
            "R%mO~Oz#lO|#kO~Oz%eO|#kO%S%nO~Oz%eO|#kO~O"

    const val GOTO: String =
        "+l%UPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPPP%V%c%o%uP&OP&`%VP&i&p&z'Y'd'|(ZPPPPPPPPPPPPP%V(h(tP(t(t(t(t(t(" +
            "t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(" +
            "t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t(t%V)Q%V%V%V%V%V%V)Z%V)g)v*OPPP)v%VP*VP*Y*`*fPPPPP*mP" +
            "PP+]e^OXY#Y\$R\$S\$T\$U\$V\$ieROXY#Y\$R\$S\$T\$U\$V\$iQ#ZRR#u#[Q#r#XQ\$l#wR%i%ZQ#mZQ\$h#qU%O\$d%R%dV%e%T" +
            "%g%oQ#[RQ#hWR#u#ZZ\$Q#^#_#`#a#bY\$P#^#_#`#a#bR\$r\$QY\$O#^#_#`#a#bS\$q\$P\$QR%_\$ra#{#^#_#`#a#b\$P\$Q\$r" +
            "d^OXY#Y\$R\$S\$T\$U\$V\$iQ\$^#gQ%[\$mQ%]\$nR%^\$o`#|#^#_#`#a#b\$P\$Q\$rR\$p#}`#}#^#_#`#a#b\$P\$Q\$rR\$p#" +
            "|eWOXY#Y\$R\$S\$T\$U\$V\$ieVOXY#Y\$R\$S\$T\$U\$V\$iQ\$Y#cQ\$Z#dR%a\$zeYOXY#Y\$R\$S\$T\$U\$V\$id]OXY#Y\$R" +
            "\$S\$T\$U\$V\$iR#p[Q#oZV%P\$d%R%dQ\$b#lT\$c#m%OR\$_#gQ%U\$hR%h%UQ\$j#tR%X\$jS\$e#m#oR%S\$eQUOQ#iXQ#jYQ#t" +
            "#YQ\$s\$RQ\$t\$SQ\$u\$TQ\$v\$UQ\$w\$VR%W\$iQ\$R#^Q\$S#_Q\$T#`Q\$U#aR\$V#b"

    const val TOKEN_DATA: String =
        "4{~RwX^#lpq#lqr\$ars\$tst&luv'Twx'Yxy({yz)Qz{)V{|)[|})c}!O)h!O!P)o!P!Q*u!Q!R*z!R![+u![!]1O!^!_1z!_!`2a!`" +
            "!a2v!b!c3]!c!}3b!}#O3x#P#Q3}#Q#R4S#R#S3b#S#T4X#T#o3b#o#p4q#q#r4v#y#z#l\$f\$g#l#BY#BZ#l\$IS\$I_#l\$I|\$JO" +
            "#l\$JT\$JU#l\$KV\$KW#l&FU&FV#l~#qY%O~X^#lpq#l#y#z#l\$f\$g#l#BY#BZ#l\$IS\$I_#l\$I|\$JO#l\$JT\$JU#l\$KV\$K" +
            "W#l&FU&FV#l~\$dQ!_!`\$j#r#s\$o~\$oO!e~~\$tO\$q~~\$yW|~OY\$tZr\$trs%cs#O\$t#O#P%h#P;'S\$t;'S;=`&f<%lO\$t~" +
            "%hO|~~%kRO;'S\$t;'S;=`%t;=`O\$t~%yX|~OY\$tZr\$trs%cs#O\$t#O#P%h#P;'S\$t;'S;=`&f;=`<%l\$t<%lO\$t~&iP;=`<%" +
            "l\$t~&qSt~OY&lZ;'S&l;'S;=`&}<%lO&l~'QP;=`<%l&l~'YO!Z~~'_W|~OY'YZw'Ywx%cx#O'Y#O#P'w#P;'S'Y;'S;=`(u<%lO'Y~" +
            "'zRO;'S'Y;'S;=`(T;=`O'Y~(YX|~OY'YZw'Ywx%cx#O'Y#O#P'w#P;'S'Y;'S;=`(u;=`<%l'Y<%lO'Y~(xP;=`<%l'Y~)QO%Q~~)VO" +
            "%S~~)[O!X~R)cO%VP![Q~)hO%R~R)oO%UP!]Q~)rP!Q![)u~)zS%W~!Q![)u!g!h*W#R#S)o#X#Y*W~*ZR{|*d}!O*d!Q![*j~*gP!Q!" +
            "[*j~*oQ%W~!Q![*j#R#S*d~*zO!Y~~+P[%W~!O!P)o!Q![+u!g!h*W#R#S,m#W#X-X#X#Y*W#[#]-p#a#b.U#g#h.x#k#l/Z#l#m0d#m" +
            "#n/u~+zZ%W~!O!P)o!Q![+u!g!h*W#R#S,m#W#X-X#X#Y*W#[#]-p#a#b.U#g#h.x#k#l/Z#m#n/u~,pP!Q![,s~,xT%W~!O!P)o!Q![" +
            ",s!g!h*W#R#S,m#X#Y*W~-^P%W~!Q![-a~-dS!Q![-a#[#]-p#a#b.U#g#h.x~-uP%W~!Q![-x~-{R!Q![-x#a#b.U#g#h.x~.ZQ%W~!" +
            "Q![.a#g#h.s~.dR!Q![.a#a#b.m#g#h.x~.pP#g#h.s~.xO%W~~.}P%W~!Q![/Q~/TQ!Q![/Q#a#b.m~/`P%W~!Q![/c~/fT!Q![/c#W" +
            "#X-X#[#]-p#a#b.U#g#h.x~/zP%W~!Q![/}~0QU!Q![/}#W#X-X#[#]-p#a#b.U#g#h.x#k#l/Z~0gR!Q![0p!c!i0p#T#Z0p~0uR%W~" +
            "!Q![0p!c!i0p#T#Z0pV1VT'SS!iR!Q![1f![!]1f!c!}1f#R#S1f#T#o1fR1kT!iR!Q![1f![!]1f!c!}1f#R#S1f#T#o1f~2PQ!d~!P" +
            "!Q2V!_!`2[~2[O!a~~2aO!c~~2fQ\$oP!_!`2l#r#s2qQ2qO!^Q~2vO\$p~~2{Q!`~!P!Q3R!_!`3W~3WO!b~~3]O!_~~3bO\$t~V3iT" +
            "!iRzS!Q![3b![!]1f!c!}3b#R#S3b#T#o3b~3}O'Q~~4SO'R~~4XO!P~~4[TO#S4X#S#T%c#T;'S4X;'S;=`4k<%lO4X~4nP;=`<%l4X" +
            "~4vO'T~~4{O'U~"
}
