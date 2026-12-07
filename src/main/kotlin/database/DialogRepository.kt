package no.nav.helsearbeidsgiver.database

import no.nav.helsearbeidsgiver.utils.log.sikkerLogger
import org.jetbrains.exposed.v1.core.between
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.with
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class DialogRepository(
    private val db: Database,
) {
    fun lagreDialogMedTransmission(
        dialogId: UUID,
        sykmeldingId: UUID,
        transmissionId: UUID,
        dokumentId: UUID,
        dokumentType: String,
        relatedTransmissionId: UUID? = null,
    ) {
        try {
            transaction(db) {
                DialogTable.insert {
                    it[id] = dialogId
                    it[this.sykmeldingId] = sykmeldingId
                }

                insertTransmission(dialogId, transmissionId, dokumentId, dokumentType, relatedTransmissionId)
            }
        } catch (e: ExposedSQLException) {
            sikkerLogger().error("Klarte ikke å lagre dialog med transmission for sykmeldingId $sykmeldingId i databasen", e)
            throw e
        }
    }

    fun finnDialogMedSykemeldingId(sykmeldingId: UUID): DialogEntity? =
        transaction(db) {
            DialogEntity
                .find { DialogTable.sykmeldingId eq sykmeldingId }
                .firstOrNull()
        }

    fun oppdaterDialogMedTransmission(
        sykmeldingId: UUID,
        transmissionId: UUID,
        dokumentId: UUID,
        dokumentType: String,
        relatedTransmissionId: UUID? = null,
    ) {
        try {
            transaction(db) {
                val dialogId =
                    DialogTable
                        .selectAll()
                        .where(DialogTable.sykmeldingId eq sykmeldingId)
                        .firstOrNull()
                        ?.get(DialogTable.id)
                        ?.value
                        ?: throw IllegalArgumentException("Dialog med sykmeldingId $sykmeldingId finnes ikke")

                insertTransmission(dialogId, transmissionId, dokumentId, dokumentType, relatedTransmissionId)
            }
        } catch (e: ExposedSQLException) {
            sikkerLogger().error("Klarte ikke å oppdatere dialog med sykmeldingId $sykmeldingId i databasen", e)
            throw e
        }
    }

    private fun insertTransmission(
        dialogId: UUID,
        transmissionId: UUID,
        dokumentId: UUID,
        dokumentType: String,
        relatedTransmissionId: UUID?,
    ) {
        TransmissionTable.insert {
            it[id] = transmissionId
            it[this.dialogId] = dialogId
            it[this.dokumentId] = dokumentId
            it[this.dokumentType] = dokumentType
            it[this.relatedTransmissionId] = relatedTransmissionId
            it[opprettet] = LocalDateTime.now()
        }
    }

    fun hentDialogerOpprettetPaaDag(dag: LocalDate): List<DialogForPatch> =
        transaction(db) {
            DialogEntity
                .find { DialogTable.opprettet.between(dag.atStartOfDay(), dag.endOfDay()) }
                .with(DialogEntity::transmissions)
                .map { dialog ->
                    DialogForPatch(
                        dialogId = dialog.dialogId,
                        transmissions =
                            dialog.transmissions.map { t ->
                                TransmissionForPatch(
                                    transmissionId = t.id.value,
                                    dokumentId = t.dokumentId,
                                    dokumentType = t.dokumentType,
                                )
                            },
                    )
                }
        }

    fun hentTransmissionMedDokumentId(dokumentId: UUID): TransmissionEntity? =
        transaction(db) {
            TransmissionEntity
                .find { TransmissionTable.dokumentId eq dokumentId }
                .firstOrNull()
        }
}

fun LocalDate.endOfDay(): LocalDateTime = this.plusDays(1).atStartOfDay().minusNanos(1)
