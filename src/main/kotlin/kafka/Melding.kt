@file:UseSerializers(LocalDateSerializer::class, UuidSerializer::class)

package no.nav.helsearbeidsgiver.kafka

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers
import no.nav.helsearbeidsgiver.utils.date.tilNorskFormat
import no.nav.helsearbeidsgiver.utils.json.serializer.LocalDateSerializer
import no.nav.helsearbeidsgiver.utils.json.serializer.UuidSerializer
import no.nav.helsearbeidsgiver.utils.wrapper.Orgnr
import java.time.LocalDate
import java.util.UUID

@Serializable
sealed class Melding

@Serializable
@SerialName("Sykmelding")
data class Sykmelding(
    val sykmeldingId: UUID,
    val orgnr: Orgnr,
    val foedselsdato: LocalDate,
    val fulltNavn: String,
    val sykmeldingsperioder: List<Sykmeldingsperiode>,
) : Melding()

@Serializable
@SerialName("Sykepengesoeknad")
data class Sykepengesoeknad(
    val soeknadId: UUID,
    val sykmeldingId: UUID,
    val orgnr: Orgnr,
    val korrigerer: UUID? = null,
) : Melding()

@Serializable
@SerialName("Inntektsmeldingsforespoersel")
data class Inntektsmeldingsforespoersel(
    val forespoerselId: UUID,
    val sykmeldingId: UUID,
    val orgnr: Orgnr,
) : Melding()

@Serializable
@SerialName("UtgaattInntektsmeldingForespoersel")
data class UtgaattInntektsmeldingForespoersel(
    val forespoerselId: UUID,
    val sykmeldingId: UUID,
    val orgnr: Orgnr,
) : Melding()

@Serializable
@SerialName("Refusjon")
data class Refusjon(
    val refusjonUtfallId: UUID,
    val sykmeldingId: UUID,
    val inntektsmeldingId: UUID? = null,
    val orgnr: Orgnr,
    val fom: LocalDate,
    val tom: LocalDate,
    val erRevurdering: Boolean = false,
) : Melding()

@Serializable
data class Sykmeldingsperiode(
    val fom: LocalDate,
    val tom: LocalDate,
)

@Serializable
@SerialName("Inntektsmelding")
data class Inntektsmelding(
    val forespoerselId: UUID,
    val innsendingId: UUID,
    val sykmeldingId: UUID,
    val orgnr: Orgnr,
    val status: Status,
    val kanal: Kanal,
) : Melding() {
    @Serializable
    enum class Status {
        GODKJENT,
        FEILET,
    }

    enum class Kanal {
        NAV_NO,
        HR_SYSTEM_API,
    }
}

fun List<Sykmeldingsperiode>.tilOppsummertPeriode(): String {
    val fom = minOfOrNull { it.fom }?.tilNorskFormat()
    val tom = maxOfOrNull { it.tom }?.tilNorskFormat()
    val ellipse = "(…)".takeIf { size > 1 }

    val periode = listOfNotNull(fom, ellipse, tom).joinToString(separator = " – ")

    return when (size) {
        1 -> {
            "Gjelder sykmeldingsperiode $periode"
        }

        else -> {
            "Gjelder sykmeldingsperioder $periode"
        }
    }
}

fun lagDialogAdditionalInfo(): String =
    """
    *Nav samler nå sykmelding, søknad og inntektsmelding i én felles melding i Altinn-innboksen. Meldingen inneholder alltid sykmelding. Søknad om sykepenger blir tilgjengelig når den ansatte har søkt. Hvis Nav trenger inntektsmelding, vil meldingen også inkludere lenke til innsendingsskjema på nav.no*       
    """.trimIndent()
