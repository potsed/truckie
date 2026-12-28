package com.truckie1.app.ui

import com.truckie1.flags.FeatureFlags
import com.truckie1.flags.FlagKeys

/**
 * One download acknowledgment, shown once, pointing to the full obligations list.
 *
 * Each pack still contributes its source terms to [OBLIGATIONS_BODY]. The
 * acknowledgment itself stays short. Licenses page stays attribution-only.
 *
 * Gherkin: features/pack_download_terms.feature
 */
enum class PackDownloadKind {
    BRIDGE,
    TOLL,
    ADDRESS,
}

object PackDownloadTermsNoticeCatalog {
    const val FLAG_KEY: String = FlagKeys.PACK_DOWNLOAD_TERMS
    const val DEFAULT_ENABLED: Boolean = true
    const val PERSONAL_USE: String = "This data is for your personal use."
    const val UNDERSTAND_LABEL: String = "I understand"
    const val OBLIGATIONS_LABEL: String = "Legal obligations"
    const val ROUTE: String = "legal_obligations"
    const val TEST_TAG: String = "pack_download_terms_notice"
    const val DISMISS_TEST_TAG: String = "pack_download_terms_notice_dismiss"
    const val OBLIGATIONS_TEST_TAG: String = "pack_download_terms_notice_obligations"
    const val OBLIGATIONS_PAGE_TEST_TAG: String = "legal_obligations_page"
    const val SETTINGS_ENTRY_TAG: String = "settings_legal_obligations_entry"
    const val PREFS_NAME: String = "truckie_pack_download_terms"
    const val KEY_PENDING: String = "pending"
    const val KEY_ACKNOWLEDGED: String = "acknowledged"

    const val ACKNOWLEDGMENT_BODY: String =
        "$PERSONAL_USE Open $OBLIGATIONS_LABEL for the copyright and licence terms that apply."

    fun isEnabled(flags: FeatureFlags): Boolean = flags.isEnabled(FlagKeys.PACK_DOWNLOAD_TERMS)

    fun shouldShow(
        flags: FeatureFlags,
        pending: Boolean,
        acknowledged: Boolean,
    ): Boolean = isEnabled(flags) && pending && !acknowledged

    fun shouldShowSettingsEntry(flags: FeatureFlags): Boolean = isEnabled(flags)

    private fun sourceTerms(packBody: String): String = packBody.lineSequence()
        .dropWhile { line ->
            line.isBlank() ||
                line.endsWith("pack downloaded.") ||
                line == PERSONAL_USE
        }
        .joinToString("\n")
        .trim()

    private val BRIDGE_BODY: String = """
        Low-bridges pack downloaded.
        $PERSONAL_USE

        TMR Structure Clearances in Queensland
        Source: https://www.data.qld.gov.au/dataset/structure-clearances-queensland
        © State of Queensland (Transport and Main Roads), 2025
        Creative Commons Attribution 3.0 Australia — give appropriate credit, provide a link to the licence, and indicate if changes were made.
        https://creativecommons.org/licenses/by/3.0/au/

        Brisbane City Council Road Height Restrictions
        Source: https://data.brisbane.qld.gov.au/explore/dataset/road-restrictions/
        © Brisbane City Council 2021
        CC BY 4.0 — give appropriate credit, provide a link to the licence, and indicate if changes were made.
        https://creativecommons.org/licenses/by/4.0/
        The low clearance height restrictions information given is correct and current to the best of our knowledge, but we do not guarantee accuracy.
        Brisbane City Council does not guarantee that the information posted is always current or correct.
        This data is not and does not purport to be a complete guide – it is a point in time and the data is constantly changing as road works change the clearance under bridges and structures. There may be errors or omissions.
        This information does not provide a permit for over-dimensional vehicles, and does not guarantee a safe route for your vehicle and load.

        Queensland Rail SEQ low rail bridges
        Source: https://www.queenslandrail.com.au/forcustomers/safetysecurity/railbridges
        Copyright of all materials presented on Queensland Rail websites including source codes, content and artwork, except for material produced by others and reproduced with permission, is vested in Queensland Rail.
        Apart from fair dealing for the purposes of private study, research, criticism or review as permitted under Australian copyright legislation no part may be reproduced, modified, stored in a retrieval system, transmitted, broadcasted, published or reused for any commercial purposes whatsoever without the written permission of Queensland Rail first being obtained.

        Transport for NSW State Roads Vertical Clearances
        Source: https://opendata.transport.nsw.gov.au/dataset/nsw-state-roads-vertical-clearances
        © State of New South Wales (Transport for NSW)
        Creative Commons Attribution 4.0 — Transport for NSW is attributed as the source. Do not suggest endorsement.
        https://creativecommons.org/licenses/by/4.0/
        The NSW State Roads Vertical Clearances dataset available on or from this website is intended as a general reference source and provided for information purposes only. Information, data and advice on this website is provided on the basis that site users are responsible for assessing the relevance and accuracy of its content. We make no representations, express or implied, as to the accuracy, currency or usefulness of the content of, or data available, on this site. Transport for NSW and the NSW Government accept no liability to any person for the information, data or advice (or the use of such information, data or advice) which is provided on this website or incorporated into it by reference.

        VicRoads / DTP Height Clearances
        Source: https://services2.arcgis.com/18ajPSI0b3ppsmMt/ArcGIS/rest/services/Height_Clearances/FeatureServer/0
        Acknowledge VicRoads as the copyright owner.
        The material is not modified for use in any way.
        You do not charge anyone for use of the material.
        You gain the permission of any third party that holds copyright in material presented on this website.
        Access to the Application is only provided for your personal use. You may not sell or rebrand information obtained from the Application without VicRoads’ written permission, nor represent that the information is from a source other than VicRoads.
        While VicRoads does its best to update the information in a timely manner, it does not warrant that the information provided by the Application is accurate, current or complete, or suitable for your needs. The presence of a sign posted height clearance at any location must be adhered to and complied with, and overrides those provided in the Application should they differ. If you need to obtain authoritative information about height clearance consult VicRoads.
        To the extent permitted by law, VicRoads excludes liability for any loss (including loss from viruses, or consequential damage) caused by use of or reliance on the Application.
    """.trimIndent()

