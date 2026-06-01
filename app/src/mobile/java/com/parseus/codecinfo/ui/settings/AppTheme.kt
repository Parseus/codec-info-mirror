package com.parseus.codecinfo.ui.settings

enum class AppTheme(val value: Int) {

    Light(0),
    Dark(1),
    BatterySaver(2),
    SystemDefault(3);

    companion object {
        fun fromValue(value: Int) = entries.find { it.value == value }
    }

}