package com.game.xo_game.server

import com.game.xo_game.core.protocol.HistoryEntry
import com.game.xo_game.core.protocol.MatchMode
import com.game.xo_game.core.protocol.Platform
import com.game.xo_game.core.protocol.PlayerInfo
import com.game.xo_game.core.series.Seat
import com.game.xo_game.core.series.SeriesLength
import java.security.SecureRandom
import java.sql.Connection
import java.sql.DriverManager
import java.sql.ResultSet
import java.util.UUID
import kotlin.random.Random

class SqliteStore(
    path: String,
    private val random: Random = Random.Default,
    private val clock: () -> Long = System::currentTimeMillis,
) : GuestStore, MatchStore, AutoCloseable {
    private val db: Connection = DriverManager.getConnection("jdbc:sqlite:$path")
    private val secureRandom = SecureRandom()

    init {
        db.createStatement().use { statement ->
            statement.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS guests (
                    id TEXT PRIMARY KEY,
                    token TEXT NOT NULL UNIQUE,
                    name TEXT NOT NULL UNIQUE,
                    avatar INTEGER NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            statement.executeUpdate(
                """
                CREATE TABLE IF NOT EXISTS matches (
                    id TEXT PRIMARY KEY,
                    mode TEXT NOT NULL,
                    length TEXT NOT NULL,
                    first_id TEXT NOT NULL,
                    first_name TEXT NOT NULL,
                    first_avatar INTEGER NOT NULL,
                    first_platform TEXT NOT NULL,
                    second_id TEXT NOT NULL,
                    second_name TEXT NOT NULL,
                    second_avatar INTEGER NOT NULL,
                    second_platform TEXT NOT NULL,
                    winner TEXT,
                    ended_at INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS matches_first ON matches(first_id)")
            statement.executeUpdate("CREATE INDEX IF NOT EXISTS matches_second ON matches(second_id)")
        }
    }

    @Synchronized
    override fun findByToken(token: String): Guest? =
        db.prepareStatement("SELECT id, token, name, avatar, created_at FROM guests WHERE token = ?").use { query ->
            query.setString(1, token)
            query.executeQuery().use { rows ->
                if (rows.next()) Guest(rows.getString(1), rows.getString(2), rows.getString(3), rows.getInt(4), rows.getLong(5)) else null
            }
        }

    @Synchronized
    override fun create(name: String, avatar: Int): Guest? {
        val valid = validGuest(name, avatar, random) ?: return null
        val unique = uniqueName(valid, random, ::nameTaken) ?: return null
        val guest = Guest(UUID.randomUUID().toString(), newToken(secureRandom), unique, avatar, clock())
        db.prepareStatement("INSERT INTO guests (id, token, name, avatar, created_at) VALUES (?, ?, ?, ?, ?)").use { insert ->
            insert.setString(1, guest.id)
            insert.setString(2, guest.token)
            insert.setString(3, guest.name)
            insert.setInt(4, guest.avatar)
            insert.setLong(5, guest.createdAt)
            insert.executeUpdate()
        }
        return guest
    }

    @Synchronized
    override fun update(guest: Guest, name: String, avatar: Int): Guest? {
        val valid = validGuest(name, avatar, random) ?: return null
        val unique = if (valid == guest.name) valid else uniqueName(valid, random, ::nameTaken) ?: return null
        db.prepareStatement("UPDATE guests SET name = ?, avatar = ? WHERE id = ?").use { update ->
            update.setString(1, unique)
            update.setInt(2, avatar)
            update.setString(3, guest.id)
            update.executeUpdate()
        }
        return guest.copy(name = unique, avatar = avatar)
    }

    private fun nameTaken(name: String): Boolean =
        db.prepareStatement("SELECT 1 FROM guests WHERE name = ?").use { query ->
            query.setString(1, name)
            query.executeQuery().use { it.next() }
        }

    @Synchronized
    override fun record(match: MatchRecord) {
        db.prepareStatement(
            """
            INSERT OR REPLACE INTO matches (
                id, mode, length,
                first_id, first_name, first_avatar, first_platform,
                second_id, second_name, second_avatar, second_platform,
                winner, ended_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
        ).use { insert ->
            insert.setString(1, match.id)
            insert.setString(2, match.mode.name)
            insert.setString(3, match.length.name)
            listOf(match.first, match.second).forEachIndexed { index, player ->
                val offset = 4 + index * 4
                insert.setString(offset, player.id)
                insert.setString(offset + 1, player.name)
                insert.setInt(offset + 2, player.avatar)
                insert.setString(offset + 3, player.platform.name)
            }
            insert.setString(12, match.winner?.name)
            insert.setLong(13, match.endedAt)
            insert.executeUpdate()
        }
    }

    @Synchronized
    override fun historyOf(playerId: String): List<HistoryEntry> =
        db.prepareStatement("SELECT * FROM matches WHERE first_id = ? OR second_id = ? ORDER BY ended_at").use { query ->
            query.setString(1, playerId)
            query.setString(2, playerId)
            query.executeQuery().use { rows ->
                buildList {
                    while (rows.next()) rows.toRecord().entryFor(playerId)?.let(::add)
                }
            }
        }

    @Synchronized
    override fun close() = db.close()

    private fun ResultSet.toRecord() = MatchRecord(
        id = getString("id"),
        mode = MatchMode.valueOf(getString("mode")),
        length = SeriesLength.valueOf(getString("length")),
        first = player("first"),
        second = player("second"),
        winner = getString("winner")?.let(Seat::valueOf),
        endedAt = getLong("ended_at"),
    )

    private fun ResultSet.player(prefix: String) = PlayerInfo(
        id = getString("${prefix}_id"),
        name = getString("${prefix}_name"),
        avatar = getInt("${prefix}_avatar"),
        platform = Platform.valueOf(getString("${prefix}_platform")),
    )
}
