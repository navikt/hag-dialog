package no.nav.helsearbeidsgiver.database

import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.java.UUIDTable
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDateTime
import java.util.UUID

object DialogTable : UUIDTable("dialog") {
    val sykmeldingId = javaUUID("sykmelding_id")
    val opprettet = datetime("opprettet").clientDefault { LocalDateTime.now() }
}

class DialogEntity(
    id: EntityID<UUID>,
) : Entity<UUID>(id) {
    companion object : EntityClass<UUID, DialogEntity>(DialogTable)

    val dialogId: UUID
        get() = id.value
    val sykmeldingId by DialogTable.sykmeldingId
    val opprettet by DialogTable.opprettet
    val transmissions by TransmissionEntity referrersOn TransmissionTable.dialogId

    fun transmissionByDokumentId(dokumentId: UUID): TransmissionEntity? =
        transaction {
            transmissions.firstOrNull {
                it.dokumentId ==
                    dokumentId
            }
        }

    fun transmissionsByDokumentType(dokumentType: String): List<TransmissionEntity> =
        transaction {
            transmissions.filter { it.dokumentType == dokumentType }
        }
}

data class DialogForPatch(
    val dialogId: UUID,
    val transmissions: List<TransmissionForPatch>,
)

data class TransmissionForPatch(
    val transmissionId: UUID,
    val dokumentId: UUID,
    val dokumentType: String,
)
