package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.remote.StoreCatalogLoader
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ElectroHunt", appName)
  }

  @Test
  fun `store catalog json parses all 12 verified stores`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val stores = StoreCatalogLoader(context).loadStores()
    assertEquals(12, stores.size)
    assertTrue(stores.all { it.searchSupported })
    assertTrue(stores.any { it.id == "hdelectronics" })
    assertTrue(stores.any { it.id == "nekhely" && it.websiteUrl == "https://nekhely.store" })
  }
}
