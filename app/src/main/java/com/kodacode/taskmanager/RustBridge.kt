package com.kodacode.taskmanager

object RustBridge {
    init {
        System.loadLibrary("taskcore")
    }
    external fun cpuPercent(): Float
    external fun rootAvailable(): Boolean
    external fun setReceiverEnabled(component: String, enabled: Boolean): String
}
