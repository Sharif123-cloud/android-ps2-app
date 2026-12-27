package kr.co.iefriends.pcsx2

object NativeApp {
    @JvmStatic external fun initialize()
    @JvmStatic external fun shutdown()
    @JvmStatic external fun runFrame(): Long
    @JvmStatic external fun getFrameTimeUs(): Long
    @JvmStatic external fun setSetting(key: String, value: String)
    @JvmStatic external fun setSettingInt(key: String, value: Int)
}
