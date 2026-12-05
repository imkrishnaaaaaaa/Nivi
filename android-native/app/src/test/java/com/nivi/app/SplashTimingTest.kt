package com.nivi.app

import com.nivi.app.ui.shell.SplashTiming
import com.nivi.app.ui.shell.splashTiming
import com.nivi.app.ui.shell.tieAt
import org.junit.Assert.assertEquals
import org.junit.Test

class SplashTimingTest {
  @Test fun firstOpenTiesThenRunsTheLight() = assertEquals(SplashTiming(1100, 2000, true), splashTiming(signedIn = false, reduced = false))

  @Test fun signedInIsShortWithNoLight() = assertEquals(SplashTiming(600, 1000, false), splashTiming(signedIn = true, reduced = false))

  @Test fun reducedMotionIsStill() = assertEquals(SplashTiming(0, 600, false), splashTiming(signedIn = false, reduced = true))

  // A rotation rebuilds the splash part way through. It must carry on from where it was, not tie again.
  @Test fun carriesOnAfterARotation() = assertEquals(0.5f, tieAt(SplashTiming(600, 1000, false), elapsedMs = 300), 0.001f)

  @Test fun staysTiedOnceDone() = assertEquals(1f, tieAt(SplashTiming(1100, 2000, true), elapsedMs = 1500), 0.001f)

  @Test fun stillMarkIsAlwaysTied() = assertEquals(1f, tieAt(SplashTiming(0, 600, false), elapsedMs = 0), 0.001f)
}
