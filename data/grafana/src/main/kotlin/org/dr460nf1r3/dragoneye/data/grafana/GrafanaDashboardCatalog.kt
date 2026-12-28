package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.model.Dashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataSource
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

public class GrafanaDashboardCatalog
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val parserThreads: ParserThreads,
    ) : DashboardCatalog {
        override suspend fun search(
            profile: Profile,
            text: String,
        ): Outcome<List<DashboardSummary>> {
            val filter = if (text.isBlank()) emptyList() else listOf("query" to text)
            val query = listOf("type" to "dash-db", "limit" to MAX_LIMIT) + filter
            return readList<SearchHit, _>(profile, ApiRequest(Method.GET, "/api/search", query)) { hit ->
                DashboardSummary(
                    uid = hit.uid,
                    title = hit.title,
                    folder = hit.folderTitle,
                    tags = hit.tags,
                    isStarred = hit.isStarred,
                    folderUid = hit.folderUid,
                )
            }
        }

        /** The answer for a dashboard has neither the star nor the UIDs of data sources that an old dashboard names. */
        override suspend fun load(
            profile: Profile,
            uid: String,
        ): Outcome<Dashboard> =
            coroutineScope {
                val stars = async { readList<String, _>(profile, ApiRequest(Method.GET, "/api/user/stars")) { it } }
                val sources = async { readableSources(profile) }
                val answer = DashboardAnswers(http, parserThreads).read(profile, uid)
                answer.then { (text, rights) ->
                    stars.await().then { starred ->
                        sources.await().then { readable ->
                            val dashboard =
                                parse(
                                    answer = text,
                                    sources = readable,
                                    isStarred = uid in starred,
                                    hasLoki = profile.lokiUid != null,
                                )
                            dashboard.then { Outcome.Success(it.copy(annotationRights = rights)) }
                        }
                    }
                }
            }

        override suspend fun setStarred(
            profile: Profile,
            uid: String,
            isStarred: Boolean,
        ): Outcome<Unit> {
            val method = if (isStarred) Method.POST else Method.DELETE
            val request = ApiRequest(method, "/api/user/stars/dashboard/uid/${pathSegment(uid)}")
            return http.read(profile, request).then { Outcome.Success(Unit) }
        }

        // A user can have the right to query the data sources but not to list them. Grafana itself reads the settings.
        override suspend fun dataSources(profile: Profile): Outcome<List<DataSource>> {
            val listed = readList<SourceEntry, _>(profile, ApiRequest(Method.GET, "/api/datasources")) { it }
            val isForbidden = listed is Outcome.Failure && listed.error is StackError.Forbidden
            val entries =
                if (isForbidden) {
                    http.frontendSettings(profile, parserThreads).then { Outcome.Success(it.datasources.values) }
                } else {
                    listed
                }
            return entries.then { all -> Outcome.Success(all.mapNotNull(SourceEntry::toDataSource)) }
        }

        // A dashboard is readable without the data sources, apart from the ones that it names in an old form.
        private suspend fun readableSources(profile: Profile): Outcome<List<DataSource>> {
            val sources = dataSources(profile)
            val isForbidden = sources is Outcome.Failure && sources.error is StackError.Forbidden
            return if (isForbidden) Outcome.Success(emptyList()) else sources
        }

        private suspend fun parse(
            answer: String,
            sources: List<DataSource>,
            isStarred: Boolean,
            hasLoki: Boolean,
        ) = parserThreads.parse { DashboardParser(DataSourceNames(sources), hasLoki).parse(answer, isStarred) }

        private suspend inline fun <reified T, R> readList(
            profile: Profile,
            request: ApiRequest,
            crossinline convert: (T) -> R,
        ): Outcome<List<R>> =
            http.read(profile, request).then { text ->
                parserThreads.parse {
                    decode<List<T>>(text, subject = request.path).then { entries ->
                        Outcome.Success(entries.map { convert(it) })
                    }
                }
            }

        @Serializable
        private data class SearchHit(
            val uid: String,
            val title: String,
            val folderTitle: String? = null,
            val folderUid: String? = null,
            val tags: List<String> = emptyList(),
            val isStarred: Boolean = false,
        )

        private companion object {
            /** Grafana refuses a higher limit, and without one it gives the first 1000 dashboards. */
            const val MAX_LIMIT = "5000"
        }
    }
