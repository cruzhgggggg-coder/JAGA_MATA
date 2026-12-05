package com.jagamata.app.ui.child

import com.jagamata.app.ui.components.KikoExpression
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Poin 11: mood Kiko Beranda — data murni (ekspresi + kalimat + bobot)
 * dan pemilih kontekstual. Logic tanpa Compose/Android.
 */
class KikoMoodTest {
    @Test
    fun `semua 8 mood punya minimal 2 kalimat`() {
        assertEquals(8, KikoMood.ALL.size)
        for (mood in KikoMood.ALL) {
            assertTrue(
                "${mood.name} harus punya ≥2 kalimat, actual=${mood.sentenceResIds.size}",
                mood.sentenceResIds.size >= 2,
            )
        }
    }

    @Test
    fun `semua 8 ekspresi KikoExpression tercakup tepat sekali`() {
        val expressions = KikoMood.ALL.map { it.expression }.toSet()
        assertEquals(KikoExpression.values().toSet(), expressions)
        assertEquals(8, expressions.size)
    }

    @Test
    fun `malam menaikkan bobot NGANTUK dibanding siang`() {
        val malam = moodWeights(MoodContext(hour = 22, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false))
        val siang = moodWeights(MoodContext(hour = 14, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false))
        assertTrue(
            "NGANTUK malam (${malam[KikoMood.NGANTUK]}) harus > siang (${siang[KikoMood.NGANTUK]})",
            malam.getValue(KikoMood.NGANTUK) > siang.getValue(KikoMood.NGANTUK),
        )
        // Pagi tetap condong SENANG, bukan NGANTUK.
        val pagi = moodWeights(MoodContext(hour = 8, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false))
        assertTrue(pagi.getValue(KikoMood.SENANG) > pagi.getValue(KikoMood.NGANTUK))
    }

    @Test
    fun `pickMood tidak mengembalikan mood yang sama dengan previous`() {
        val random = Random(0)
        val ctx = MoodContext(hour = 12, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false)
        var previous: KikoMood? = null
        repeat(50) {
            val mood = pickMood(ctx, previous, random)
            if (previous != null) {
                assertNotEquals("iterasi $it tidak boleh ulang mood", previous, mood)
            }
            previous = mood
        }
    }

    @Test
    fun `SAFE mendominasi bobot BANGGA`() {
        val weights =
            moodWeights(
                MoodContext(hour = 15, avgStatus = AvgStatus.SAFE, playTimeNearLimit = false, streakUp = false),
            )
        val maxMood = weights.maxBy { it.value }.key
        assertEquals(KikoMood.BANGGA, maxMood)
        // Dominasi ketat: BANGGA > semua mood lain
        val bangga = weights.getValue(KikoMood.BANGGA)
        for ((mood, w) in weights) {
            if (mood != KikoMood.BANGGA) {
                assertTrue("BANGGA($bangga) harus > ${mood.name}($w)", bangga > w)
            }
        }
    }

    @Test
    fun `DANGER mendominasi bobot FOKUS_PENGARIS`() {
        val weights =
            moodWeights(
                MoodContext(hour = 15, avgStatus = AvgStatus.DANGER, playTimeNearLimit = false, streakUp = false),
            )
        val maxMood = weights.maxBy { it.value }.key
        assertEquals(KikoMood.FOKUS_PENGARIS, maxMood)
        val fokus = weights.getValue(KikoMood.FOKUS_PENGARIS)
        for ((mood, w) in weights) {
            if (mood != KikoMood.FOKUS_PENGARIS) {
                assertTrue("FOKUS_PENGARIS($fokus) harus > ${mood.name}($w)", fokus > w)
            }
        }
    }

    @Test
    fun `semua mood tercapai dalam 200 pick dengan berbagai seed`() {
        val contexts =
            listOf(
                MoodContext(hour = 8, avgStatus = AvgStatus.SAFE, playTimeNearLimit = false, streakUp = true),
                MoodContext(hour = 15, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false),
                MoodContext(hour = 22, avgStatus = AvgStatus.DANGER, playTimeNearLimit = true, streakUp = false),
            )
        val seeds = listOf(0L, 1L, 42L, 123L, 999L)
        for (ctx in contexts) {
            for (seed in seeds) {
                val random = Random(seed)
                val seen = mutableSetOf<KikoMood>()
                var previous: KikoMood? = null
                repeat(200) {
                    val mood = pickMood(ctx, previous, random)
                    seen.add(mood)
                    previous = mood
                }
                assertEquals(
                    "ctx=$ctx seed=$seed harus melihat semua mood",
                    KikoMood.ALL.size,
                    seen.size,
                )
            }
        }
    }

    @Test
    fun `pickSentenceIndex SENANG mengikuti jam`() {
        val morning = MoodContext(hour = 7, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false)
        val noon = MoodContext(hour = 13, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false)
        val night = MoodContext(hour = 22, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false)
        assertEquals(0, pickSentenceIndex(KikoMood.SENANG, morning))
        assertEquals(1, pickSentenceIndex(KikoMood.SENANG, noon))
        assertEquals(3, pickSentenceIndex(KikoMood.SENANG, night))
    }

    @Test
    fun `selectKikoMood selalu mengembalikan mood valid`() {
        val moods =
            setOf(
                selectKikoMood(MoodContext(8, AvgStatus.SAFE, false, true)),
                selectKikoMood(MoodContext(22, AvgStatus.DANGER, true, false)),
                selectKikoMood(MoodContext(12, AvgStatus.NONE, false, false)),
            )
        for (mood in moods) {
            assertTrue(mood in KikoMood.ALL)
        }
    }

    @Test
    fun `waktu main dekat batas menaikkan bobot NGANTUK`() {
        val near =
            moodWeights(
                MoodContext(hour = 15, avgStatus = AvgStatus.NONE, playTimeNearLimit = true, streakUp = false),
            )
        val normal =
            moodWeights(
                MoodContext(hour = 15, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false),
            )
        assertTrue(
            near.getValue(KikoMood.NGANTUK) > normal.getValue(KikoMood.NGANTUK),
        )
    }

    @Test
    fun `streak up menaikkan bobot BANGGA`() {
        val withStreak =
            moodWeights(
                MoodContext(hour = 15, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = true),
            )
        val without =
            moodWeights(
                MoodContext(hour = 15, avgStatus = AvgStatus.NONE, playTimeNearLimit = false, streakUp = false),
            )
        assertTrue(
            withStreak.getValue(KikoMood.BANGGA) > without.getValue(KikoMood.BANGGA),
        )
    }
}
