package no.nav.helsearbeidsgiver.utils

import no.nav.helsearbeidsgiver.kafka.Refusjon
import no.nav.helsearbeidsgiver.utils.date.tilNorskFormat

const val REFUSJON_TITTEL = "Refusjon av sykepenger"

fun Refusjon.tittelMedPeriodeFomOgTom(): String =
    REFUSJON_TITTEL + " ${fom.tilNorskFormat()} – ${tom.tilNorskFormat()}" + if (erRevurdering) " (revurdering)" else ""
