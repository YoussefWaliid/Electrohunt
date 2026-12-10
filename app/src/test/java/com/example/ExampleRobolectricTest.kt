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
    assertEquals("ElectroCompare", appName)
  }

  @Test
  fun `store catalog json parses all Egyptian stores`() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val stores = StoreCatalogLoader(context).loadStores()
    assertTrue(stores.size >= 18)
    assertTrue(stores.any { it.id == "microohm" })
    assertTrue(stores.any { it.id == "nekhely" && !it.searchSupported })
  }
}
