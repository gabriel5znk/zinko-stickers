package com.stickerforge.app.model

data class CropParameters(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationDegrees: Float = 0f,
    val viewportSizePx: Float = 512f,
    val cropLeft: Float = 0f,
    val cropTop: Float = 0f,
    val cropRight: Float = 1f,
    val cropBottom: Float = 1f,
    val removeBackground: Boolean = false,
    val bgRemovalTolerance: Int = 32
) {
    val hasManualRectCrop: Boolean
        get() = cropLeft > 0.005f || cropTop > 0.005f || cropRight < 0.995f || cropBottom < 0.995f

    val hasAnyTransformOrCrop: Boolean
        get() = scale != 1f || offsetX != 0f || offsetY != 0f || rotationDegrees != 0f || hasManualRectCrop || removeBackground
}
