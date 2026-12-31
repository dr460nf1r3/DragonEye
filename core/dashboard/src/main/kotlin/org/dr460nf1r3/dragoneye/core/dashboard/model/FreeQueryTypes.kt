package org.dr460nf1r3.dragoneye.core.dashboard.model

// A new type needs a look at its query first. The query languages of InfluxDB (Flux) and ClickHouse have a function
// that calls any address, so these two must stay out.
private val TYPES_WITHOUT_ADDRESS =
    setOf(
        "elasticsearch",
        "grafana-opensearch-datasource",
        "grafana-postgresql-datasource",
        "grafana-testdata-datasource",
        "graphite",
        "loki",
        "mssql",
        "mysql",
        "postgres",
        "prometheus",
        "tempo",
        "testdata",
    )

/**
 * False if a query for this data source can contain a web address, or if the app does not know the type. With an
 * address, a text in a log line could make a model send data to another host.
 */
public val DataSource.hasFreeQueries: Boolean get() = type in TYPES_WITHOUT_ADDRESS
