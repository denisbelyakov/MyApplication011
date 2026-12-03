package com.example.myapplication011

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.myapplication011.databinding.ActivityMainBinding
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var selectedUri: Uri? = null
    private var isGrayscaleEnabled = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Registrace spouštěče pro výběr obrázku z galerie / souborů
        val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { selectedUri ->
                onImageSelected(selectedUri)
            }
        }

        // Reakce na kliknutí na tlačítko "Vybrat obrázek"
        binding.btnTakeImage.setOnClickListener {
            getContent.launch("image/*")
        }

        // AI Rozšíření – Otočení obrázku o 90°
        binding.btnRotate.setOnClickListener {
            binding.ivImage.rotation = (binding.ivImage.rotation + 90f) % 360f
        }

        // AI Rozšíření – Černobílý filtr
        binding.btnFilter.setOnClickListener {
            isGrayscaleEnabled = !isGrayscaleEnabled
            if (isGrayscaleEnabled) {
                val matrix = ColorMatrix().apply { setSaturation(0f) }
                binding.ivImage.colorFilter = ColorMatrixColorFilter(matrix)
                binding.btnFilter.text = "Barevný filtr"
            } else {
                binding.ivImage.clearColorFilter()
                binding.btnFilter.setText(R.string.grayscale_filter)
            }
        }

        // AI Rozšíření – Sdílení obrázku
        binding.btnShare.setOnClickListener {
            selectedUri?.let { uri ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(shareIntent, "Sdílet obrázek přes"))
            }
        }

        // AI Rozšíření – Vymazání / Obnovení
        binding.btnClear.setOnClickListener {
            resetImage()
        }
    }

    private fun onImageSelected(uri: Uri) {
        selectedUri = uri
        binding.ivImage.setImageURI(uri)

        // Obnovit rotaci a filtr
        binding.ivImage.rotation = 0f
        binding.ivImage.clearColorFilter()
        isGrayscaleEnabled = false
        binding.btnFilter.setText(R.string.grayscale_filter)

        // Povolit tlačítka nástrojů
        setToolsEnabled(true)

        // Zobrazit detailní informace o obrázku
        displayImageInfo(uri)
    }

    private fun resetImage() {
        selectedUri = null
        binding.ivImage.setImageURI(null)
        binding.ivImage.rotation = 0f
        binding.ivImage.clearColorFilter()
        isGrayscaleEnabled = false
        binding.btnFilter.setText(R.string.grayscale_filter)
        binding.tvImageInfo.visibility = View.GONE
        setToolsEnabled(false)
    }

    private fun setToolsEnabled(enabled: Boolean) {
        binding.btnRotate.isEnabled = enabled
        binding.btnFilter.isEnabled = enabled
        binding.btnShare.isEnabled = enabled
        binding.btnClear.isEnabled = enabled
    }

    private fun displayImageInfo(uri: Uri) {
        var fileName = "Neznámý soubor"
        var fileSizeKb = 0L

        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex != -1) fileName = cursor.getString(nameIndex) ?: fileName
                if (sizeIndex != -1) fileSizeKb = cursor.getLong(sizeIndex) / 1024
            }
        }

        var width = 0
        var height = 0
        try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                BitmapFactory.decodeStream(inputStream, null, options)
                width = options.outWidth
                height = options.outHeight
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val sizeFormatted = if (fileSizeKb > 1024) {
            String.format(Locale.US, "%.2f MB", fileSizeKb / 1024.0)
        } else {
            "$fileSizeKb KB"
        }

        binding.tvImageInfo.text = "Název: $fileName\nRozlišení: ${width}x${height} px | Velikost: $sizeFormatted"
        binding.tvImageInfo.visibility = View.VISIBLE
    }
}
