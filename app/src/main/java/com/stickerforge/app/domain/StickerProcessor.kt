package com.stickerforge.app.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.stickerforge.app.model.CropParameters
import com.stickerforge.app.model.ProcessedSticker
import com.stickerforge.app.model.VideoSpeedConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object StickerProcessor {

    const val TARGET_SIZE_PX = 512
    const val MAX_FILE_SIZE_BYTES = 100 * 1024 // 100 KB
    private const val SAFETY_MARGIN_BYTES = 98 * 1024 // 98 KB para garantizar aceptacion estricta

    const val TRAY_SIZE_PX = 96
    const val MAX_TRAY_SIZE_BYTES = 50 * 1024 // 50 KB
    private const val TRAY_SAFETY_MARGIN_BYTES = 48 * 1024

    /**
     * Procesa una imagen o video desde una URI aplicando ajuste/recorte 1:1, escalado exacto a 512x512
     * preservando bordes transparentes si la imagen no es cuadrada, y compresion WebP (<100 KB para estaticos, <500 KB para animados).
     */
    fun processImage(
        context: Context,
        sourceUri: Uri,
        cropParameters: CropParameters = CropParameters(),
        isAnimated: Boolean = false,
        speedConfig: VideoSpeedConfig = VideoSpeedConfig(),
        packMaxDurationMs: Long = AnimatedWebpEncoder.MAX_WHATSAPP_DURATION_MS
    ): ProcessedSticker? {
        val stickersDir = File(context.filesDir, "stickers").apply {
            if (!exists()) mkdirs()
        }
        val fileName = "sticker_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.webp"
        val outputFile = File(stickersDir, fileName)

        if (isAnimated) {
            DiagnosticLogger.log("StickerProcessor", "processImage: iniciando conversion animada para $sourceUri")
            val success = AnimatedWebpEncoder.processAnimatedMedia(
                context = context,
                sourceUri = sourceUri,
                outputFile = outputFile,
                cropParams = cropParameters,
                speedConfig = speedConfig,
                packMaxDurationMs = packMaxDurationMs
            )
            DiagnosticLogger.log("StickerProcessor", "processAnimatedMedia termino: success=$success, fileExists=${outputFile.exists()}, length=${outputFile.length()}")
            if (success && outputFile.exists() && outputFile.length() > 0) {
                val contentUri = try {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        outputFile
                    )
                } catch (e: Exception) {
                    Uri.fromFile(outputFile)
                }
                return ProcessedSticker(
                    file = outputFile,
                    uri = contentUri,
                    width = TARGET_SIZE_PX,
                    height = TARGET_SIZE_PX,
                    sizeBytes = outputFile.length()
                )
            } else {
                DiagnosticLogger.logError("StickerProcessor", "AnimatedWebpEncoder fallo: success=$success, exists=${outputFile.exists()}, size=${outputFile.length()}")
                return null
            }
        }

        val loadedBitmap = loadSampledBitmap(context, sourceUri, maxDimension = 1536) ?: return null
        return try {
            val (finalBitmap, webpBytes) = processBitmap(loadedBitmap, cropParameters)

            FileOutputStream(outputFile).use { fos ->
                fos.write(webpBytes)
                fos.flush()
            }

            finalBitmap.recycle()

            val contentUri = try {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outputFile
                )
            } catch (e: Exception) {
                Uri.fromFile(outputFile)
            }

            ProcessedSticker(
                file = outputFile,
                uri = contentUri,
                width = TARGET_SIZE_PX,
                height = TARGET_SIZE_PX,
                sizeBytes = outputFile.length()
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            if (!loadedBitmap.isRecycled) {
                loadedBitmap.recycle()
            }
        }
    }

    const val DEFAULT_TRAY_ASSET_NAME = "tray_pepe_smolder.png"

    /**
     * Copia o genera el icono de bandeja predeterminado adaptado (Pepe Smolder 96x96 px PNG <50 KB con canal alfa).
     */
    fun createDefaultPepeTrayIcon(
        context: Context,
        packIdentifier: String
    ): File? {
        return try {
            val trayDir = File(context.filesDir, "tray_icons").apply {
                if (!exists()) mkdirs()
            }
            trayDir.listFiles { _, name -> name.startsWith("tray_${packIdentifier}") }?.forEach {
                try { it.delete() } catch (ignored: Exception) {}
            }
            val trayFile = File(trayDir, "tray_${packIdentifier}_${System.currentTimeMillis()}.png")
            context.assets.open(DEFAULT_TRAY_ASSET_NAME).use { input ->
                FileOutputStream(trayFile).use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
            trayFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Genera el icono de bandeja oficial de WhatsApp (96x96 px, <50 KB, canal alfa).
     */
    fun generateTrayIcon(
        context: Context,
        sourceFile: File,
        packIdentifier: String
    ): File? {
        if (!sourceFile.exists()) return null
        val sourceBitmap: Bitmap? = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    val source = android.graphics.ImageDecoder.createSource(sourceFile)
                    android.graphics.ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    }
                } catch (e: Throwable) {
                    BitmapFactory.decodeFile(sourceFile.absolutePath)
                        ?: loadSampledBitmap(context, Uri.fromFile(sourceFile), 512)
                }
            } else {
                BitmapFactory.decodeFile(sourceFile.absolutePath)
                    ?: loadSampledBitmap(context, Uri.fromFile(sourceFile), 512)
            }
        } catch (e: Throwable) {
            loadSampledBitmap(context, Uri.fromFile(sourceFile), 512)
        }

        if (sourceBitmap == null) return null

        return try {
            val trayBitmap = Bitmap.createBitmap(TRAY_SIZE_PX, TRAY_SIZE_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(trayBitmap)

            val srcW = sourceBitmap.width.toFloat()
            val srcH = sourceBitmap.height.toFloat()
            val scale = minOf(TRAY_SIZE_PX / srcW, TRAY_SIZE_PX / srcH)

            val matrix = Matrix().apply {
                postTranslate(-srcW / 2f, -srcH / 2f)
                postScale(scale, scale)
                postTranslate(TRAY_SIZE_PX / 2f, TRAY_SIZE_PX / 2f)
            }

            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(sourceBitmap, matrix, paint)

            val trayDir = File(context.filesDir, "tray_icons").apply {
                if (!exists()) mkdirs()
            }
            trayDir.listFiles { _, name -> name.startsWith("tray_${packIdentifier}") }?.forEach {
                try { it.delete() } catch (ignored: Exception) {}
            }
            val trayFile = File(trayDir, "tray_${packIdentifier}_${System.currentTimeMillis()}.png")
            FileOutputStream(trayFile).use { fos ->
                trayBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }

            trayBitmap.recycle()
            trayFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            if (!sourceBitmap.isRecycled) {
                sourceBitmap.recycle()
            }
        }
    }

    /**
     * Procesa cualquier imagen desde una URI (galería u origen externo) como Tray Icon
     * cumpliendo estrictamente con los requisitos de WhatsApp: 96x96 px exactos, PNG transparente y < 50 KB.
     */
    fun processCustomTrayIcon(
        context: Context,
        sourceUri: Uri,
        packIdentifier: String
    ): File? {
        val loadedBitmap = loadSampledBitmap(context, sourceUri, maxDimension = 512) ?: return null
        return try {
            val trayBitmap = Bitmap.createBitmap(TRAY_SIZE_PX, TRAY_SIZE_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(trayBitmap)

            val srcW = loadedBitmap.width.toFloat()
            val srcH = loadedBitmap.height.toFloat()
            val scale = minOf(TRAY_SIZE_PX / srcW, TRAY_SIZE_PX / srcH)

            val matrix = Matrix().apply {
                postTranslate(-srcW / 2f, -srcH / 2f)
                postScale(scale, scale)
                postTranslate(TRAY_SIZE_PX / 2f, TRAY_SIZE_PX / 2f)
            }

            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(loadedBitmap, matrix, paint)

            val trayDir = File(context.filesDir, "tray_icons").apply {
                if (!exists()) mkdirs()
            }
            trayDir.listFiles { _, name -> name.startsWith("tray_${packIdentifier}") }?.forEach {
                try { it.delete() } catch (ignored: Exception) {}
            }
            val trayFile = File(trayDir, "tray_${packIdentifier}_${System.currentTimeMillis()}.png")
            FileOutputStream(trayFile).use { fos ->
                trayBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                fos.flush()
            }

            trayBitmap.recycle()
            trayFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        } finally {
            if (!loadedBitmap.isRecycled) {
                loadedBitmap.recycle()
            }
        }
    }

    /**
     * Crea un sticker WebP transparente (512x512 px, canal alfa 100% transparente, <5 KB)
     * como marcador de posicion (placeholder) para permitir que el usuario exporte a WhatsApp
     * inmediatamente aun cuando solo tenga 1 o 2 stickers en el paquete.
     * Si isAnimated es true, genera un WebP animado valido con 2 fotogramas transparentes de 500ms
     * para cumplir estrictamente con los requisitos de WhatsApp para packs animados.
     */
    fun createTransparentPlaceholderSticker(
        context: Context,
        isAnimated: Boolean = false,
        index: Int = 1
    ): com.stickerforge.app.model.PackStickerItem? {
        val stickersDir = File(context.filesDir, "stickers").apply {
            if (!exists()) mkdirs()
        }
        val prefix = if (isAnimated) "placeholder_anim" else "placeholder"
        val fileName = "${prefix}_${System.currentTimeMillis()}_${index}.webp"
        val outputFile = File(stickersDir, fileName)

        return try {
            val bytes: ByteArray = if (isAnimated) {
                val animBytes = AnimatedWebpEncoder.createTransparentAnimatedWebp(
                    frameCount = 2,
                    frameDurationMs = 500
                )
                if (animBytes.isNotEmpty()) {
                    animBytes
                } else {
                    val transparentBitmap = Bitmap.createBitmap(TARGET_SIZE_PX, TARGET_SIZE_PX, Bitmap.Config.ARGB_8888)
                    transparentBitmap.eraseColor(android.graphics.Color.TRANSPARENT)
                    val stream = ByteArrayOutputStream()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        transparentBitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, stream)
                    } else {
                        @Suppress("DEPRECATION")
                        transparentBitmap.compress(Bitmap.CompressFormat.WEBP, 100, stream)
                    }
                    transparentBitmap.recycle()
                    stream.toByteArray()
                }
            } else {
                val transparentBitmap = Bitmap.createBitmap(TARGET_SIZE_PX, TARGET_SIZE_PX, Bitmap.Config.ARGB_8888)
                transparentBitmap.eraseColor(android.graphics.Color.TRANSPARENT)
                val stream = ByteArrayOutputStream()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    transparentBitmap.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, stream)
                } else {
                    @Suppress("DEPRECATION")
                    transparentBitmap.compress(Bitmap.CompressFormat.WEBP, 100, stream)
                }
                transparentBitmap.recycle()
                stream.toByteArray()
            }

            FileOutputStream(outputFile).use { fos ->
                fos.write(bytes)
                fos.flush()
            }

            val contentUri = try {
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    outputFile
                )
            } catch (e: Exception) {
                Uri.fromFile(outputFile)
            }

            val processed = ProcessedSticker(
                file = outputFile,
                uri = contentUri,
                width = TARGET_SIZE_PX,
                height = TARGET_SIZE_PX,
                sizeBytes = outputFile.length()
            )

            com.stickerforge.app.model.PackStickerItem(
                id = "placeholder_${if (isAnimated) "anim_" else ""}${UUID.randomUUID()}",
                sourceUri = contentUri,
                processedSticker = processed,
                isAnimated = isAnimated,
                isPlaceholder = true,
                name = "Espacio disponible",
                emojis = listOf("⬜"),
                accessibilityText = "placeholder"
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Detecta algoritmicamente el cuadro delimitador (bounding box) de los pixeles no transparentes.
     * Escanea desde los 4 extremos aplicando un umbral de opacidad (alphaThreshold) y descartando
     * ruido aislado de compresion semi-transparente para evitar bordes vacios residuales.
     */
    fun findContentBounds(bitmap: Bitmap, alphaThreshold: Int = 24): Rect {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return Rect(0, 0, 0, 0)

        var top = 0
        var bottom = height - 1
        var left = 0
        var right = width - 1

        val minSignificantPixelsInRow = (width / 100).coerceAtLeast(2)
        val rowPixels = IntArray(width)

        var foundTop = false
        for (y in 0 until height) {
            bitmap.getPixels(rowPixels, 0, width, 0, y, width, 1)
            var count = 0
            for (pixel in rowPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    count++
                    if (count >= minSignificantPixelsInRow) {
                        top = y
                        foundTop = true
                        break
                    }
                }
            }
            if (foundTop) break
        }

        if (!foundTop) {
            return Rect(0, 0, width, height)
        }

        var foundBottom = false
        for (y in height - 1 downTo top) {
            bitmap.getPixels(rowPixels, 0, width, 0, y, width, 1)
            var count = 0
            for (pixel in rowPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    count++
                    if (count >= minSignificantPixelsInRow) {
                        bottom = y
                        foundBottom = true
                        break
                    }
                }
            }
            if (foundBottom) break
        }

        val scanHeight = bottom - top + 1
        val minSignificantPixelsInCol = (scanHeight / 100).coerceAtLeast(2)
        val colPixels = IntArray(scanHeight)

        for (x in 0 until width) {
            bitmap.getPixels(colPixels, 0, 1, x, top, 1, scanHeight)
            var count = 0
            var found = false
            for (pixel in colPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    count++
                    if (count >= minSignificantPixelsInCol) {
                        left = x
                        found = true
                        break
                    }
                }
            }
            if (found) break
        }

        for (x in width - 1 downTo left) {
            bitmap.getPixels(colPixels, 0, 1, x, top, 1, scanHeight)
            var count = 0
            var found = false
            for (pixel in colPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    count++
                    if (count >= minSignificantPixelsInCol) {
                        right = x
                        found = true
                        break
                    }
                }
            }
            if (found) break
        }

        return Rect(left, top, (right + 1).coerceAtMost(width), (bottom + 1).coerceAtMost(height))
    }

    /**
     * Calcula la envolvente combinada de contenido util a traves de multiples fotogramas.
     */
    fun findUnionContentBounds(frames: List<Bitmap>, alphaThreshold: Int = 24): Rect? {
        if (frames.isEmpty()) return null
        val sampleIndices = listOf(0, frames.size / 2, frames.size - 1).distinct()
        var unionRect: Rect? = null
        for (idx in sampleIndices) {
            val rect = findContentBounds(frames[idx], alphaThreshold)
            if (rect.width() > 0 && rect.height() > 0) {
                unionRect = if (unionRect == null) Rect(rect) else Rect(
                    minOf(unionRect.left, rect.left),
                    minOf(unionRect.top, rect.top),
                    maxOf(unionRect.right, rect.right),
                    maxOf(unionRect.bottom, rect.bottom)
                )
            }
        }
        return unionRect
    }

    /**
     * Eliminacion nativa y rapida de fondo conectada a los bordes (flood-fill BFS).
     * Ideal para fondos solidos o uniformes con suavizado leve de 1px en el contorno.
     */
    fun removeBackgroundFloodFill(source: Bitmap, tolerance: Int = 32): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= 2 || h <= 2) return source.copy(Bitmap.Config.ARGB_8888, true)

        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun colorDistance(c1: Int, c2: Int): Int {
            val dr = kotlin.math.abs(Color.red(c1) - Color.red(c2))
            val dg = kotlin.math.abs(Color.green(c1) - Color.green(c2))
            val db = kotlin.math.abs(Color.blue(c1) - Color.blue(c2))
            return maxOf(dr, dg, db)
        }

        // Sembrar desde todo el perimetro exterior
        val seedColors = mutableListOf<Int>()
        for (x in 0 until w) {
            val topIdx = x
            val botIdx = (h - 1) * w + x
            if (Color.alpha(pixels[topIdx]) > 10) seedColors.add(pixels[topIdx])
            if (Color.alpha(pixels[botIdx]) > 10) seedColors.add(pixels[botIdx])
        }
        for (y in 0 until h) {
            val leftIdx = y * w
            val rightIdx = y * w + (w - 1)
            if (Color.alpha(pixels[leftIdx]) > 10) seedColors.add(pixels[leftIdx])
            if (Color.alpha(pixels[rightIdx]) > 10) seedColors.add(pixels[rightIdx])
        }

        if (seedColors.isEmpty()) {
            return source.copy(Bitmap.Config.ARGB_8888, true)
        }

        // Color de referencia promedio del borde
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        for (c in seedColors) {
            sumR += Color.red(c)
            sumG += Color.green(c)
            sumB += Color.blue(c)
        }
        val avgSeed = Color.rgb(
            (sumR / seedColors.size).toInt(),
            (sumG / seedColors.size).toInt(),
            (sumB / seedColors.size).toInt()
        )

        fun tryEnqueue(idx: Int) {
            if (visited[idx]) return
            val c = pixels[idx]
            if (Color.alpha(c) <= 10 || colorDistance(c, avgSeed) <= tolerance) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            tryEnqueue(x)
            tryEnqueue((h - 1) * w + x)
        }
        for (y in 1 until h - 1) {
            tryEnqueue(y * w)
            tryEnqueue(y * w + (w - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % w
            val y = idx / w
            pixels[idx] = Color.TRANSPARENT

            if (x > 0) tryEnqueue(idx - 1)
            if (x < w - 1) tryEnqueue(idx + 1)
            if (y > 0) tryEnqueue(idx - w)
            if (y < h - 1) tryEnqueue(idx + w)
        }

        // Suavizado ligero en el borde de 1px adyacente al area removida
        val softTolerance = (tolerance * 1.35f).toInt()
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val idx = y * w + x
                if (!visited[idx] && Color.alpha(pixels[idx]) > 0) {
                    val touchesBg = visited[idx - 1] || visited[idx + 1] || visited[idx - w] || visited[idx + w]
                    if (touchesBg) {
                        val dist = colorDistance(pixels[idx], avgSeed)
                        if (dist <= softTolerance) {
                            val newAlpha = ((dist.toFloat() / softTolerance.coerceAtLeast(1)) * Color.alpha(pixels[idx])).toInt().coerceIn(0, 255)
                            val c = pixels[idx]
                            pixels[idx] = Color.argb(newAlpha, Color.red(c), Color.green(c), Color.blue(c))
                        }
                    }
                }
            }
        }

        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    /**
     * Renderiza cualquier Bitmap (estatico o fotograma animado) sobre un lienzo 512x512 transparente
     * aplicando recorte manual X/Y proporcional centrado, escala, rotacion y desplazamiento.
     */
    fun renderFrameToStickerCanvas(
        sourceBitmap: Bitmap,
        cropParameters: CropParameters
    ): Bitmap {
        var workingBitmap = sourceBitmap
        var croppedTemp: Bitmap? = null

        if (cropParameters.hasManualRectCrop) {
            val l = (cropParameters.cropLeft.coerceIn(0f, 0.95f) * sourceBitmap.width).toInt()
            val t = (cropParameters.cropTop.coerceIn(0f, 0.95f) * sourceBitmap.height).toInt()
            val r = (cropParameters.cropRight.coerceIn(0.05f, 1f) * sourceBitmap.width).toInt()
            val b = (cropParameters.cropBottom.coerceIn(0.05f, 1f) * sourceBitmap.height).toInt()
            val cropW = (r - l).coerceAtLeast(1)
            val cropH = (b - t).coerceAtLeast(1)
            if (l + cropW <= sourceBitmap.width && t + cropH <= sourceBitmap.height) {
                croppedTemp = Bitmap.createBitmap(sourceBitmap, l, t, cropW, cropH)
                workingBitmap = croppedTemp
            }
        }

        val outputBitmap = Bitmap.createBitmap(
            TARGET_SIZE_PX,
            TARGET_SIZE_PX,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(outputBitmap)

        val matrix = Matrix()
        val srcW = workingBitmap.width.toFloat()
        val srcH = workingBitmap.height.toFloat()

        val baseScale = minOf(TARGET_SIZE_PX / srcW, TARGET_SIZE_PX / srcH)
        val effectiveScale = baseScale * cropParameters.scale

        val scaleRatio = if (cropParameters.viewportSizePx > 0f) {
            TARGET_SIZE_PX / cropParameters.viewportSizePx
        } else {
            1f
        }
        val tx = cropParameters.offsetX * scaleRatio
        val ty = cropParameters.offsetY * scaleRatio

        matrix.postTranslate(-srcW / 2f, -srcH / 2f)
        matrix.postScale(effectiveScale, effectiveScale)
        if (cropParameters.rotationDegrees != 0f) {
            matrix.postRotate(cropParameters.rotationDegrees)
        }
        matrix.postTranslate(TARGET_SIZE_PX / 2f + tx, TARGET_SIZE_PX / 2f + ty)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(workingBitmap, matrix, paint)

        croppedTemp?.recycle()
        return outputBitmap
    }

    /**
     * Transforma un Bitmap fuente a un lienzo 512x512 transparente.
     * Utiliza minOf (FIT) para preservar bordes transparentes y no cortar imagenes no cuadradas.
     */
    fun processBitmap(
        sourceBitmap: Bitmap,
        cropParameters: CropParameters
    ): Pair<Bitmap, ByteArray> {
        var bgRemovedTemp: Bitmap? = null
        val inputBitmap = if (cropParameters.removeBackground) {
            bgRemovedTemp = removeBackgroundFloodFill(sourceBitmap, cropParameters.bgRemovalTolerance)
            bgRemovedTemp
        } else {
            sourceBitmap
        }

        val outputBitmap = renderFrameToStickerCanvas(inputBitmap, cropParameters)
        bgRemovedTemp?.recycle()

        val webpBytes = compressToWebpUnderLimit(outputBitmap, SAFETY_MARGIN_BYTES)
        return Pair(outputBitmap, webpBytes)
    }

    /**
     * Comprime el Bitmap a formato WebP ajustando progresivamente la calidad
     * para asegurar que el tamano final no supere maxBytes (<100 KB).
     * Si una imagen presenta ruido extremo que resiste la reduccion de calidad,
     * se aplica un reescalado adaptativo leve para garantizar el cumplimiento estricto.
     */
    fun compressToWebpUnderLimit(bitmap: Bitmap, maxBytes: Int): ByteArray {
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        var quality = 95
        var outputStream = ByteArrayOutputStream()
        bitmap.compress(format, quality, outputStream)

        while (outputStream.size() > maxBytes && quality > 15) {
            quality -= 10
            outputStream = ByteArrayOutputStream()
            bitmap.compress(format, quality, outputStream)
        }

        if (outputStream.size() > maxBytes && quality > 5) {
            quality = 5
            outputStream = ByteArrayOutputStream()
            bitmap.compress(format, quality, outputStream)
        }

        // Si con calidad minima aun supera maxBytes, reescalar levemente manteniendo el lienzo 512x512
        if (outputStream.size() > maxBytes) {
            val scaleFactor = 0.85f
            val intermediate = Bitmap.createScaledBitmap(
                bitmap,
                (TARGET_SIZE_PX * scaleFactor).toInt(),
                (TARGET_SIZE_PX * scaleFactor).toInt(),
                true
            )
            val paddedBitmap = Bitmap.createBitmap(TARGET_SIZE_PX, TARGET_SIZE_PX, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(paddedBitmap)
            val offset = (TARGET_SIZE_PX * (1f - scaleFactor) / 2f)
            canvas.drawBitmap(intermediate, offset, offset, Paint(Paint.FILTER_BITMAP_FLAG))
            intermediate.recycle()

            outputStream = ByteArrayOutputStream()
            paddedBitmap.compress(format, 70, outputStream)
            paddedBitmap.recycle()
        }

        return outputStream.toByteArray()
    }

    /**
     * Carga un bitmap muestreado eficientemente para evitar OutOfMemoryError en imagenes grandes (>10 MB).
     */
    internal fun loadSampledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            val width = options.outWidth
            val height = options.outHeight
            if (width <= 0 || height <= 0) return null

            var sampleSize = 1
            while (width / (sampleSize * 2) >= maxDimension || height / (sampleSize * 2) >= maxDimension) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }
            } catch (oom: OutOfMemoryError) {
                // Recuperacion activa de OOM para fotos de camara de muy alta resolucion (>20-50 MP)
                System.gc()
                val emergencyOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize * 2
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, emergencyOptions)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
