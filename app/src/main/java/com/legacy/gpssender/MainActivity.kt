package com.legacy.gpssender

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.legacy.gpssender.databinding.ActivityMainBinding
import com.legacy.gpssender.service.GpsUdpSenderForegroundService

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var hasLocationPermission: Boolean = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasLocationPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        updatePermissionUi()
    }

    private val statusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != GpsUdpSenderForegroundService.ACTION_STATUS) return
            binding.textProviderStatus.text =
                intent.getStringExtra(GpsUdpSenderForegroundService.EXTRA_PROVIDER_STATUS) ?: "Unknown"
            binding.textLastFix.text =
                intent.getStringExtra(GpsUdpSenderForegroundService.EXTRA_LAST_FIX) ?: "-"
            binding.textLastSend.text =
                intent.getStringExtra(GpsUdpSenderForegroundService.EXTRA_LAST_SEND) ?: "-"
            binding.textLastError.text =
                intent.getStringExtra(GpsUdpSenderForegroundService.EXTRA_LAST_ERROR) ?: "-"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val rateAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            resources.getStringArray(R.array.rate_options)
        )
        rateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerRate.adapter = rateAdapter

        binding.editPort.inputType = InputType.TYPE_CLASS_NUMBER
        binding.editPort.setText(DEFAULT_PORT.toString())

        binding.buttonStart.setOnClickListener { startSenderService() }
        binding.buttonStop.setOnClickListener { stopSenderService() }
        binding.buttonSendTest.setOnClickListener { sendTestPacket() }

        requestLocationPermission()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(GpsUdpSenderForegroundService.ACTION_STATUS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(statusReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(statusReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(statusReceiver)
    }

    private fun requestLocationPermission() {
        hasLocationPermission = hasLocationPermission()
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
        updatePermissionUi()
    }

    private fun updatePermissionUi() {
        if (hasLocationPermission) {
            binding.textPermissionStatus.visibility = View.GONE
        } else {
            binding.textPermissionStatus.visibility = View.VISIBLE
            binding.textPermissionStatus.text = getString(R.string.permission_denied)
        }
    }

    private fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    private fun startSenderService() {
        val ip = binding.editIp.text.toString().trim()
        if (ip.isBlank()) {
            binding.textLastError.text = "請填入 Pubook IP"
            return
        }
        val port = binding.editPort.text.toString().toIntOrNull() ?: DEFAULT_PORT
        val rateHz = binding.spinnerRate.selectedItem.toString().toIntOrNull() ?: DEFAULT_RATE

        val intent = Intent(this, GpsUdpSenderForegroundService::class.java).apply {
            action = GpsUdpSenderForegroundService.ACTION_START
            putExtra(GpsUdpSenderForegroundService.EXTRA_IP, ip)
            putExtra(GpsUdpSenderForegroundService.EXTRA_PORT, port)
            putExtra(GpsUdpSenderForegroundService.EXTRA_RATE_HZ, rateHz)
            putExtra(GpsUdpSenderForegroundService.EXTRA_MODE, MODE_NMEA)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopSenderService() {
        val intent = Intent(this, GpsUdpSenderForegroundService::class.java).apply {
            action = GpsUdpSenderForegroundService.ACTION_STOP
        }
        startService(intent)
    }

    private fun sendTestPacket() {
        val ip = binding.editIp.text.toString().trim()
        if (ip.isBlank()) {
            binding.textLastError.text = "請填入 Pubook IP"
            return
        }
        val port = binding.editPort.text.toString().toIntOrNull() ?: DEFAULT_PORT
        val rateHz = binding.spinnerRate.selectedItem.toString().toIntOrNull() ?: DEFAULT_RATE

        val intent = Intent(this, GpsUdpSenderForegroundService::class.java).apply {
            action = GpsUdpSenderForegroundService.ACTION_SEND_TEST
            putExtra(GpsUdpSenderForegroundService.EXTRA_IP, ip)
            putExtra(GpsUdpSenderForegroundService.EXTRA_PORT, port)
            putExtra(GpsUdpSenderForegroundService.EXTRA_RATE_HZ, rateHz)
            putExtra(GpsUdpSenderForegroundService.EXTRA_MODE, MODE_NMEA)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    companion object {
        private const val DEFAULT_PORT = 2947
        private const val DEFAULT_RATE = 1
        private const val MODE_NMEA = "NMEA"
    }
}
