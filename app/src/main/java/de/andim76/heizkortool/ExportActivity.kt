package de.andim76.heizkortool

import android.content.Intent
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import de.andim76.heizkortool.data.AppDatabase
import de.andim76.heizkortool.databinding.ActivityExportBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class ExportActivity : AppCompatActivity() {

    private lateinit var binding: ActivityExportBinding
    private val dao by lazy { AppDatabase.getInstance(this).heizkoerperDao() }
    private var htmlContent: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExportBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Bericht"

        binding.webView.settings.apply {
            javaScriptEnabled = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        binding.btnPrint.setOnClickListener { printDocument() }
        binding.btnShare.setOnClickListener { shareHtml() }

        loadReport()
    }

    private fun loadReport() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            val items = dao.getAllSync()
            htmlContent = withContext(Dispatchers.IO) {
                HtmlExporter.generateHtml(this@ExportActivity, items)
            }
            binding.progressBar.visibility = View.GONE
            binding.webView.loadDataWithBaseURL(
                "file:///", htmlContent, "text/html", "UTF-8", null
            )
        }
    }

    private fun printDocument() {
        if (htmlContent.isEmpty()) return
        val printManager = getSystemService(PRINT_SERVICE) as PrintManager
        val jobName = "Heizkörperliste"
        val printAdapter = binding.webView.createPrintDocumentAdapter(jobName)
        printManager.print(jobName, printAdapter, PrintAttributes.Builder().build())
    }

    private fun shareHtml() {
        if (htmlContent.isEmpty()) {
            Toast.makeText(this, "Bericht wird noch geladen", Toast.LENGTH_SHORT).show()
            return
        }
        val file = File(cacheDir, "heizkörperliste.html")
        file.writeText(htmlContent)
        val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, "Bericht teilen als…"))
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
