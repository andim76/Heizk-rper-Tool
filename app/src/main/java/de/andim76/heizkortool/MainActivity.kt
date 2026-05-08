package de.andim76.heizkortool

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import de.andim76.heizkortool.data.AppDatabase
import de.andim76.heizkortool.data.Heizkoerper
import de.andim76.heizkortool.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: HeizkoerperAdapter
    private val dao by lazy { AppDatabase.getInstance(this).heizkoerperDao() }

    private var currentList: List<Heizkoerper> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        adapter = HeizkoerperAdapter(
            onItemClick = { item ->
                startActivity(
                    Intent(this, AddEditActivity::class.java)
                        .putExtra(AddEditActivity.EXTRA_ID, item.id)
                )
            },
            onItemLongClick = { item -> confirmDelete(item) }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        binding.fab.setOnClickListener {
            startActivity(Intent(this, AddEditActivity::class.java))
        }

        dao.getAll().observe(this) { list ->
            currentList = list
            adapter.submitList(list)
            val empty = list.isEmpty()
            binding.emptyView.visibility = if (empty) android.view.View.VISIBLE else android.view.View.GONE
            binding.recyclerView.visibility = if (empty) android.view.View.GONE else android.view.View.VISIBLE
        }
    }

    private fun confirmDelete(item: Heizkoerper) {
        AlertDialog.Builder(this)
            .setTitle("Heizkörper löschen")
            .setMessage("${item.geschoss} – ${item.raum} wirklich löschen?")
            .setPositiveButton("Löschen") { _, _ ->
                lifecycleScope.launch {
                    dao.delete(item)
                    item.bildPfad?.let { path ->
                        File(path).takeIf { it.exists() }?.delete()
                    }
                }
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_export -> {
            if (currentList.isEmpty()) {
                Toast.makeText(this, "Keine Heizkörper erfasst", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(this, ExportActivity::class.java))
            }
            true
        }
        else -> super.onOptionsItemSelected(item)
    }
}
