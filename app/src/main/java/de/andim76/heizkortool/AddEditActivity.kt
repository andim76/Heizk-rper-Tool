package de.andim76.heizkortool

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import de.andim76.heizkortool.data.AppDatabase
import de.andim76.heizkortool.data.Heizkoerper
import de.andim76.heizkortool.databinding.ActivityAddEditBinding
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddEditActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditBinding
    private val dao by lazy { AppDatabase.getInstance(this).heizkoerperDao() }

    private var editId: Long = -1L
    private var currentBildPfad: String? = null
    private var tempPhotoFile: File? = null

    companion object {
        const val EXTRA_ID = "extra_id"

        val GESCHOSS_OPTIONS = listOf("KG", "EG", "OG1", "OG2", "OG3", "DG", "Sonstige")
        val RAUM_OPTIONS = listOf(
            "Abstellraum", "Bad", "Büro", "Diele / Flur", "Esszimmer",
            "Gäste-WC", "Hauswirtschaftsraum", "Keller", "Kinderzimmer",
            "Küche", "Schlafzimmer", "Treppenhaus", "Wohnzimmer", "Sonstige"
        )
        val TYP_OPTIONS = listOf(
            "Plattenheizkörper (glatt)",
            "Plattenheizkörper mit Konvektor",
            "Röhrenheizkörper",
            "Gliederheizkörper",
            "Badheizkörper / Handtuchheizkörper",
            "Sonstige"
        )
        val VENTIL_TYP_OPTIONS = listOf(
            "Eckventil",
            "Geradeventil",
            "Mittenanschluss",
            "Kein Ventil",
            "Sonstige"
        )
        val VENTIL_DN_OPTIONS = listOf("DN 10", "DN 15", "DN 20", "DN 25", "DN 32", "unbekannt")
    }

    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempPhotoFile?.let { file ->
                if (currentBildPfad != null && currentBildPfad != file.absolutePath) {
                    File(currentBildPfad!!).takeIf { it.exists() }?.delete()
                }
                currentBildPfad = file.absolutePath
                Glide.with(this).load(file).centerCrop().into(binding.ivPhoto)
                binding.tvNoPhoto.visibility = android.view.View.GONE
            }
        }
    }

    private val requestCameraPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(this, "Kamerazugriff verweigert", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditBinding.inflate(layoutInflater)
        setContentView(binding.root)

        editId = intent.getLongExtra(EXTRA_ID, -1L)

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = if (editId < 0) "Heizkörper erfassen" else "Heizkörper bearbeiten"

        setupDropdowns()

        binding.btnPhoto.setOnClickListener { checkCameraAndLaunch() }
        binding.btnSave.setOnClickListener { save() }

        if (editId >= 0) loadExisting()
    }

    private fun setupDropdowns() {
        fun setup(view: AutoCompleteTextView, options: List<String>) {
            view.setAdapter(
                ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, options)
            )
        }
        setup(binding.dropGeschoss, GESCHOSS_OPTIONS)
        setup(binding.dropRaum, RAUM_OPTIONS)
        setup(binding.dropTyp, TYP_OPTIONS)
        setup(binding.dropVentilTyp, VENTIL_TYP_OPTIONS)
        setup(binding.dropVentilDn, VENTIL_DN_OPTIONS)
    }

    private fun checkCameraAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            launchCamera()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun launchCamera() {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        val file = File.createTempFile("HK_${stamp}_", ".jpg", storageDir)
        tempPhotoFile = file
        val uri: Uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        takePictureLauncher.launch(uri)
    }

    private fun loadExisting() {
        lifecycleScope.launch {
            val item = dao.getById(editId) ?: return@launch
            currentBildPfad = item.bildPfad
            runOnUiThread {
                if (!item.bildPfad.isNullOrEmpty() && File(item.bildPfad).exists()) {
                    Glide.with(this@AddEditActivity)
                        .load(File(item.bildPfad))
                        .centerCrop()
                        .into(binding.ivPhoto)
                    binding.tvNoPhoto.visibility = android.view.View.GONE
                }
                binding.dropGeschoss.setText(item.geschoss, false)
                binding.dropRaum.setText(item.raum, false)
                if (item.breite > 0) binding.etBreite.setText(item.breite.toString())
                if (item.hoehe > 0) binding.etHoehe.setText(item.hoehe.toString())
                if (item.tiefe > 0) binding.etTiefe.setText(item.tiefe.toString())
                binding.dropTyp.setText(item.typ, false)
                binding.dropVentilTyp.setText(item.ventilTyp, false)
                binding.dropVentilDn.setText(item.ventilDn, false)
                binding.etNotizen.setText(item.notizen)
            }
        }
    }

    private fun save() {
        val geschoss = binding.dropGeschoss.text.toString().trim()
        val raum = binding.dropRaum.text.toString().trim()

        if (geschoss.isEmpty() || raum.isEmpty()) {
            Toast.makeText(this, "Bitte Geschoss und Raum angeben", Toast.LENGTH_SHORT).show()
            return
        }

        val item = Heizkoerper(
            id = if (editId >= 0) editId else 0,
            bildPfad = currentBildPfad,
            geschoss = geschoss,
            raum = raum,
            breite = binding.etBreite.text.toString().trim().toIntOrNull() ?: 0,
            hoehe = binding.etHoehe.text.toString().trim().toIntOrNull() ?: 0,
            tiefe = binding.etTiefe.text.toString().trim().toIntOrNull() ?: 0,
            typ = binding.dropTyp.text.toString().trim(),
            ventilTyp = binding.dropVentilTyp.text.toString().trim(),
            ventilDn = binding.dropVentilDn.text.toString().trim(),
            notizen = binding.etNotizen.text.toString().trim(),
            erstelltAm = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            if (editId >= 0) dao.update(item) else dao.insert(item)
            runOnUiThread { finish() }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
