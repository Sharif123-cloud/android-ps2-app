package com.androidps2.app

import android.util.Log
import kr.co.iefriends.pcsx2.NativeApp
import java.lang.reflect.Method

object CoreBridge {
    private const val TAG = "CoreBridge"
    private const val DEFAULT_CORE_CLASS = "kr.co.iefriends.pcsx2.NativeApp"

    private var coreClass: Class<*>? = null
    private val methodCache = mutableMapOf<String, Method?>()

    fun init(className: String = DEFAULT_CORE_CLASS): Boolean {
        return try {
            coreClass = Class.forName(className)
            Log.i(TAG, "CoreBridge initialised: $className")
            true
        } catch (t: Throwable) {
            Log.e(TAG, "CoreBridge failed to find core class: $className", t)
            false
        }
    }

    private fun m(name: String, vararg types: Class<*>): Method? =
        methodCache.getOrPut(name) {
            runCatching { coreClass?.getMethod(name, *types) }.getOrNull()
        }

    fun invokeStatic(name: String, vararg types: Class<*>, args: List<Any?> = emptyList()): Any? {
        val method = m(name, *types) ?: return null
        return runCatching { method.invoke(null, *args.toTypedArray()) }.getOrNull()
    }

    fun setSetting(key: String, value: String) {
        invokeStatic("setSetting", String::class.java, String::class.java, args = listOf(key, value))
    }

    fun setSettingInt(key: String, value: Int) {
        invokeStatic("setSettingInt", String::class.java, Int::class.java, args = listOf(key, value))
    }

    fun runFrame(): Long {
        return (invokeStatic("runFrame") as? Long)
            ?: (invokeStatic("getFrameTimeUs") as? Long)
            ?: 0L
    }

    fun initialize() {
        runCatching { NativeApp.initialize() }
    }

    fun shutdown() {
        runCatching { NativeApp.shutdown() }
    }
}
