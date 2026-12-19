package com.jagamata.app.ui.parent

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.jagamata.app.data.AppDatabase
import com.jagamata.app.ui.theme.JagaMataTheme
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkObject
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Bottom nav harus menempel di dasar layar, baik di layar pendek maupun tinggi. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class BottomNavPinnedTest {
    @get:Rule
    val rule = createComposeRule()

    private lateinit var db: AppDatabase

    /** DB in-memory sinkron: singleton asli akan bocor ke test Robolectric lain. */
    @Before
    fun setUp() {
        db =
            Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java)
                .allowMainThreadQueries()
                .setQueryExecutor { it.run() }
                .setTransactionExecutor { it.run() }
                .build()
        mockkObject(AppDatabase.Companion)
        every { AppDatabase.getInstance(any()) } returns db
    }

    @After
    fun tearDown() {
        unmockkObject(AppDatabase.Companion)
        db.close()
    }

    private fun assertPinned(screen: @Composable () -> Unit) {
        rule.setContent { JagaMataTheme { screen() } }
        val rootBottom = rule.onRoot().getUnclippedBoundsInRoot().bottom
        val label = rule.onNodeWithText("Beranda").getUnclippedBoundsInRoot()
        assertTrue("label ${label.top}, dasar $rootBottom", label.top > rootBottom - 100.dp && label.bottom <= rootBottom)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp")
    fun hadiahLayarPendek() = assertPinned { RewardsScreen() }

    @Test
    @Config(qualifiers = "w411dp-h1400dp")
    fun hadiahLayarTinggi() = assertPinned { RewardsScreen() }
}
