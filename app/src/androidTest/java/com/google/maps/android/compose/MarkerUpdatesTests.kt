package com.google.maps.android.compose

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class MarkerUpdatesTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * This test demonstrates the recomposition skipping problem that `update()` solves.
     *
     * This test WILL FAIL if MarkerImpl uses `set(title)`.
     * This test WILL PASS if MarkerImpl uses `update(title)`.
     */
    @Test
    fun testMarkerPropertyUpdatesWhenParentRecomposes() {
        val titlePrefix = mutableStateOf("Count")
        val counter = mutableStateOf(0)

        lateinit var markerState: MarkerState
        var capturedMarker: Marker? = null

        composeTestRule.setContent {
            GoogleMap(
                cameraPositionState = rememberCameraPositionState {
                    this.position = CameraPosition.fromLatLngZoom(LatLng(0.0, 0.0), 10f)
                }
            ) {
                val state = rememberMarkerState()
                markerState = state

                Marker(
                    state = state,
                    title = "${titlePrefix.value}: ${counter.value}",
                    onInfoWindowClose = { marker ->
                        capturedMarker = marker
                    }
                )
            }
        }

        // Trigger the callback to capture the marker instance.
        composeTestRule.runOnUiThread {
            markerState.showInfoWindow()
            markerState.hideInfoWindow()
        }
        composeTestRule.waitForIdle()

        // Assert that we captured the marker. This can be on the test thread.
        assertThat(capturedMarker).isNotNull()

        // Must be done on the main UI thread.
        composeTestRule.runOnUiThread {
            assertThat(capturedMarker!!.title).isEqualTo("Count: 0")
        }

        // Change state to force recomposition.
        counter.value = 1
        composeTestRule.waitForIdle()

        // Accessing the property again must also be on the UI thread.
        composeTestRule.runOnUiThread {
            assertThat(capturedMarker!!.title).isEqualTo("Count: 1")
        }
    }
}
