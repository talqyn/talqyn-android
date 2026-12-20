package com.talqyn.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEqualTo
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.talqyn.consultant.TalqynPriceFormatter
import com.talqyn.consultant.TalqynUiStrings
import com.talqyn.sdk.TalqynProduct
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// Tall enough for two groups of cards: a card off the screen is clipped and has no bounds.
@Config(qualifiers = "w360dp-h1400dp")
class RatingLineTests {
    @get:Rule
    val compose = createComposeRule()

    private val price = TalqynPriceFormatter.Tenge

    private fun plain(id: Long, cost: Double) = TalqynProduct(talqynId = id, title = "Product $id", price = cost)

    private fun rated(id: Long, cost: Double) = plain(id, cost).copy(rating = 4.3, reviewsCount = 41)

    @Composable
    private fun Cards(content: @Composable () -> Unit) {
        ProvideTalqyn(TalqynTheme.Default, TalqynUiStrings.En, price, TalqynUrlImageLoader.Shared) {
            Column(Modifier.verticalScroll(rememberScrollState())) { content() }
        }
    }

    // A card takes the tap, and a clickable merges what it holds: its texts are in the unmerged tree.
    private fun top(text: String): Dp {
        val bounds = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()
        // A node clipped away measures as nothing, and two of them would compare equal.
        assertTrue("\"$text\" is off the screen", bounds.bottom > bounds.top)
        return bounds.top
    }

    private fun titleToPrice(id: Long, cost: Double): Dp = top(price.format(cost)) - top("Product $id")

    @Test
    fun aProductWithoutARatingIsNotMarkedAsUnreviewed() {
        val products = listOf(
            TalqynProduct(talqynId = 1, title = "Product 1"),
            TalqynProduct(talqynId = 2, title = "Product 2", rating = 4.5),
            TalqynProduct(talqynId = 3, title = "Product 3", reviewsCount = 12),
            TalqynProduct(talqynId = 4, title = "Product 4", rating = 0.0, reviewsCount = 7),
            TalqynProduct(talqynId = 5, title = "Product 5", rating = 4.8, reviewsCount = 213),
        )
        compose.setContent {
            Cards {
                TalqynCitedCards(products) {}
                Box(Modifier.width(300.dp)) { TalqynCitedCards(products.take(2)) {} }
                TalqynProductSections(listOf(TalqynProductSection("More", products.subList(2, 4)))) {}
            }
        }
        compose.onNodeWithText("No reviews", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("(12)", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("(7)", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("(213)", useUnmergedTree = true).assertExists()
    }

    @Test
    fun aRowWithoutARatingGivesTheLineBack() {
        compose.setContent {
            Cards {
                TalqynCitedCards(listOf(rated(1, 100.0))) {}
                TalqynCitedCards(listOf(plain(2, 200.0))) {}
            }
        }
        assertTrue("the row without a rating kept the line", titleToPrice(2, 200.0) < titleToPrice(1, 100.0) - 10.dp)
    }

    @Test
    fun aTileWithoutARatingKeepsItsSize() {
        compose.setContent {
            Cards {
                Box(Modifier.width(300.dp)) { TalqynCitedCards(listOf(rated(1, 100.0), plain(2, 200.0))) {} }
                TalqynProductSections(listOf(TalqynProductSection("More", listOf(rated(3, 300.0), plain(4, 400.0))))) {}
            }
        }
        top(price.format(200.0)).assertIsEqualTo(top(price.format(100.0)), "the price of the pair tile without a rating")
        top(price.format(400.0)).assertIsEqualTo(top(price.format(300.0)), "the price of the carousel tile without a rating")
    }
}
