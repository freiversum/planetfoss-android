// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import net.planetfoss.app.data.db.FollowDao
import net.planetfoss.app.data.db.FollowEntity
import net.planetfoss.core.api.ListTarget
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Rubrics, topics and sources the user follows – the app's answer to the website's RSS feeds (rubrics since 1.12.2026).
 * Stored only on the phone; the follow check asks the public API for their first page, nothing more.
 */
@Singleton
class FollowRepository @Inject constructor(private val dao: FollowDao, private val clock: Clock, private val widgets: WidgetStore) {
    /** Rubrics, topics and sources; event series are in [events], they have no posts to count or announce. */
    val all: Flow<List<FollowEntity>> = dao.observeAll().map { list -> list.filter { it.kind != EVENT } }

    /** The event series the user follows (kind [EVENT], ref = series slug), shown in Radar with their next date. */
    val events: Flow<List<FollowEntity>> = dao.observeAll().map { list -> list.filter { it.kind == EVENT } }

    suspend fun followEvent(slug: String, name: String) {
        dao.insert(FollowEntity(EVENT, slug, name.ifBlank { slug }, clock.millis(), clock.millis(), "", FollowEntity.LEVEL_OFF))
    }

    /**
     * Follow [target] (a topic or source list). The posts on screen ([known], their ids) and everything up to [newest]
     * (epoch ms) count as known, so only later ones are announced.
     */
    suspend fun follow(target: ListTarget, label: String, newest: Long?, known: Collection<Long> = emptyList(), level: Int = defaultLevel(target)) {
        val (kind, ref) = kindRef(target) ?: return
        dao.insert(FollowEntity(kind, ref, label.ifBlank { ref }, newest ?: clock.millis(), clock.millis(), known.joinToString(","), level))
        widgets.radarChanged()
    }

    /** Notifications for one follow: off, only important stories, every post. */
    suspend fun setLevel(kind: String, ref: String, level: Int) = dao.setLevel(kind, ref, level, clock.millis())

    /** Before notifications for follows are switched on: what was published while they were off is not announced. */
    suspend fun restartMarks() = dao.restart(clock.millis())

    suspend fun unfollow(kind: String, ref: String) {
        dao.delete(kind, ref)
        widgets.radarChanged()
    }

    companion object {
        const val TOPIC = "topic"
        const val SOURCE = "source"
        const val RUBRIC = "rubric"
        const val EVENT = "event"

        /** Rubrics start without notifications (many posts a day), topics and sources announce every post as before. */
        fun defaultLevel(target: ListTarget): Int = if (target is ListTarget.Rubric) FollowEntity.LEVEL_OFF else FollowEntity.LEVEL_ALL

        /** Only rubric, topic and source lists can be followed. */
        fun kindRef(target: ListTarget): Pair<String, String>? = when (target) {
            is ListTarget.Rubric -> RUBRIC to target.slug
            is ListTarget.Topic -> TOPIC to target.topicKey
            is ListTarget.Source -> SOURCE to target.slug
            else -> null
        }

        fun targetOf(kind: String, ref: String): ListTarget? = runCatching {
            when (kind) {
                RUBRIC -> ListTarget.Rubric(ref).also { it.endpoint }
                TOPIC -> ListTarget.Topic(ref).also { it.endpoint }
                SOURCE -> ListTarget.Source(ref).also { it.endpoint }
                else -> null
            }
        }.getOrNull()
    }
}
