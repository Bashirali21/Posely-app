package com.posely.data.templates.data

import com.posely.data.templates.domain.model.TemplateCatalog
import com.posely.data.templates.domain.model.forYouFeed
import com.posely.data.templates.domain.model.spreadStyles
import com.posely.data.templates.domain.model.TextInput
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Reads the real remote_config/for_you.json and checks how the app builds and uses it. */
class ForYouTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val forYou: ForYouDto = json.decodeFromString(File("../../remote_config/for_you.json").readText())
    private val catalog = TemplateCatalog().withForYou(forYou)

    @Test
    fun forYouIsSelfContainedAndKeepsTheRankedOrder() {
        val list = catalog.forYouTemplates()
        assertEquals(forYou.items.map { it.id }, list.map { it.id })
        assertTrue(list.all { it.imageUrl.startsWith("https://") && it.guidance!!.isNotBlank() })
        assertNotNull("detail screen can open it", catalog.find(list.first().id))
    }

    @Test
    fun onlyYearAndNameStylesHaveATextBox() {
        val withBox = forYou.styles.filterValues { it.textInput != null }.keys
        assertEquals(setOf("genz_3d_poster", "bw_poster"), withBox)
        assertEquals(withBox, catalog.forYouTemplates().filter { it.textInput != null }.map { id -> forYou.items.first { it.id == id.id }.style }.toSet())
    }

    @Test
    fun guidanceIsCommonRulesPlusStylePlusPose() {
        val t = catalog.forYouTemplates().first { it.id == "fy_dark_crow_3_w" }
        val g = t.guidance!!
        assertTrue(g.startsWith(forYou.rules.getValue("swap").trim()))
        assertTrue(g.contains("crow"))
        assertTrue(g.contains("Pose and framing for this version"))
        assertNull("no text box for a normal style", t.textInput)
    }

    @Test
    fun yearTemplateShowsABoxAndPutsTheYearInThePrompt() {
        val t = catalog.forYouTemplates().first { it.textInput?.kind == "year" }
        val prompt = DefaultGenerationRepository.buildPrompt(t, "2001")
        assertTrue(prompt.contains("read exactly 2001"))
        assertFalse(prompt.contains("{text}"))
    }

    @Test
    fun itemsWithoutAPictureOrStyleAreSkipped() {
        val broken = ForYouDto(
            rules = mapOf("swap" to "c"),
            styles = mapOf("s" to ForYouStyleDto(mode = "swap", guidance = "g")),
            items = listOf(ForYouItemDto("a", scene = "", style = "s"), ForYouItemDto("b", scene = "https://x/y.jpg", style = "nope"), ForYouItemDto("c", scene = "https://x/z.jpg", style = "s")),
        )
        assertEquals(listOf("c"), TemplateCatalog().withForYou(broken).forYouTemplates().map { it.id })
    }

    @Test
    fun textRules() {
        val year = TextInput("year", "l", "h", 4)
        val name = TextInput("name", "l", "h", 16)
        assertTrue(TextCheck.accepts(year, "2003"))
        assertFalse(TextCheck.accepts(year, "20x3"))
        assertFalse(TextCheck.accepts(year, "1850"))
        assertFalse(TextCheck.accepts(year, ""))
        assertTrue(TextCheck.accepts(name, "Alex"))
        assertTrue(TextCheck.accepts(name, "Anne-Marie"))
        assertFalse("blocked word", TextCheck.accepts(name, "Naked"))
        assertFalse("digits in a name", TextCheck.accepts(name, "Al3x"))
        assertFalse("too long", TextCheck.accepts(name, "A".repeat(17)))
        assertTrue("no box means no text", TextCheck.accepts(null, ""))
        assertFalse("text without a box is rejected", TextCheck.accepts(null, "hello"))
    }

    @Test
    fun everyStyleHasAModeAndEffectStylesUseTheEffectRules() {
        assertTrue(forYou.styles.values.all { it.mode == "swap" || it.mode == "effect" })
        assertTrue(forYou.styles.values.any { it.mode == "effect" })
        val effect = catalog.forYouTemplates().first { it.mode == "effect" }
        assertTrue(effect.guidance!!.startsWith(forYou.rules.getValue("effect").trim()))
        val swap = catalog.forYouTemplates().first { it.mode == "swap" }
        assertTrue(swap.guidance!!.startsWith(forYou.rules.getValue("swap").trim()))
    }

    @Test
    fun everyStyleHasAtLeastOneImage() {
        val perStyle = catalog.forYouTemplates().groupBy { it.styleId }
        assertEquals(forYou.styles.keys, perStyle.keys)
        assertTrue(perStyle.values.all { it.isNotEmpty() })
    }

    @Test
    fun feedNeverRepeatsAStyleAndKeepsSimilarLooksApart() {
        val unpinned = catalog.forYouTemplates().filter { it.pin == null }
        val feed = unpinned.spreadStyles()
        assertEquals("nothing is lost", unpinned.map { it.id }.toSet(), feed.map { it.id }.toSet())
        assertEquals(feed.size, feed.map { it.id }.toSet().size)
        feed.zipWithNext().forEach { (a, b) ->
            assertTrue("same style back to back: ${a.id} ${b.id}", a.styleId != b.styleId)
            assertTrue("same look family back to back: ${a.id} ${b.id}", a.groupId != b.groupId)
        }
        // the same style comes back only after several others (at least 2 even where few styles are left)
        feed.forEachIndexed { i, t ->
            val next = feed.indexOfFirst { it.styleId == t.styleId && feed.indexOf(it) > i }
            if (next >= 0) assertTrue("${t.styleId} returns after only ${next - i - 1}", next - i - 1 >= 2)
        }
    }

    @Test
    fun noGenderIsFavouredInTheFirstScreens() {
        val firstTwelve = catalog.forYouTemplates().spreadStyles().take(12)
        val women = firstTwelve.count { it.gender == "w" }
        assertTrue("women=$women of 12", women in 4..8)
    }

    @Test
    fun feedIsTheSameEveryTime() {
        assertEquals(catalog.forYouTemplates().spreadStyles().map { it.id }, catalog.forYouTemplates().spreadStyles().map { it.id })
    }

    @Test
    fun guidanceNeverMentionsPicturesTheModelDoesNotGet() {
        val all = forYou.rules.values + forYou.styles.values.map { it.guidance }
        all.forEach { assertFalse("mentions Image 1/2: $it", Regex("Image \\d").containsMatchIn(it)) }
    }

    @Test
    fun unchangedOutputIsDetectedButRecolouredOneIsNot() {
        val photo = IntArray(24 * 32) { i -> 0xFF000000.toInt() or (((i * 7) % 200 + 20) shl 16) or (((i * 3) % 200 + 20) shl 8) or ((i % 200) + 20) }
        val slightlyNoisy = IntArray(photo.size) { i -> photo[i] + (if (i % 2 == 0) 2 else -2) }
        val blackAndWhite = IntArray(photo.size) { i -> val g = (((photo[i] shr 16) and 0xFF) + ((photo[i] shr 8) and 0xFF) + (photo[i] and 0xFF)) / 3; 0xFF000000.toInt() or (g shl 16) or (g shl 8) or g }
        val different = IntArray(photo.size) { i -> photo[photo.size - 1 - i] }
        assertTrue(ImageDiff.meanAbsDiff(photo, slightlyNoisy) < ImageDiff.SAME_BELOW)
        assertTrue(ImageDiff.meanAbsDiff(photo, blackAndWhite) > ImageDiff.SAME_BELOW)
        assertTrue(ImageDiff.meanAbsDiff(photo, different) > ImageDiff.SAME_BELOW)
    }

    private val legacy: LegacyGuidanceDto =
        json.decodeFromString(File("src/main/assets/template_guidance.json").readText())

    @Test
    fun everyOlderTemplateGetsABundledLookSoOnlyTheUsersPhotoIsSent() {
        val catalogJson: CatalogDto = json.decodeFromString(File("../../remote_config/templates.json").readText())
        val older = catalogJson.toDomain().withLegacyGuidance(legacy)
        val all = older.categories.flatMap { it.templates }
        assertTrue(all.size > 150)
        val without = all.filter { it.guidance == null }.map { it.id }
        assertTrue("templates without a bundled look: $without", without.isEmpty())
        assertTrue(all.all { it.mode == "swap" || it.mode == "effect" })
        assertTrue("some older templates are effects", all.any { it.mode == "effect" })
    }

    @Test
    fun bundledLooksNeverMentionPicturesTheModelDoesNotGet() {
        val all = legacy.rules.values + legacy.templates.values.map { it.guidance }
        all.forEach { assertFalse("mentions Image 1/2: $it", Regex("Image \\d").containsMatchIn(it)) }
    }

    @Test
    fun aTemplateWithItsOwnGuidanceIsLeftAlone() {
        val own = com.posely.data.templates.domain.model.Template("tt_80s_studio_m", "x", "n", "m", "u", guidance = "mine")
        val cat = TemplateCatalog(listOf(com.posely.data.templates.domain.model.TemplateCategory("x", "X", listOf(own)))).withLegacyGuidance(legacy)
        assertEquals("mine", cat.find("tt_80s_studio_m")!!.guidance)
    }

    @Test
    fun feedIsTheRankedListFollowedByEveryOtherTemplateShuffled() {
        val older = (1..30).map { com.posely.data.templates.domain.model.Template("old_$it", "x", "n$it", "m", "u") }
        val cat = TemplateCatalog(listOf(com.posely.data.templates.domain.model.TemplateCategory("x", "X", older))).let { c ->
            c.withForYou(forYou).copy(categories = c.categories)
        }
        val feed = cat.forYouFeed(seed = 7)
        val ranked = cat.forYouTemplates()
        assertEquals("the For you list leads", ranked.map { it.id }.toSet(), feed.take(ranked.size).map { it.id }.toSet())
        assertEquals("then every other template", older.map { it.id }.toSet(), feed.drop(ranked.size).map { it.id }.toSet())
        assertEquals("no duplicates", feed.size, feed.map { it.id }.toSet().size)
        assertEquals("same seed, same order", feed.map { it.id }, cat.forYouFeed(7).map { it.id })
        assertTrue("another seed shuffles the tail differently", feed.map { it.id } != cat.forYouFeed(8).map { it.id })
    }

    @Test
    fun feedWithoutForYouIsEverythingShuffled() {
        val all = (1..20).map { com.posely.data.templates.domain.model.Template("t_$it", "x", "n", "m", "u") }
        val feed = TemplateCatalog(listOf(com.posely.data.templates.domain.model.TemplateCategory("x", "X", all))).forYouFeed(3)
        assertEquals(all.map { it.id }.toSet(), feed.map { it.id }.toSet())
    }

    @Test
    fun pinnedTemplatesLeadTheFeedInExactlyTheirOrder() {
        val pinned = forYou.items.filter { it.pin != null }.sortedBy { it.pin }.map { it.id }
        val feed = catalog.forYouFeed(seed = 7).map { it.id }
        assertTrue(pinned.isNotEmpty())
        assertEquals(pinned, feed.take(pinned.size))
        assertEquals(feed.size, feed.toSet().size)
    }
}
