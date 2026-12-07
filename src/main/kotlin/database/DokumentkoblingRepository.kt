package no.nav.helsearbeidsgiver.database

import dokumentkobling.ForespoerselSendt
import dokumentkobling.ForespoerselUtgaatt
import dokumentkobling.InnsendingType
import dokumentkobling.InntektsmeldingAvvist
import dokumentkobling.InntektsmeldingGodkjent
import dokumentkobling.Refusjon
import dokumentkobling.Status
import dokumentkobling.Sykepengesoeknad
import dokumentkobling.Sykmelding
import dokumentkobling.VedtaksperiodeSoeknadKobling
import no.nav.helsearbeidsgiver.utils.log.sikkerLogger
import no.nav.helsearbeidsgiver.utils.wrapper.Orgnr
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.core.innerJoin
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.exceptions.ExposedSQLException
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.andWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.time.LocalDateTime
import java.util.UUID
import kotlin.random.Random

const val REFUSJON_VENTEGRENSE_SEKUNDER = 600L

class DokumentkoblingRepository(
    private val db: Database,
    private val maksAntallPerHenting: Int,
) {
    fun opprettSykmelding(sykmelding: Sykmelding) =
        try {
            transaction(db) {
                SykmeldingTable.insert {
                    it[id] = sykmelding.sykmeldingId
                    it[SykmeldingTable.status] = Status.MOTTATT
                    it[SykmeldingTable.data] = sykmelding
                }
            }
        } catch (e: ExposedSQLException) {
            sikkerLogger().error("Klarte ikke å opprette sykmelding med id ${sykmelding.sykmeldingId} i databasen", e)
            throw e
        }

    fun hentSykmeldingEntitet(sykmeldingId: UUID): SykmeldingEntity? =
        transaction(db) {
            SykmeldingEntity.findById(sykmeldingId)
        }

    fun opprettSykepengesoeknad(soeknad: Sykepengesoeknad) =
        try {
            transaction(db) {
                SykepengesoeknadTable.insert {
                    it[id] = soeknad.soeknadId
                    it[SykepengesoeknadTable.sykmeldingId] = soeknad.sykmeldingId
                    it[SykepengesoeknadTable.orgnr] = soeknad.orgnr.verdi
                    it[SykepengesoeknadTable.korrigerer] = soeknad.korrigerer
                    it[SykepengesoeknadTable.status] = Status.MOTTATT
                }
            }
        } catch (e: ExposedSQLException) {
            sikkerLogger().error("Klarte ikke å opprette sykepengesoeknad med id ${soeknad.soeknadId} i databasen", e)
            throw e
        }

    fun henteSykemeldingerMedStatusMottatt(): List<Sykmelding> =
        transaction(db) {
            SykmeldingEntity
                .find { SykmeldingTable.status eq Status.MOTTATT }
                .orderBy(SykmeldingTable.opprettet to SortOrder.ASC)
                .limit(maksAntallPerHenting)
                .map { it.data }
        }

    fun henteSykepengeSoeknaderMedStatusMottattPartisjonertTilfeldig(): List<Sykepengesoeknad> =
        transaction(db) {
            val alleSykmeldingIder =
                SykepengesoeknadTable
                    .select(SykepengesoeknadTable.sykmeldingId)
                    .where { SykepengesoeknadTable.status eq Status.MOTTATT }
                    .map { it[SykepengesoeknadTable.sykmeldingId] }

            if (alleSykmeldingIder.isEmpty()) return@transaction emptyList()

            val antallPartisjoner = maxOf(1, alleSykmeldingIder.size / maksAntallPerHenting)
            val valgtPartisjon = Random.nextInt(antallPartisjoner)

            val valgteSykmeldingIder =
                alleSykmeldingIder.filter {
                    Math.floorMod(it.hashCode(), antallPartisjoner) == valgtPartisjon
                }

            SykepengesoeknadEntity
                .find {
                    (SykepengesoeknadTable.status eq Status.MOTTATT) and
                        (SykepengesoeknadTable.sykmeldingId inList valgteSykmeldingIder)
                }.orderBy(SykepengesoeknadTable.opprettet to SortOrder.ASC)
                .map {
                    Sykepengesoeknad(
                        soeknadId = it.id.value,
                        sykmeldingId = it.sykmeldingId,
                        orgnr = Orgnr(it.orgnr),
                        korrigerer = it.korrigerer,
                    )
                }
        }

    fun settSykmeldingerMedStatusMottattTilTidsavbrutt(tidsavbruddgrense: LocalDateTime): Int =
        transaction(db) {
            SykmeldingTable.update(
                where = {
                    (SykmeldingTable.status eq Status.MOTTATT) and
                        (SykmeldingTable.opprettet less tidsavbruddgrense)
                },
            ) {
                it[status] = Status.TIDSAVBRUTT
            }
        }

    fun settSykepengeSoeknaderMedStatusMottattTilTidsavbrutt(tidsavbruddgrense: LocalDateTime): Int =
        transaction(db) {
            SykepengesoeknadTable.update(
                where = {
                    (SykepengesoeknadTable.status eq Status.MOTTATT) and
                        (SykepengesoeknadTable.opprettet less tidsavbruddgrense)
                },
            ) {
                it[status] = Status.TIDSAVBRUTT
            }
        }

    fun settForespoerslerMedStatusMottattTilTidsavbrutt(tidsavbruddgrense: LocalDateTime): Int =
        transaction(db) {
            ForespoerselTable.update(
                where = {
                    (ForespoerselTable.status eq Status.MOTTATT) and
                        (ForespoerselTable.opprettet less tidsavbruddgrense)
                },
            ) {
                it[status] = Status.TIDSAVBRUTT
            }
        }

    fun settInntektsmeldingerMedStatusMottattTilTidsavbrutt(tidsavbruddgrense: LocalDateTime): Int =
        transaction(db) {
            InntektsmeldingTable.update(
                where = {
                    (InntektsmeldingTable.status eq Status.MOTTATT) and
                        (InntektsmeldingTable.opprettet less tidsavbruddgrense)
                },
            ) {
                it[status] = Status.TIDSAVBRUTT
            }
        }

    fun settSykmeldingJobbTilBehandlet(sykmeldingId: UUID): Unit =
        transaction(db) {
            SykmeldingTable.update({ SykmeldingTable.id eq sykmeldingId }) {
                it[SykmeldingTable.status] = Status.BEHANDLET
            }
        }

    fun settSykepengeSoeknadJobbTilBehandlet(soeknadId: UUID): Unit =
        transaction(db) {
            SykepengesoeknadTable.update({ SykepengesoeknadTable.id eq soeknadId }) {
                it[SykepengesoeknadTable.status] = Status.BEHANDLET
            }
        }

    fun settForespoerselJobbTilBehandlet(forespoerselId: UUID): Unit =
        transaction(db) {
            ForespoerselTable.update({ ForespoerselTable.forespoerselId eq forespoerselId }) {
                it[ForespoerselTable.status] = Status.BEHANDLET
            }
        }

    fun opprettVedtaksperiodeSoeknadKobling(vedtaksperiodeSoeknad: VedtaksperiodeSoeknadKobling) =

        try {
            transaction(db) {
                val eksisterendeKobling =
                    VedtaksperiodeSoeknadEntity.find {
                        (VedtaksperiodeSoeknadTable.vedtaksperiodeId eq vedtaksperiodeSoeknad.vedtaksperiodeId) and
                            (VedtaksperiodeSoeknadTable.soeknadId eq vedtaksperiodeSoeknad.soeknadId)
                    }
                if (eksisterendeKobling.empty()) {
                    VedtaksperiodeSoeknadTable.insert {
                        it[vedtaksperiodeId] = vedtaksperiodeSoeknad.vedtaksperiodeId
                        it[soeknadId] = vedtaksperiodeSoeknad.soeknadId
                    }
                }
            }
        } catch (e: ExposedSQLException) {
            sikkerLogger().error(
                "Klarte ikke å opprette vedtaksperiode_soeknad kobling mellom v: ${vedtaksperiodeSoeknad.vedtaksperiodeId} <-> s: ${vedtaksperiodeSoeknad.soeknadId} i databasen",
                e,
            )
            throw e
        }

    fun opprettForespoerselSendt(forespoerselSendt: ForespoerselSendt) {
        opprettForespoersel(
            forespoerselId = forespoerselSendt.forespoerselId,
            vedtaksperiodeId = forespoerselSendt.vedtaksperiodeId,
            ForespoerselStatus.SENDT,
        )
    }

    fun opprettForespoerselUtgaatt(forespoerselUtgaatt: ForespoerselUtgaatt) {
        opprettForespoersel(
            forespoerselId = forespoerselUtgaatt.forespoerselId,
            vedtaksperiodeId = forespoerselUtgaatt.vedtaksperiodeId,
            ForespoerselStatus.UTGAATT,
        )
    }

    fun opprettForespoersel(
        forespoerselId: UUID,
        vedtaksperiodeId: UUID,
        forespoerselStatus: ForespoerselStatus,
    ) {
        try {
            transaction(db) {
                ForespoerselTable.insert {
                    it[ForespoerselTable.forespoerselId] = forespoerselId
                    it[ForespoerselTable.vedtaksperiodeId] = vedtaksperiodeId
                    it[ForespoerselTable.status] = Status.MOTTATT
                    it[ForespoerselTable.forespoerselStatus] = forespoerselStatus
                }
            }
        } catch (e: ExposedSQLException) {
            sikkerLogger().error("Klarte ikke å opprette forespørsel sendt med id $forespoerselId i databasen", e)
            throw e
        }
    }

    fun hentForespoerselSykmeldingKoblinger(): List<ForespoerselSykmeldingKobling> =
        hentForespoerselSykmeldingKoblinger(status = Status.MOTTATT)

    fun hentKoblingerMedForespoerselId(forespoerselId: UUID): List<ForespoerselSykmeldingKobling> =
        hentForespoerselSykmeldingKoblinger(forespoerselId = forespoerselId)

    private fun hentForespoerselSykmeldingKoblinger(
        forespoerselId: UUID? = null,
        status: Status? = null,
    ): List<ForespoerselSykmeldingKobling> =
        transaction(db) {
            ForespoerselTable
                .innerJoin(
                    VedtaksperiodeSoeknadTable,
                    { ForespoerselTable.vedtaksperiodeId },
                    { VedtaksperiodeSoeknadTable.vedtaksperiodeId },
                ).innerJoin(
                    SykepengesoeknadTable,
                    { VedtaksperiodeSoeknadTable.soeknadId },
                    { SykepengesoeknadTable.soeknadId },
                ).innerJoin(
                    SykmeldingTable,
                    { SykepengesoeknadTable.sykmeldingId },
                    { SykmeldingTable.sykmeldingId },
                ).selectAll()
                .orderBy(ForespoerselTable.opprettet to SortOrder.ASC)
                .apply {
                    forespoerselId?.let { andWhere { ForespoerselTable.forespoerselId eq it } }
                    status?.let { andWhere { ForespoerselTable.status eq it } }
                }.limit(maksAntallPerHenting)
                .map {
                    ForespoerselSykmeldingKobling(
                        forespoerselId = it[ForespoerselTable.forespoerselId],
                        forespoerselStatus = it[ForespoerselTable.forespoerselStatus],
                        forespoerselOpprettet = it[ForespoerselTable.opprettet],
                        vedtaksperiodeId = it[VedtaksperiodeSoeknadTable.vedtaksperiodeId],
                        soeknadId = it[SykepengesoeknadTable.id].value,
                        sykmeldingId = it[SykmeldingTable.id].value,
                        sykmeldingOpprettet = it[SykmeldingTable.opprettet],
                        sykmeldingStatus = it[SykmeldingTable.status],
                        soeknadStatus = it[SykepengesoeknadTable.status],
                        forespoerselJobbStatus = it[ForespoerselTable.status],
                    )
                }
        }

    data class ForespoerselSykmeldingKobling(
        val forespoerselId: UUID,
        val forespoerselStatus: ForespoerselStatus,
        val forespoerselOpprettet: LocalDateTime,
        val vedtaksperiodeId: UUID,
        val soeknadId: UUID,
        val sykmeldingId: UUID,
        val sykmeldingOpprettet: LocalDateTime,
        val sykmeldingStatus: Status,
        val soeknadStatus: Status,
        val forespoerselJobbStatus: Status,
    )

    fun opprettInntektmeldingGodkjent(inntektsmeldingGodkjent: InntektsmeldingGodkjent) {
        transaction(db) {
            InntektsmeldingTable.insert {
                it[id] = inntektsmeldingGodkjent.inntektsmeldingId
                it[InntektsmeldingTable.forespoerselId] = inntektsmeldingGodkjent.forespoerselId
                it[InntektsmeldingTable.vedtaksperiodeId] = inntektsmeldingGodkjent.vedtaksperiodeId
                it[InntektsmeldingTable.status] = Status.MOTTATT
                it[InntektsmeldingTable.inntektsmeldingStatus] = InntektsmeldingStatus.GODKJENT
                it[InntektsmeldingTable.innsendingType] = inntektsmeldingGodkjent.innsendingType
            }
        }
    }

    fun opprettInntektmeldingAvvist(inntektsmeldingAvvist: InntektsmeldingAvvist) {
        transaction(db) {
            InntektsmeldingTable.insert {
                it[id] = inntektsmeldingAvvist.inntektsmeldingId
                it[InntektsmeldingTable.forespoerselId] = inntektsmeldingAvvist.forespoerselId
                it[InntektsmeldingTable.vedtaksperiodeId] = inntektsmeldingAvvist.vedtaksperiodeId
                it[InntektsmeldingTable.status] = Status.MOTTATT
                it[InntektsmeldingTable.inntektsmeldingStatus] = InntektsmeldingStatus.AVVIST
                it[InntektsmeldingTable.innsendingType] = InnsendingType.FORESPURT_EKSTERN
            }
        }
    }

    data class InntektsmeldingResultat(
        val inntektsmeldingId: UUID,
        val forespoerselId: UUID,
        val vedtaksperiodeId: UUID,
        val inntektsmeldingStatus: InntektsmeldingStatus,
        val innsendingType: InnsendingType,
    )

    fun hentInntektsmeldingerMedStatusMottatt(): List<InntektsmeldingResultat> =
        transaction(db) {
            InntektsmeldingEntity
                .find { InntektsmeldingTable.status eq Status.MOTTATT }
                .orderBy(InntektsmeldingTable.opprettet to SortOrder.ASC)
                .limit(maksAntallPerHenting)
                .map {
                    InntektsmeldingResultat(
                        inntektsmeldingId = it.id.value,
                        forespoerselId = it.forespoerselId,
                        vedtaksperiodeId = it.vedtaksperiodeId,
                        inntektsmeldingStatus = it.inntektsmeldingStatus,
                        innsendingType = it.innsendingType,
                    )
                }
        }

    fun settInntektsmeldingJobbTilBehandlet(inntektsmeldingId: UUID): Unit =
        transaction(db) {
            InntektsmeldingTable.update({ InntektsmeldingTable.id eq inntektsmeldingId }) {
                it[InntektsmeldingTable.status] = Status.BEHANDLET
            }
        }

    fun hentSykepengesoeknadMedId(soeknadId: UUID): SykepengesoeknadEntity? =
        transaction(db) {
            SykepengesoeknadEntity.findById(soeknadId)
        }

    fun hentSykepengesoeknad(
        soeknadId: UUID,
        sykmeldingId: UUID,
    ): SykepengesoeknadEntity? =
        transaction(db) {
            SykepengesoeknadEntity
                .find {
                    (SykepengesoeknadTable.id eq soeknadId) and
                        (SykepengesoeknadTable.sykmeldingId eq sykmeldingId)
                }.firstOrNull()
        }

    fun hentVedtaksperiodeSoeknadKobling(
        vedtaksperiodeId: UUID,
        soeknadId: UUID,
    ): VedtaksperiodeSoeknadEntity? =
        transaction(db) {
            VedtaksperiodeSoeknadEntity
                .find {
                    (VedtaksperiodeSoeknadTable.vedtaksperiodeId eq vedtaksperiodeId) and
                        (VedtaksperiodeSoeknadTable.soeknadId eq soeknadId)
                }.firstOrNull()
        }

    fun hentForespoerselMedStatus(
        forespoerselId: UUID,
        forespoerselStatus: ForespoerselStatus,
    ): ForespoerselEntity? =
        transaction {
            ForespoerselEntity
                .find {
                    (ForespoerselTable.forespoerselId eq forespoerselId) and
                        (ForespoerselTable.forespoerselStatus eq forespoerselStatus)
                }.firstOrNull()
        }

    fun hentInntektsmelding(inntektsmeldingId: UUID): InntektsmeldingEntity? =
        transaction {
            InntektsmeldingEntity
                .findById(inntektsmeldingId)
        }

    fun opprettRefusjon(refusjon: Refusjon) =
        try {
            transaction(db) {
                RefusjonTable.insert {
                    it[id] = refusjon.refusjonUtfallId
                    it[RefusjonTable.sykmeldingId] = refusjon.sykmeldingId
                    it[RefusjonTable.inntektsmeldingId] = refusjon.inntektsmeldingId
                    it[RefusjonTable.orgnr] = refusjon.orgnr.verdi
                    it[RefusjonTable.fom] = refusjon.fom
                    it[RefusjonTable.tom] = refusjon.tom
                    it[RefusjonTable.erRevurdering] = refusjon.erRevurdering
                    it[RefusjonTable.status] = Status.MOTTATT
                }
            }
        } catch (e: ExposedSQLException) {
            sikkerLogger().error("Klarte ikke å opprette refusjon med id ${refusjon.refusjonUtfallId} i databasen", e)
            throw e
        }

    fun hentRefusjon(refusjonUtfallId: UUID): RefusjonEntity? =
        transaction(db) {
            RefusjonEntity.findById(refusjonUtfallId)
        }

    fun hentRefusjonKlareForBehandling(): List<Refusjon> =
        transaction(db) {
            RefusjonEntity
                .find { RefusjonTable.status eq Status.MOTTATT }
                .orderBy(RefusjonTable.opprettet to SortOrder.ASC)
                .limit(maksAntallPerHenting)
                .filter { it.erKlarForBehandling() }
                .map {
                    Refusjon(
                        refusjonUtfallId = it.refusjonUtfallId,
                        sykmeldingId = it.sykmeldingId,
                        inntektsmeldingId = it.inntektsmeldingId,
                        orgnr = Orgnr(it.orgnr),
                        fom = it.fom,
                        tom = it.tom,
                        erRevurdering = it.erRevurdering,
                    )
                }
        }

    internal fun RefusjonEntity.erKlarForBehandling(ventegrenseSekunder: Long = REFUSJON_VENTEGRENSE_SEKUNDER): Boolean {
        val inntektsmeldingErBehandlet =
            inntektsmeldingId
                ?.let { hentInntektsmelding(it) }
                ?.status == Status.BEHANDLET
        val ventetidErUtloept = opprettet.plusSeconds(ventegrenseSekunder) < LocalDateTime.now()

        return inntektsmeldingErBehandlet || ventetidErUtloept
    }

    fun settRefusjonJobbTilBehandlet(refusjonUtfallId: UUID) {
        transaction(db) {
            RefusjonTable.update({ RefusjonTable.id eq refusjonUtfallId }) {
                it[status] = Status.BEHANDLET
            }
        }
    }

    fun settRefusjonMedStatusMottattTilTidsavbrutt(tidsavbruddgrense: LocalDateTime): Int =
        transaction(db) {
            RefusjonTable.update(
                where = {
                    (RefusjonTable.status eq Status.MOTTATT) and
                        (RefusjonTable.opprettet less tidsavbruddgrense)
                },
            ) {
                it[status] = Status.TIDSAVBRUTT
            }
        }
}