    private val TOLL_BODY: String = """
        Toll-roads pack downloaded.
        $PERSONAL_USE

        Queensland Department of Transport and Main Roads — Toll roads
        Source: https://www.tmr.qld.gov.au/business-industry/transport-sectors/toll-roads
        © The State of Queensland (Department of Transport and Main Roads) 2010
        Creative Commons Attribution 4.0 — keep the copyright notice and attribute the State of Queensland as the source.
        https://creativecommons.org/licenses/by/4.0/

        Linkt Brisbane (Transurban Queensland)
        Source: https://www.linkt.com.au/brisbane
        Copyright in the material on this website is owned or licensed by Transurban.
        Except where necessary for viewing material on this website on your browser in accordance with these Terms of Use, or as permitted under the Copyright Act 1968 (Cth) or other applicable laws or these Terms of Use, no part of material on this website may be uploaded to a third party, linked to, framed, reproduced, adapted, performed in public, distributed or transmitted in any form by any process without our specific written consent.
        To the maximum extent permitted by law, we make no warranties, guarantees, endorsements or representations about the quality, accuracy, currency or security of this website or the material on it.

        OpenStreetMap
        Source: https://www.openstreetmap.org/copyright
        Credit OpenStreetMap and its contributors.
        Make clear that the data is available under the Open Database License.
        OpenStreetMap is licensed under the Open Database License (ODbL).
        If you alter or build upon OpenStreetMap data, you may distribute the result only under the same license.
        https://www.openstreetmap.org/copyright

        Wikipedia — Toll roads in Australia
        Source: https://en.wikipedia.org/wiki/Toll_roads_in_Australia
        Credit the Wikipedia article authors, including a link to the page.
        Wikipedia text is licensed under Creative Commons Attribution-ShareAlike 4.0.
        If you modify the material, indicate that changes were made and license those changes under the same terms.
        https://creativecommons.org/licenses/by-sa/4.0/
    """.trimIndent()

    private val ADDRESS_BODY: String = """
        Address pack downloaded.
        $PERSONAL_USE

        Geoscape G-NAF
        Source: https://data.gov.au/data/dataset/geocoded-national-address-file-g-naf
        Incorporates or developed using G-NAF © Geoscape Australia licensed by the Commonwealth of Australia under the Open Geo-coded National Address File (G-NAF) End User Licence Agreement.
        Creative Commons Attribution 4.0 International.
        The open G-NAF data must not be used for the generation of an address or the compilation of an address for the sending of mail unless the user has verified that each address to be used for the sending of mail is capable of receiving mail by reference to a secondary source of information.
        End users must only use the data in ways that are consistent with the Australian Privacy Principles issued under the Privacy Act 1988 (Cth).
    """.trimIndent()

    val OBLIGATIONS_BODY: String =
        listOf(
            PERSONAL_USE,
            sourceTerms(BRIDGE_BODY),
            sourceTerms(TOLL_BODY),
            sourceTerms(ADDRESS_BODY),
            AddressPackDownloadNoticeCatalog.BODY,
        ).joinToString("\n\n")
}

interface PackDownloadTermsNoticeStore {
    fun isPending(): Boolean
    fun isAcknowledged(): Boolean
    fun markPending(kind: PackDownloadKind)
    fun acknowledge()
    fun addListener(listener: () -> Unit): () -> Unit
}

/** Unit-test store (no Android SharedPreferences). */
class InMemoryPackDownloadTermsNoticeStore : PackDownloadTermsNoticeStore {
    private var pending = false
    private var acknowledged = false
    private val listeners = mutableListOf<() -> Unit>()

    override fun isPending(): Boolean = pending && !acknowledged

    override fun isAcknowledged(): Boolean = acknowledged

    override fun markPending(kind: PackDownloadKind) {
        if (acknowledged || pending) return
        pending = true
        listeners.toList().forEach { it() }
    }

    override fun acknowledge() {
        if (acknowledged && !pending) return
        pending = false
        acknowledged = true
        listeners.toList().forEach { it() }
    }

    override fun addListener(listener: () -> Unit): () -> Unit {
        listeners.add(listener)
        return { listeners.remove(listener) }
    }
}
