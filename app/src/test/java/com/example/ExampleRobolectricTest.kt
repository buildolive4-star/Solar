package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PlantCategory
import com.example.domain.SolarEngine
import com.example.domain.StudioDesignConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("HelioGrid Studio", appName)
    }

    @Test
    fun `solar engine computes panels, shading, and PM Surya Ghar subsidy`() {
        val config = StudioDesignConfig(
            cityName = "Jaipur",
            category = PlantCategory.RESIDENTIAL,
            roofLengthM = 12.0,
            roofWidthM = 9.0,
            panelWattageW = 540
        )
        val sim = SolarEngine.simulateRoofDesign(config)
        val elec = SolarEngine.computeElectricalDesign(config, sim)
        val fin = SolarEngine.computeFinancialAnalysis(config, sim, elec)

        assertTrue("Expected at least 6 panels on 12x9m roof", sim.totalPanels >= 6)
        assertTrue("Expected positive DC kW", sim.systemDcKw > 3.0)
        assertEquals(78000.0, fin.subsidyOrTaxBenefitInr, 1.0)
        assertTrue("Expected positive 25-yr profit", fin.lifetime25YrNetProfitInr > 0.0)
    }
}
