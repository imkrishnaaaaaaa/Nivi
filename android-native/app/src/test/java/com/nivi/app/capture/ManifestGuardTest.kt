package com.nivi.app.capture

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.io.File

/**
 * Play Protect blocks a sideloaded app that asks for these. Only the capture helper may hold them,
 * or every Nivi update could be refused on install.
 */
class ManifestGuardTest {
  private val blocked = listOf(
    "android.permission.RECEIVE_SMS", "android.permission.READ_SMS", "android.permission.RECEIVE_MMS",
    "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE", "android.permission.BIND_ACCESSIBILITY_SERVICE",
  )

  // The merged manifest also has what libraries add. It exists once the app has been built.
  private fun manifests(): List<File> {
    val merged = File("build/intermediates").takeIf { it.isDirectory }?.walkTopDown()
      ?.filter { it.name == "AndroidManifest.xml" && it.path.contains("merged_manifest") }?.toList().orEmpty()
    return listOf(File("src/main/AndroidManifest.xml")) + merged
  }

  @Test fun niviNeverAsksForBlockedPermissions() {
    manifests().forEach { f -> blocked.forEach { p -> assertThat(f.readText()).doesNotContain(p) } }
  }

  @Test fun niviCanReadTheHelper() {
    assertThat(File("src/main/AndroidManifest.xml").readText()).contains("com.nivi.permission.READ_CAPTURES")
  }
}
