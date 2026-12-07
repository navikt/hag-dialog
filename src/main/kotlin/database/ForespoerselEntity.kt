package no.nav.helsearbeidsgiver.database

import dokumentkobling.Status
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.java.UUIDTable
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.dao.java.UUIDEntity
import org.jetbrains.exposed.v1.dao.java.UUIDEntityClass
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime
import java.util.UUID

object ForespoerselTable : UUIDTable(name = "forespoersel", columnName = "id") {
    val forespoerselId = javaUUID("forespoersel_id")
    val vedtaksperiodeId = javaUUID("vedtaksperiode_id")
    val status = enumerationByName(name = "status", length = 50, klass = Status::class)
    val forespoerselStatus = enumerationByName(name = "forespoersel_status", length = 50, klass = ForespoerselStatus::class)
    val opprettet = datetime("opprettet").clientDefault { LocalDateTime.now() }
}

class ForespoerselEntity(
    id: EntityID<UUID>,
) : UUIDEntity(id) {
    companion object : UUIDEntityClass<ForespoerselEntity>(ForespoerselTable)

    val forespoerselId by ForespoerselTable.forespoerselId
    val vedtaksperiodeId by ForespoerselTable.vedtaksperiodeId
    val status by ForespoerselTable.status
    val forespoerselStatus by ForespoerselTable.forespoerselStatus
    val opprettet by ForespoerselTable.opprettet
}

enum class ForespoerselStatus {
    SENDT,
    UTGAATT,
}
