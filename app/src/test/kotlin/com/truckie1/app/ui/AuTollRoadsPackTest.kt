package com.truckie1.app.ui

import com.truckie1.flags.FlagKeys
import com.truckie1.flags.LocalFeatureFlags
import com.truckie1.profiles.Vehicle
import com.truckie1.routing.TollPreference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * Gherkin: features/au_toll_roads_pack.feature — AU toll pack + fee extras.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AuTollRoadsPackTest {

    @Test
    fun flagDefaultsOnAndRemoteManifestReady() {
        assertEquals("ff_au_toll_roads_pack", FlagKeys.AU_TOLL_ROADS_PACK)
        assertEquals("ff_au_toll_roads_pack", AuTollRoadsPack.FLAG_KEY)
        assertTrue(AuTollRoadsPack.DEFAULT_ENABLED)
        assertTrue(TollRoadCatalog.DEFAULT_ENABLED)
        assertEquals("0.1.1-sample", AuTollRoadsPack.BOOTSTRAP_VERSION)
        assertEquals("0.1.0", AuTollRoadsPack.REMOTE_VERSION)
        assertTrue(AuTollRoadsPack.DOWNLOAD_URL.startsWith("https://"))
        assertTrue(AuTollRoadsPack.DOWNLOAD_URL.contains("au-toll-roads-0.1.0.json"))
        val remote = AuTollRoadsPack.remoteManifest()
        assertEquals("AU", remote.region)
        assertEquals("au-toll-roads", remote.pack)
        assertEquals(AuTollRoadsPack.DOWNLOAD_URL, remote.downloadUrl)
        assertTrue(
            TollRoadPackVersions.isNewer(
                AuTollRoadsPack.REMOTE_VERSION,
                AuTollRoadsPack.BOOTSTRAP_VERSION,
            ),
        )
    }

    @Test
    fun downloaderIsNoOpWhenFlagOff() {
        val flags = LocalFeatureFlags()
        assertFalse(AuTollRoadsPack.isEnabled(flags))
        assertSame(NoOpTollRoadPackDownloader, AuTollRoadsPack.downloaderFor(flags))
    }

    @Test
    fun downloaderIsHttpsWhenFlagOn() {
        val flags = LocalFeatureFlags(mapOf(FlagKeys.AU_TOLL_ROADS_PACK to true))
        assertTrue(AuTollRoadsPack.isEnabled(flags))
        assertTrue(AuTollRoadsPack.downloaderFor(flags) is UrlTollRoadPackDownloader)
    }

    @Test
    fun bundledPackParsesRoadsFeesAndVideoMatchingProvenance() {
        val context = RuntimeEnvironment.getApplication()
        val json = context.assets.open(AuTollRoadsPack.ASSET_PATH)
            .bufferedReader()
            .use { it.readText() }
        val pack = TollRoadPackJson.parse(json)
        assertEquals("au-toll-roads", pack.manifest.pack)
        assertEquals("0.1.1-sample", pack.manifest.version)
        assertTrue(pack.roads.size >= 7)
        assertTrue(pack.roads.any { it.id == "qld-gateway-motorway" })
        assertTrue(pack.roads.any { it.id == "qld-clem7" })
        // Toowoomba lives in the same national pack — not a separate region pack.
        assertTrue(pack.roads.any { it.id == "qld-toowoomba-bypass" })
        assertTrue(pack.manifest.coverage!!.contains("national", ignoreCase = true))

        val linkt = pack.operators.single { it.id == "linkt-qld" }
        val video = linkt.adminFees.single { it.type == "video_matching" }
        assertEquals(0.55, video.amountAud!!, 0.0)
        assertEquals("electronic_tag_not_detected", video.appliesWhen)
        assertTrue(video.source.url.contains("linkt.com.au"))
        assertTrue(
            linkt.adminFees.any { it.type == "toll_invoice_user_admin" && it.amountAud == 10.81 },
        )
        assertTrue(
            linkt.adminFees.any { it.type == "demand_notice_admin" && it.amountAud == 30.28 },
        )

        val murarrie = pack.roads
            .single { it.id == "qld-gateway-motorway" }
            .tollPoints
            .single { it.id == "murarrie" }
        val hcv = murarrie.fees.single {
            it.vehicleClass == "class_4_hcv" && it.period == "all_day"
        }
        assertEquals(20.74, hcv.amountAud!!, 0.0)
        assertTrue(hcv.source.url.contains("linkt.com.au"))
        assertTrue(murarrie.fees.any { it.vehicleClass == "class_2_car" })

        val airport = pack.roads.single { it.id == "qld-airportlink-m7" }
        val videoEx = video.exceptions.single { it.roadId == airport.id }
        assertEquals("per_trip", videoEx.unit)

        pack.roads.forEach { road ->
            assertTrue(road.positions.isNotEmpty())
            road.positions.forEach { pos ->
                assertTrue(pos.latitude < 0)
                assertTrue(pos.longitude > 140)
            }
            road.tollPoints.forEach { tp ->
                tp.fees.forEach { fee ->
                    assertTrue(fee.source.name.isNotBlank())
                    assertTrue(fee.source.url.startsWith("https://"))
                    assertTrue(fee.source.retrievedAt.isNotBlank())
                }
            }
        }
    }

    @Test
    fun loadActiveIsLocalFirstAndRefreshOnlyWhenNewer() {
        val context = RuntimeEnvironment.getApplication()
        val cacheDir = File(context.filesDir, "toll_pack_test_${System.nanoTime()}")
        val counting = CountingTollRoadPackDownloader(NoOpTollRoadPackDownloader)
        val repo = CachedTollRoadPackRepository(
            context = context,
            downloader = counting,
            cacheDir = cacheDir,
        )
        val first = repo.loadActive()
        assertEquals(0, counting.downloadCount)
        assertEquals(AuTollRoadsPack.BOOTSTRAP_VERSION, first.manifest.version)
        assertEquals(TollRoadPackSource.BUNDLED_SAMPLE, first.source)
        assertTrue(first.roads.any { it.state == "QLD" })

        val second = repo.loadActive()
        assertEquals(0, counting.downloadCount)
        assertEquals(TollRoadPackSource.CACHE, second.source)

        // Same/older -sample stamp must not fetch (published non-sample would).
        val unchanged = repo.refresh(
            AuTollRoadsPack.bootstrapManifest().copy(version = "0.0.1-sample"),
        )
        assertTrue(
            "expected Unchanged, got $unchanged",
            unchanged is TollRoadPackRefreshResult.Unchanged,
        )
        assertEquals(0, counting.downloadCount)

        val payload = TollRoadPackJson.toJson(
            first.copy(
                manifest = first.manifest.copy(version = "0.1.0"),
            ),
        ).toByteArray()
        val countingRefresh = CountingTollRoadPackDownloader(
            FixedPayloadTollRoadPackDownloader(payload),
        )
        val repo2 = CachedTollRoadPackRepository(
            context = context,
            downloader = countingRefresh,
            cacheDir = cacheDir,
        )
        val updated = repo2.refresh(
            AuTollRoadsPack.remoteManifest().copy(downloadUrl = "https://example.test/pack.json"),
        )
        assertTrue(updated is TollRoadPackRefreshResult.Updated)
        assertEquals(1, countingRefresh.downloadCount)
        assertEquals("0.1.0", repo2.cachedVersion())

        val after = repo2.loadActive()
        assertEquals(1, countingRefresh.downloadCount)
        assertEquals("0.1.0", after.manifest.version)
    }

    @Test
    fun allowSomeCandidatesExposeStableRoadIds() {
        val context = RuntimeEnvironment.getApplication()
        val repo = CachedTollRoadPackRepository(
            context = context,
            cacheDir = File(context.filesDir, "toll_allow_${System.nanoTime()}"),
        )
        val pack = repo.loadActive()
        val flagsOn = LocalFeatureFlags(mapOf(FlagKeys.AU_TOLL_ROADS_PACK to true))
        val candidates = TollRoadCatalog.allowSomeCandidates(flagsOn, pack)
        assertTrue(candidates.size >= 7)
        assertTrue(candidates.any { it.id == "qld-gateway-motorway" && it.name.contains("Gateway") })
        assertEquals(TollPreference.ALLOW_SOME, TollRoadCatalog.routingPreferenceUntilAllowlist())
        assertTrue(TollRoadCatalog.allowSomeUsesSoftValhallaUntilAllowlist)

        val flagsOff = LocalFeatureFlags()
        assertTrue(TollRoadCatalog.allowSomeCandidates(flagsOff, pack).isEmpty())
    }

    @Test
    fun vehicleElectronicTollTagSerialOmitsVideoMatchingExtra() {
        val context = RuntimeEnvironment.getApplication()
        val pack = CachedTollRoadPackRepository(
            context = context,
            cacheDir = File(context.filesDir, "toll_fee_${System.nanoTime()}"),
        ).loadActive()

        val withoutTag = TollRoadFeePolicy.estimatePassage(
            pack = pack,
            roadId = "qld-gateway-motorway",
            tollPointId = "murarrie",
            vehicleClass = TollRoadFeePolicy.VEHICLE_CLASS_HCV,
            electronicTollTagSerial = null,
        )
        assertEquals(20.74, withoutTag.items.single { it.type == "toll" }.amountAud, 0.0)
        assertEquals(
            0.55,
            withoutTag.items.single { it.type == TollRoadFeePolicy.VIDEO_MATCHING }.amountAud,
            0.0,
        )
        assertEquals(21.29, withoutTag.totalAud, 0.001)
        assertFalse(withoutTag.hasLinkedElectronicTollTag)

        val withTag = TollRoadFeePolicy.estimatePassage(
            pack = pack,
            roadId = "qld-gateway-motorway",
            tollPointId = "murarrie",
            vehicleClass = TollRoadFeePolicy.VEHICLE_CLASS_HCV,
            electronicTollTagSerial = "ABCD123456",
        )
        assertEquals(1, withTag.items.size)
        assertEquals("toll", withTag.items.single().type)
        assertEquals(20.74, withTag.totalAud, 0.0)
        assertFalse(withTag.items.any { it.type == TollRoadFeePolicy.VIDEO_MATCHING })
        assertTrue(withTag.hasLinkedElectronicTollTag)
        assertEquals("ABCD123456", withTag.electronicTollTagSerial)
    }

    @Test
    fun urlDownloaderRequiresHttps() {
        val downloader = UrlTollRoadPackDownloader()
        val fail = downloader.download(
            TollRoadPackManifest(
                region = "AU",
                pack = "au-toll-roads",
                version = "0.1.0",
                downloadUrl = "http://insecure.example/pack.json",
            ),
        )
        assertTrue(fail.isFailure)
    }

    @Test
    fun lifecycleIsLocalFirst() {
        assertTrue(TollRoadPackLifecycle.IS_LOCAL_FIRST)
        assertFalse(TollRoadPackLifecycle.LOAD_ACTIVE_USES_NETWORK)
        assertTrue(TollRoadPackLifecycle.REFRESH_ONLY_WHEN_VERSION_NEWER)
    }

    @Test
    fun bundledPackPicksTwoOfficialPointsOnlyWhenGeometrySupportsThem() {
        val pack = bundledPack()
        fun endpoints(tollPointId: String): TollDetourEndpoints? {
            pack.roads.forEach { road ->
                val point = road.tollPoints.firstOrNull { it.id == tollPointId } ?: return@forEach
                return AllowSomeTollDetourPolicy.endpoints(road, point)
            }
            return null
        }
        listOf(
            "kuraby-compton-road",
            "clem7",
            "go-between-bridge",
            "legacy-way",
            "bowen-hills-kedron-or-toombul",
            "kedron-toombul",
        ).forEach { tollPointId ->
            assertTrue(endpoints(tollPointId) != null)
        }
        listOf("murarrie", "loganlea", "heathwood", "paradise-road", "toowoomba-bypass")
            .forEach { tollPointId ->
                assertTrue(endpoints(tollPointId) == null)
            }

        val rows = allowSomeRows(pack)
        fun distance(tollPointId: String) = rows.single { it.tollPointId == tollPointId }.distanceLabel
        pack.roads.flatMap { it.tollPoints }.forEach { point ->
            assertEquals(AllowSomeTollListCatalog.UNAVAILABLE, distance(point.id))
        }

        val hcv = pack.roads.single { it.id == "qld-toowoomba-bypass" }
            .tollPoints.single()
            .fees.single { it.vehicleClass == "class_4_hcv" }
        assertEquals(28.62, hcv.amountAud!!, 0.0)
        assertEquals("$28.62", rows.single { it.tollPointId == "toowoomba-bypass" }.priceLabel)
    }

    private fun bundledPack(): TollRoadPack {
        val json = RuntimeEnvironment.getApplication().assets.open(AuTollRoadsPack.ASSET_PATH)
            .bufferedReader()
            .use { it.readText() }
        return TollRoadPackJson.parse(json)
    }

    private fun allowSomeRows(pack: TollRoadPack) = AllowSomeTollListCatalog.rows(
        flags = LocalFeatureFlags(
            mapOf(
                FlagKeys.TOLLS to true,
                FlagKeys.AU_TOLL_ROADS_PACK to true,
            ),
        ),
        preference = TollPreference.ALLOW_SOME,
        pack = pack,
        vehicle = Vehicle(
            rego = "ABC123",
            nickname = "Rigid HCV",
            vehicleType = "Rigid",
            make = "Hino",
            model = "500",
            year = 2024,
            heightM = 3.5,
            widthM = 2.5,
            lengthM = 8.0,
            massT = 8.0,
            tareT = 5.0,
            gvmT = 12.0,
            gcmT = 18.0,
            axleCount = 2,
        ),
    )
}
