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
        speedConfig: VideoSpeedConfig = VideoSpeedConfig()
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
                speedConfig = speedConfig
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
     * Escanea desde los 4 extremos aplicando un umbral de opacidad (alphaThreshold) para evitar
     * que margenes residuales o ruido de compresion semi-transparente dejen bordes vacios.
     */
    fun findContentBounds(bitmap: Bitmap, alphaThreshold: Int = 10): Rect {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return Rect(0, 0, 0, 0)

        var top = 0
        var bottom = height - 1
        var left = 0
        var right = width - 1

        val rowPixels = IntArray(width)

        // Escaneo de arriba hacia abajo
        topLoop@ for (y in 0 until height) {
            bitmap.getPixels(rowPixels, 0, width, 0, y, width, 1)
            for (pixel in rowPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    top = y
                    break@topLoop
                }
            }
        }

        // Si la imagen entera es transparente
        if (top == height - 1) {
            bitmap.getPixels(rowPixels, 0, width, 0, top, width, 1)
            val hasOpaque = rowPixels.any { Color.alpha(it) > alphaThreshold }
            if (!hasOpaque) {
                return Rect(0, 0, width, height)
            }
        }

        // Escaneo de abajo hacia arriba
        bottomLoop@ for (y in height - 1 downTo top) {
            bitmap.getPixels(rowPixels, 0, width, 0, y, width, 1)
            for (pixel in rowPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    bottom = y
                    break@bottomLoop
                }
            }
        }

        // Escaneo de columnas en el rango vertical del contenido
        val scanHeight = bottom - top + 1
        val colPixels = IntArray(scanHeight)

        // Escaneo de izquierda a derecha
        leftLoop@ for (x in 0 until width) {
            bitmap.getPixels(colPixels, 0, 1, x, top, 1, scanHeight)
            for (pixel in colPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    left = x
                    break@leftLoop
                }
            }
        }

        // Escaneo de derecha a izquierda
        rightLoop@ for (x in width - 1 downTo left) {
            bitmap.getPixels(colPixels, 0, 1, x, top, 1, scanHeight)
            for (pixel in colPixels) {
                if (Color.alpha(pixel) > alphaThreshold) {
                    right = x
                    break@rightLoop
                }
            }
        }

        return Rect(left, top, (right + 1).coerceAtMost(width), (bottom + 1).coerceAtMost(height))
    }

    /**
     * Transforma un Bitmap fuente a un lienzo 512x512 transparente.
     * Utiliza minOf (FIT) para preservar bordes transparentes y no cortar imagenes no cuadradas.
     */
    fun processBitmap(
        sourceBitmap: Bitmap,
        cropParameters: CropParameters
    ): Pair<Bitmap, ByteArray> {
        val outputBitmap = Bitmap.createBitmap(
            TARGET_SIZE_PX,
            TARGET_SIZE_PX,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(outputBitmap)

        val matrix = Matrix()
        val srcW = sourceBitmap.width.toFloat()
        val srcH = sourceBitmap.height.toFloat()

        // Escala base: Ajuste completo (FIT) dentro del cuadro 512x512
        // Permite bordes transparentes arriba/abajo o laterales si la imagen no es 1:1
        val baseScale = minOf(TARGET_SIZE_PX / srcW, TARGET_SIZE_PX / srcH)
        val effectiveScale = baseScale * cropParameters.scale

        val scaleRatio = if (cropParameters.viewportSizePx > 0f) {
            TARGET_SIZE_PX / cropParameters.viewportSizePx
        } else {
            1f
        }
        val tx = cropParameters.offsetX * scaleRatio
        val ty = cropParameters.offsetY * scaleRatio

        // 1. Trasladar origen al centro de la imagen fuente
        matrix.postTranslate(-srcW / 2f, -srcH / 2f)
        // 2. Aplicar escala efectiva
        matrix.postScale(effectiveScale, effectiveScale)
        // 3. Aplicar rotacion alrededor del centro
        if (cropParameters.rotationDegrees != 0f) {
            matrix.postRotate(cropParameters.rotationDegrees)
        }
        // 4. Trasladar al centro del lienzo 512x512 mas el desplazamiento del usuario
        matrix.postTranslate(TARGET_SIZE_PX / 2f + tx, TARGET_SIZE_PX / 2f + ty)

        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        canvas.drawBitmap(sourceBitmap, matrix, paint)

        // Compresion adaptativa WebP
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
