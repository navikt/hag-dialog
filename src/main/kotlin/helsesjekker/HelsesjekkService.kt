package no.nav.helsearbeidsgiver.helsesjekker

import no.nav.helsearbeidsgiver.utils.log.logger
import no.nav.helsearbeidsgiver.utils.log.sikkerLogger
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class HelsesjekkService(
    private val db: Database,
) {
    fun databaseIsAlive(): Boolean =
        try {
            transaction(db) {
                exec("SELECT 1") { rs -> rs.next() }
            } ?: false
        } catch (e: Exception) {
            logger().error("Helsesjekk mot database feilet")
            sikkerLogger().error("Helsesjekk mot database feilet", e)
            false
        }
}
