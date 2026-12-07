package no.nav.helsearbeidsgiver.database

import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.java.UUIDTable
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.dao.java.UUIDEntity
import org.jetbrains.exposed.v1.dao.java.UUIDEntityClass
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime
import java.util.UUID

object VedtaksperiodeSoeknadTable : UUIDTable(name = "vedtaksperiode_soeknad", columnName = "id") {
    val vedtaksperiodeId = javaUUID("vedtaksperiode_id")
    val soeknadId = javaUUID("soeknad_id")
    val opprettet = datetime("opprettet").clientDefault { LocalDateTime.now() }
}

class VedtaksperiodeSoeknadEntity(
    id: EntityID<UUID>,
) : UUIDEntity(id) {
    companion object : UUIDEntityClass<VedtaksperiodeSoeknadEntity>(VedtaksperiodeSoeknadTable)

    val vedtaksperiodeId: UUID by VedtaksperiodeSoeknadTable.vedtaksperiodeId
    val soeknadId by VedtaksperiodeSoeknadTable.soeknadId
    val opprettet by VedtaksperiodeSoeknadTable.opprettet
}
