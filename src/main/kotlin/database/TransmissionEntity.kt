package no.nav.helsearbeidsgiver.database

import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.java.UUIDTable
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.dao.Entity
import org.jetbrains.exposed.v1.dao.EntityClass
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime
import java.util.UUID

object TransmissionTable : UUIDTable("transmission") {
    val dialogId = reference("dialog_id", DialogTable)
    val dokumentId = javaUUID("dokument_id")
    val dokumentType = varchar("dokument_type", 50)
    val relatedTransmissionId = javaUUID("related_transmission_id").nullable()
    val opprettet = datetime("opprettet").clientDefault { LocalDateTime.now() }
}

class TransmissionEntity(
    id: EntityID<UUID>,
) : Entity<UUID>(id) {
    companion object : EntityClass<UUID, TransmissionEntity>(TransmissionTable)

    val transmissionId: UUID get() = id.value
    val dialog by DialogEntity referencedOn TransmissionTable.dialogId
    val dokumentId by TransmissionTable.dokumentId
    val dokumentType by TransmissionTable.dokumentType
    val relatedTransmissionId by TransmissionTable.relatedTransmissionId
    val opprettet by TransmissionTable.opprettet
}
