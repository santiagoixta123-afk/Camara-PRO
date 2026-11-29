package com.sandtrux.camarapro

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var message: TextView
    private lateinit var switchButton: Button
    private lateinit var captureButton: Button
    private lateinit var profileImage: ImageView
    private lateinit var profilePlaceholder: TextView
    private var profileUri: Uri? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var cameraExecutor: ExecutorService? = null

    private val permissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera() else showCameraPermissionError()
    }

    private val profilePicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) setProfilePhoto(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()
        buildScreen()
        if (hasCameraPermission()) startCamera()
        else permissionRequest.launch(Manifest.permission.CAMERA)
    }

    private fun buildScreen() {
        val root = FrameLayout(this).apply { setBackgroundColor(0xFF090B0E.toInt()) }
        previewView = PreviewView(this).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
            contentDescription = "Vista previa en vivo de la cámara"
        }
        root.addView(previewView, FrameLayout.LayoutParams(-1, -1))

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), dp(12))
            setBackgroundColor(0x99090B0E.toInt())
        }
        val titleStack = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "CÁMARA PRO"
            textSize = 18f
            letterSpacing = 0.14f
            setTextColor(0xFFF4F4EE.toInt())
            gravity = Gravity.CENTER_VERTICAL
        }
        val subtitle = TextView(this).apply {
            text = "ETAPA 1 · CAPTURA BÁSICA"
            textSize = 11f
            letterSpacing = 0.08f
            setTextColor(0xFFD7FF45.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, 0)
        }
        titleStack.addView(title)
        titleStack.addView(subtitle)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(titleStack, LinearLayout.LayoutParams(0, -2, 1f))

        val avatar = FrameLayout(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setColor(0xFFD7FF45.toInt())
            }
            clipToOutline = true
            contentDescription = "Foto de perfil. Toca para elegir una imagen"
            setOnClickListener { profilePicker.launch(arrayOf("image/*")) }
        }
        profileImage = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            contentDescription = "Foto de perfil"
        }
        profilePlaceholder = TextView(this).apply {
            text = "👤"
            textSize = 22f
            gravity = Gravity.CENTER
            setTextColor(0xFF17200B.toInt())
            contentDescription = "Elegir foto de perfil"
        }
        avatar.addView(profileImage, FrameLayout.LayoutParams(-1, -1))
        avatar.addView(profilePlaceholder, FrameLayout.LayoutParams(-1, -1))
        top.addView(avatar, LinearLayout.LayoutParams(dp(46), dp(46)).apply {
            leftMargin = dp(12)
        })
        profileUri = getSharedPreferences("camera_pro_profile", MODE_PRIVATE)
            .getString("profile_photo_uri", null)?.let(Uri::parse)
        profileUri?.let { restoreProfilePhoto(it) }
        root.addView(top, FrameLayout.LayoutParams(-1, dp(68), Gravity.TOP))

        val bottom = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(12), dp(20), dp(20))
            setBackgroundColor(0xCC090B0E.toInt())
        }
        message = TextView(this).apply {
            text = "Preparando cámara…"
            textSize = 13f
            setTextColor(0xFFE5E7DF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(12))
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        switchButton = Button(this).apply {
            text = "GIRAR"
            contentDescription = "Cambiar entre cámara frontal y trasera"
            isEnabled = false
            setOnClickListener { switchCamera() }
        }
        captureButton = Button(this).apply {
            text = "●"
            textSize = 25f
            contentDescription = "Tomar foto"
            isEnabled = false
            setTextColor(0xFF12150A.toInt())
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFD7FF45.toInt()))
            setOnClickListener { takePhoto() }
        }
        controls.addView(switchButton, LinearLayout.LayoutParams(dp(90), dp(52)))
        val shutterParams = LinearLayout.LayoutParams(dp(76), dp(76)).apply {
            leftMargin = dp(26)
            rightMargin = dp(26)
        }
        controls.addView(captureButton, shutterParams)
        controls.addView(View(this), LinearLayout.LayoutParams(dp(90), dp(52)))
        bottom.addView(message)
        bottom.addView(controls)
        root.addView(bottom, FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        setContentView(root)
    }


    private fun setProfilePhoto(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            getSharedPreferences("camera_pro_profile", MODE_PRIVATE).edit()
                .putString("profile_photo_uri", uri.toString()).apply()
            profileUri = uri
            restoreProfilePhoto(uri)
        } catch (_: SecurityException) {
            Toast.makeText(this, "No se pudo guardar el acceso a esa foto. Elige otra imagen.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "No se pudo cargar la foto de perfil.", Toast.LENGTH_LONG).show()
        }
    }

    private fun restoreProfilePhoto(uri: Uri) {
        try {
            profileImage.setImageURI(uri)
            profileImage.visibility = View.VISIBLE
            profilePlaceholder.visibility = View.GONE
        } catch (_: Exception) {
            profileImage.setImageDrawable(null)
            profileImage.visibility = View.GONE
            profilePlaceholder.visibility = View.VISIBLE
            getSharedPreferences("camera_pro_profile", MODE_PRIVATE).edit()
                .remove("profile_photo_uri").apply()
        }
    }

    private fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        message.text = "Conectando con la cámara…"
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                cameraProvider = providerFuture.get()
                bindCamera()
            } catch (e: Exception) {
                showCameraError("No se pudo iniciar la cámara.")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCamera() {
        val provider = cameraProvider ?: return
        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        if (!provider.hasCamera(selector)) {
            val alternate = if (lensFacing == CameraSelector.LENS_FACING_BACK)
                CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
            val alternateSelector = CameraSelector.Builder().requireLensFacing(alternate).build()
            if (provider.hasCamera(alternateSelector)) {
                lensFacing = alternate
                return bindCamera()
            }
            switchButton.isEnabled = false
            showCameraError("Este dispositivo no tiene una cámara compatible disponible.")
            return
        }
        try {
            provider.unbindAll()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            provider.bindToLifecycle(this, selector, preview, capture)
            imageCapture = capture
            switchButton.isEnabled = hasBothCameras()
            captureButton.isEnabled = true
            message.text = if (lensFacing == CameraSelector.LENS_FACING_BACK) "Cámara trasera lista" else "Cámara frontal lista"
        } catch (e: Exception) {
            showCameraError("No se pudo conectar la cámara. Cierra otras apps que la estén usando e inténtalo otra vez.")
        }
    }

    private fun hasBothCameras(): Boolean {
        val provider = cameraProvider ?: return false
        val back = CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_BACK).build()
        val front = CameraSelector.Builder().requireLensFacing(CameraSelector.LENS_FACING_FRONT).build()
        return provider.hasCamera(back) && provider.hasCamera(front)
    }

    private fun switchCamera() {
        if (!hasBothCameras()) {
            Toast.makeText(this, "No hay otra cámara disponible.", Toast.LENGTH_SHORT).show()
            return
        }
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
            CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        bindCamera()
    }

    private fun takePhoto() {
        val capture = imageCapture ?: run {
            showCameraError("La cámara aún no está lista.")
            return
        }
        captureButton.isEnabled = false
        val name = "CamaraPRO_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/CamaraPRO")
        }
        val options = ImageCapture.OutputFileOptions.Builder(
            contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ).build()
        capture.takePicture(options, ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                captureButton.isEnabled = true
                message.text = "Foto guardada en Galería · Pictures/CamaraPRO"
                Toast.makeText(this@MainActivity, "Foto guardada en la galería", Toast.LENGTH_SHORT).show()
            }

            override fun onError(exception: ImageCaptureException) {
                captureButton.isEnabled = true
                showCameraError("No se pudo guardar la foto. Revisa el espacio disponible e inténtalo otra vez.")
            }
        })
    }

    private fun showCameraPermissionError() {
        captureButton.isEnabled = false
        switchButton.isEnabled = false
        message.text = "Permiso de cámara denegado. Autorízalo en Ajustes para usar la vista previa y tomar fotos."
    }

    private fun showCameraError(text: String) {
        captureButton.isEnabled = false
        message.text = text
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        cameraExecutor?.shutdown()
        cameraExecutor = null
        super.onDestroy()
    }
}
