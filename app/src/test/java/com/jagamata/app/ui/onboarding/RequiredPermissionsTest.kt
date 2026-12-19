package com.jagamata.app.ui.onboarding

import com.jagamata.app.ui.navigation.Routes
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RequiredPermissionsTest {
    private val appRoutes =
        listOf(Routes.BERANDA, Routes.PANTAU_LIVE, Routes.HADIAH, Routes.DASHBOARD, Routes.SETTINGS)

    @Test
    fun satuIzinKurangMemaksaWizardDiSemuaLayarAplikasi() {
        RequiredPermission.entries.forEach { permission ->
            appRoutes.forEach { route ->
                assertTrue("$permission di $route", RequiredPermissions.mustShowWizard(route, setOf(permission)))
            }
        }
    }

    @Test
    fun izinLengkapTidakMengalihkan() {
        appRoutes.forEach { assertFalse(it, RequiredPermissions.mustShowWizard(it, emptySet())) }
    }

    @Test
    fun wizardDanSetupAwalTidakDialihkanAgarTidakLooping() {
        listOf(Routes.SPLASH, Routes.ONBOARDING, Routes.IZIN, Routes.KUNCI).forEach {
            assertFalse(it, RequiredPermissions.mustShowWizard(it, RequiredPermission.entries.toSet()))
        }
    }

    @Test
    fun kalibrasiTidakDialihkanAgarProgresTidakHilang() {
        // B4: izin yang dicabut di tengah kalibrasi tidak boleh membuang progres.
        RequiredPermission.entries.forEach { permission ->
            assertFalse(
                "$permission di kalibrasi",
                RequiredPermissions.mustShowWizard(Routes.KALIBRASI, setOf(permission)),
            )
        }
    }
}
