package no.nav.helsearbeidsgiver.database

import no.nav.helsearbeidsgiver.dialogporten.FritakAgpType
import no.nav.helsearbeidsgiver.kafka.FritakKravMelding
import no.nav.helsearbeidsgiver.kafka.GravidKravEndret
import no.nav.helsearbeidsgiver.kafka.GravidKravOpprettet
import no.nav.helsearbeidsgiver.kafka.GravidKravSlettet
import no.nav.helsearbeidsgiver.kafka.KroniskKravEndret
import no.nav.helsearbeidsgiver.kafka.KroniskKravOpprettet
import no.nav.helsearbeidsgiver.kafka.KroniskKravSlettet
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.java.UUIDTable
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.dao.java.UUIDEntity
import org.jetbrains.exposed.v1.dao.java.UUIDEntityClass
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime
import java.util.UUID

object FritakAgpKravTable : UUIDTable("fritakagp_krav", "transmission_id") {
    val dialogId = javaUUID("dialog_id")
    val kravId = javaUUID("krav_id")
    val kravType = enumerationByName<FritakAgpType>("krav_type", 50)
    val fnr = varchar("fnr", 11)
    val orgnr = varchar("orgnr", 9)
    val opprettet = datetime("opprettet").clientDefault { LocalDateTime.now() }
}

class FritakAgpKravEntity(
    id: EntityID<UUID>,
) : UUIDEntity(id) {
    companion object : UUIDEntityClass<FritakAgpKravEntity>(FritakAgpKravTable)

    val transmissionId get() = id.value
    val dialogId by FritakAgpKravTable.dialogId
    val kravId by FritakAgpKravTable.kravId
    val kravType by FritakAgpKravTable.kravType
    val fnr by FritakAgpKravTable.fnr
    val orgnr by FritakAgpKravTable.orgnr
    val opprettet by FritakAgpKravTable.opprettet
}

fun finnTypeForFritakKrav(kravMelding: FritakKravMelding): FritakAgpType =
    when (kravMelding) {
        is GravidKravOpprettet -> FritakAgpType.GRAVID_KRAV_OPPRETTET
        is GravidKravEndret -> FritakAgpType.GRAVID_KRAV_ENDRET
        is GravidKravSlettet -> FritakAgpType.GRAVID_KRAV_SLETTET
        is KroniskKravOpprettet -> FritakAgpType.KRONISK_KRAV_OPPRETTET
        is KroniskKravEndret -> FritakAgpType.KRONISK_KRAV_ENDRET
        is KroniskKravSlettet -> FritakAgpType.KRONISK_KRAV_SLETTET
    }
