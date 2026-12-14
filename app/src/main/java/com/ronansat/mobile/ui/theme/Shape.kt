package com.ronansat.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Warm Studio shape tokens. Only these three radii are used in the app.
 * Syllabus: Ch6 Material Design theming in Compose
 */

/** Chips, list rows and small controls. */
val RadiusSm = 7.dp

/** Cards, buttons, inputs and panels. */
val Radius = 10.dp

/** Dialogs and bottom sheets only. */
val RadiusLg = 14.dp

/** Shared [Shapes] mapping small, medium and large slots to the token radii. */
val RonanSatShapes = Shapes(
    small = RoundedCornerShape(RadiusSm),
    medium = RoundedCornerShape(Radius),
    large = RoundedCornerShape(RadiusLg),
)
