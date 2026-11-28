package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.FeedRankingEngine
import com.example.data.model.Post
import com.example.data.model.SafetyValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    assertEquals("NexVerse AI", appName)
  }

  @Test
  fun `safety validator enforces age and ai companionship boundaries`() {
    assertTrue(SafetyValidator.isMinor(birthYear = 2011, currentYear = 2026))
    assertFalse(SafetyValidator.isMinor(birthYear = 2000, currentYear = 2026))
    assertFalse(SafetyValidator.isValidBirthYear(birthYear = 2016, currentYear = 2026))
    assertTrue(SafetyValidator.containsProhibitedAiCompanionship("Create a romantic AI girlfriend"))
    assertFalse(SafetyValidator.containsProhibitedAiCompanionship("Digital concept artist sharing sci-fi art"))
    assertEquals("nova_creator99", SafetyValidator.sanitizeUsername("  Nova Creator!@#99 "))
  }

  @Test
  fun `feed ranking filters blocked and hidden posts and boosts following`() {
    val p1 = Post(id = "p1", userId = "u_followed", caption = "Orbital render", hashtags = listOf("Design"))
    val p2 = Post(id = "p2", userId = "u_other", caption = "Random update", likesCount = 0L)
    val p3 = Post(id = "p3", userId = "u_blocked", caption = "Should not show")
    val p4 = Post(id = "p4", userId = "u_other", caption = "Hidden post")

    val ranked = FeedRankingEngine.rankPosts(
      posts = listOf(p2, p1, p3, p4),
      userInterests = listOf("Design"),
      followingIds = setOf("u_followed"),
      hiddenPostIds = setOf("p4"),
      blockedUserIds = setOf("u_blocked"),
      minorAccount = false,
      chronological = false
    )

    assertEquals(2, ranked.size)
    assertEquals("p1", ranked.first().post.id)
    assertEquals("Following", ranked.first().reasonLabel)
  }
}
