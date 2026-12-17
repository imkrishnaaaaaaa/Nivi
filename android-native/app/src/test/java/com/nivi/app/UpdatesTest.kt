package com.nivi.app

import com.nivi.app.data.Release
import com.nivi.app.data.Updates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
  // Shape copied from the live GitHub reply for the v1.0.0 release, trimmed to the fields the app reads.
  private val live = """
{
 "tag_name": "v1.0.0",
 "html_url": "https://github.com/imkrishnaaaaaaa/Nivi/releases/tag/v1.0.0",
 "draft": false,
 "prerelease": false,
 "body": "**Full Changelog**: https://github.com/imkrishnaaaaaaa/Nivi/commits/v1.0.0",
 "assets": [
  {
   "name": "app-release.apk",
   "content_type": "application/vnd.android.package-archive",
   "browser_download_url": "https://github.com/imkrishnaaaaaaa/Nivi/releases/download/v1.0.0/app-release.apk"
  }
 ]
}
"""

  @Test fun readsVersionAndApkLinkFromLiveReply() {
    val r = Updates.parse(live)!!
    assertEquals("1.0.0", r.version)
    assertEquals("https://github.com/imkrishnaaaaaaa/Nivi/releases/download/v1.0.0/app-release.apk", r.apkUrl)
  }

  // Releases also carry the capture helper. It must never be offered as the Nivi update, even when it is listed first.
  @Test fun skipsTheCaptureHelperApk() {
    val both = live.replace("v1.0.0", "v1.0.5").replace(
      "\"assets\": [",
      "\"assets\": [ {\"name\": \"Nivi-Capture-v1.0.0.apk\", \"browser_download_url\": \"https://x/Nivi-Capture-v1.0.0.apk\"},",
    ).replace("app-release.apk", "Nivi-v1.0.5.apk")
    assertEquals("https://github.com/imkrishnaaaaaaa/Nivi/releases/download/v1.0.5/Nivi-v1.0.5.apk", Updates.parse(both)!!.apkUrl)
  }

  @Test fun readsTheHelperVersionAndLink() {
    val both = live.replace("\"assets\": [",
      "\"assets\": [ {\"name\": \"Nivi-Capture-v1.2.0.apk\", \"browser_download_url\": \"https://x/Nivi-Capture-v1.2.0.apk\"},")
    val r = Updates.parse(both)!!
    assertEquals("1.2.0", r.helperVersion)
    assertEquals("https://x/Nivi-Capture-v1.2.0.apk", r.helperUrl)
    assertNull(Updates.parse(live)!!.helperVersion)
  }

  @Test fun releaseWithOnlyTheHelperIsIgnored() {
    val helperOnly = live.replace("app-release.apk", "Nivi-Capture-v1.0.0.apk")
    assertNull(Updates.parse(helperOnly))
  }

  @Test fun changelogLinkAloneGivesNoNotes() {
    assertEquals("", Updates.parse(live)!!.notes)
  }

  @Test fun releaseWithoutApkYetIsIgnored() {
    // The release page exists a few minutes before the build attaches the APK.
    assertNull(Updates.parse("""{"tag_name":"v1.0.1","body":"","assets":[]}"""))
  }

  @Test fun brokenReplyIsIgnored() {
    assertNull(Updates.parse("<html>rate limited</html>"))
    assertNull(Updates.parse("""{"message":"API rate limit exceeded"}"""))
  }

  @Test fun notesKeepWrittenLinesAndDropLinksAndHeadings() {
    val body = "## What's Changed\r\n* App lock with your phone's screen lock by @someone in https://github.com/x/y/pull/3\r\n- Faster sync\r\n\r\n**Full Changelog**: https://github.com/x/y/compare/v1.0.0...v1.0.1"
    val json = """{"tag_name":"v1.0.1","body":${kotlinx.serialization.json.JsonPrimitive(body)},"assets":[{"name":"Nivi-v1.0.1.apk","browser_download_url":"https://e/Nivi-v1.0.1.apk"}]}"""
    assertEquals("App lock with your phone's screen lock\nFaster sync", Updates.parse(json)!!.notes)
  }

  @Test fun picksTheApkAmongOtherFiles() {
    val json = """{"tag_name":"v1.0.1","assets":[{"name":"notes.txt","browser_download_url":"https://e/notes.txt"},{"name":"Nivi-v1.0.1.apk","browser_download_url":"https://e/Nivi-v1.0.1.apk"}]}"""
    assertEquals("https://e/Nivi-v1.0.1.apk", Updates.parse(json)!!.apkUrl)
  }

  @Test fun newerComparesEachPartAsANumber() {
    assertTrue(Updates.isNewer("1.0.10", "1.0.9"))
    assertTrue(Updates.isNewer("v2.0.0", "1.9.9"))
    assertTrue(Updates.isNewer("1.1.0", "1.0.5"))
  }

  @Test fun sameOrOlderIsNotNewer() {
    assertFalse(Updates.isNewer("1.0.0", "1.0.0"))
    assertFalse(Updates.isNewer("v1.0.0", "1.0.1"))
  }

  @Test fun oddTagIsNeverNewer() {
    assertFalse(Updates.isNewer("nightly", "1.0.0"))
    assertFalse(Updates.isNewer("1.1", "1.0.0"))
  }

  @Test fun pendingUpdateNeedsANewerSavedRelease() {
    val saved = Release("1.0.1", "https://e/a.apk", "")
    assertEquals(saved, Updates.pending(saved, current = "1.0.0"))
    assertNull(Updates.pending(saved, current = "1.0.1"))
    assertNull(Updates.pending(null, current = "1.0.0"))
  }
}
