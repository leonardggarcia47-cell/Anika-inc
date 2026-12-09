package com.example

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.unit.dp
import com.example.ui.components.AnimatedAssetStatusBadge
import com.example.ui.theme.AnikaTheme
import com.example.ui.theme.LocalAnikaBrandColors
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnimatedAssetStatusBadgeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun stagedAndVerifiedBadges_pulseAndScaleOnHover() {
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                val brand = LocalAnikaBrandColors.current
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnimatedAssetStatusBadge(
                        label = "STAGED",
                        accentColor = brand.amber,
                        containerColor = brand.amberContainer,
                        modifier = Modifier.testTag("badge_staged"),
                    )
                    AnimatedAssetStatusBadge(
                        label = "VERIFIED",
                        accentColor = brand.emerald,
                        containerColor = brand.emeraldContainer,
                        modifier = Modifier.testTag("badge_verified"),
                    )
                    AnimatedAssetStatusBadge(
                        label = "ACTIVE",
                        accentColor = brand.cyan,
                        containerColor = brand.cyanContainer,
                        modifier = Modifier.testTag("badge_active"),
                    )
                }
            }
        }

        composeRule.mainClock.advanceTimeBy(600L)

        composeRule.onNodeWithText("STAGED").assertIsDisplayed()
        composeRule.onNodeWithText("VERIFIED").assertIsDisplayed()
        composeRule.onNodeWithText("ACTIVE").assertIsDisplayed()

        // Default unhovered state descriptions on animated Staged & Verified badges
        composeRule.onNodeWithTag("badge_staged")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "STAGED"))
        composeRule.onNodeWithTag("badge_verified")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "VERIFIED"))

        // Hover over STAGED badge and advance spring animation
        composeRule.onNodeWithTag("badge_staged").performMouseInput {
            enter(center)
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("badge_staged")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Hovered STAGED"))

        composeRule.onNodeWithTag("badge_staged").performMouseInput {
            moveTo(androidx.compose.ui.geometry.Offset(-50f, -50f))
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("badge_staged")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "STAGED"))

        // Hover over VERIFIED badge and advance spring animation
        composeRule.onNodeWithTag("badge_verified").performMouseInput {
            enter(center)
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("badge_verified")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Hovered VERIFIED"))

        composeRule.onNodeWithTag("badge_verified").performMouseInput {
            moveTo(androidx.compose.ui.geometry.Offset(-50f, -50f))
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.onNodeWithTag("badge_verified")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "VERIFIED"))
    }
}
