package com.nivi.app

import com.nivi.app.ui.components.popScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PopScaleTest {
  @Test fun hiddenUntilTheLineReachesTheDot() = assertEquals(0f, popScale(0.49f, 0.5f), 0.0001f)

  @Test fun restsAtFullSizeOnceDone() = assertEquals(1f, popScale(1f, 0.5f), 0.0001f)

  @Test fun overshootsOnTheWay() = assertTrue(popScale(0.5f + 0.18f * 0.6f, 0.5f) > 1.05f)
}
