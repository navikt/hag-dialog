package kafka

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import no.nav.helsearbeidsgiver.kafka.Sykmeldingsperiode
import no.nav.helsearbeidsgiver.kafka.tilOppsummertPeriode
import no.nav.helsearbeidsgiver.utils.test.date.august
import no.nav.helsearbeidsgiver.utils.test.date.juli
import no.nav.helsearbeidsgiver.utils.test.date.september

class SykmeldingsperiodeTest :
    FunSpec({
        context(List<Sykmeldingsperiode>::tilOppsummertPeriode.name) {

            test("enkeltperiode") {
                val periode =
                    listOf(
                        Sykmeldingsperiode(7.juli, 12.august),
                    )

                periode.tilOppsummertPeriode() shouldBe "Gjelder sykmeldingsperiode 07.07.2018 – 12.08.2018"
            }

            test("flere perioder") {
                val perioder =
                    listOf(
                        Sykmeldingsperiode(14.juli, 28.juli),
                        Sykmeldingsperiode(3.august, 20.august),
                    )

                perioder.tilOppsummertPeriode() shouldBe "Gjelder sykmeldingsperioder 14.07.2018 – (…) – 20.08.2018"
            }

            test("flere perioder, usortert") {
                val perioder =
                    listOf(
                        Sykmeldingsperiode(9.september, 17.september),
                        Sykmeldingsperiode(11.august, 19.august),
                    )

                perioder.tilOppsummertPeriode() shouldBe "Gjelder sykmeldingsperioder 11.08.2018 – (…) – 17.09.2018"
            }

            test("flere perioder, fullstendig overlapp (skal ikke skje)") {
                val perioder =
                    listOf(
                        Sykmeldingsperiode(25.august, 30.september),
                        Sykmeldingsperiode(5.september, 23.september),
                    )

                perioder.tilOppsummertPeriode() shouldBe "Gjelder sykmeldingsperioder 25.08.2018 – (…) – 30.09.2018"
            }
        }
    })
