package com.agratto.remote

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var ir: IrTransmitter
    private val state = AcState()
    private var currentProtocol = AcProtocol.TCL_112AC

    private lateinit var tvPowerStatus: TextView
    private lateinit var tvTemp: TextView
    private lateinit var tvDetails: TextView
    private lateinit var tvIrWarning: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ir = IrTransmitter(this)

        tvPowerStatus = findViewById(R.id.tvPowerStatus)
        tvTemp = findViewById(R.id.tvTemp)
        tvDetails = findViewById(R.id.tvDetails)
        tvIrWarning = findViewById(R.id.tvIrWarning)

        if (!ir.hasIrEmitter()) {
            tvIrWarning.visibility = View.VISIBLE
            tvIrWarning.text = "Atenção: este aparelho não possui emissor infravermelho (IR)."
        }

        setupProtocolSpinner()
        setupButtons()
        updateDisplay()
    }

    private fun setupProtocolSpinner() {
        val spinner = findViewById<Spinner>(R.id.spinnerProtocol)
        val protocols = AcProtocol.values()
        spinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            protocols.map { it.label }
        )
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                currentProtocol = protocols[pos]
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnPower).setOnClickListener {
            state.power = !state.power
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnTempUp).setOnClickListener {
            if (state.tempC < 30) state.tempC++
            state.power = true
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnTempDown).setOnClickListener {
            if (state.tempC > 16) state.tempC--
            state.power = true
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnMode).setOnClickListener {
            val modes = AcMode.values()
            state.mode = modes[(state.mode.ordinal + 1) % modes.size]
            state.power = true
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnSpeed).setOnClickListener {
            val speeds = FanSpeed.values()
            state.fan = speeds[(state.fan.ordinal + 1) % speeds.size]
            state.power = true
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnTurbo).setOnClickListener {
            state.turbo = !state.turbo
            state.power = true
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnSleep).setOnClickListener {
            state.sleep = !state.sleep
            state.power = true
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnUvc).setOnClickListener {
            state.uvc = !state.uvc
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnIFeel).setOnClickListener {
            state.iFeel = !state.iFeel
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnVSweep).setOnClickListener {
            state.vSweep = !state.vSweep
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnHSweep).setOnClickListener {
            state.hSweep = !state.hSweep
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnClean).setOnClickListener {
            state.clean = !state.clean
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnDisplay).setOnClickListener {
            state.displayOn = !state.displayOn
            sendAndRefresh()
        }
        findViewById<Button>(R.id.btnTimer).setOnClickListener {
            state.timerHours = (state.timerHours + 1) % 13
            sendAndRefresh()
        }
    }

    private fun sendAndRefresh() {
        updateDisplay()
        val sent = ir.sendState(currentProtocol, state)
        if (!sent) {
            Toast.makeText(this, "Sem emissor IR disponível", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateDisplay() {
        tvPowerStatus.text = if (state.power) "LIGADO" else "DESLIGADO"
        tvTemp.text = "${state.tempC}°C"

        val extras = buildList {
            if (state.turbo) add("TURBO")
            if (state.sleep) add("SLEEP")
            if (state.vSweep) add("V-SWEEP")
            if (state.hSweep) add("H-SWEEP")
            if (state.uvc) add("UVC")
            if (state.iFeel) add("I-FEEL")
            if (state.timerHours > 0) add("TIMER ${state.timerHours}h")
        }.joinToString(" • ")

        val base = "MODO: ${state.mode.label}  |  VENT: ${state.fan.label}"
        tvDetails.text = if (extras.isEmpty()) base else "$base\n$extras"
    }
}
