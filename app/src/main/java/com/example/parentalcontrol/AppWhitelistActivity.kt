package com.example.parentalcontrol

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AppWhitelistActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_whitelist)

        val prefs = AppPreferences(this)
        val pm = packageManager

        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .filter { it.packageName != packageName } // hide this app itself, always allowed
            .sortedBy { it.loadLabel(pm).toString().lowercase() }

        val recycler = findViewById<RecyclerView>(R.id.recyclerApps)
        recycler.layoutManager = LinearLayoutManager(this)

        val selected = prefs.getWhitelistedApps().toMutableSet()

        recycler.adapter = AppListAdapter(apps, pm, selected) { pkg, checked ->
            if (checked) selected.add(pkg) else selected.remove(pkg)
            prefs.setWhitelistedApps(selected)
        }
    }
}
