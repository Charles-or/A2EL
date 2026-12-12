package com.charles.a2el

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * 控制中心快捷开关（QS Tile，beta.8）：
 * - 点按切换计时：运行中→暂停，未运行→开始（与主页开始/暂停按钮同语义，暂停保留已累计亮屏时长）。
 * - 磁贴亮起（STATE_ACTIVE）= 计时运行中；熄灭 = 已暂停/停止。
 * - 图标用单色矢量 ic_stat_eye，系统按磁贴状态自动着色。
 * - 计时状态在别处变化（主页按钮/开机自启）时由 TimerEngine 调 refresh() 同步磁贴。
 * HyperOS 控制中心是否收录第三方磁贴需真机确认；标准安卓下拉面板的编辑页可添加「护眼计时」。
 */
class TimerTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        updateTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()
        Prefs.init(this)
        if (Prefs.running) {
            TimerEngine.pause(this)
        } else {
            TimerEngine.start(this)
        }
        updateTile()
    }

    private fun updateTile() {
        val tile = qsTile ?: return
        try {
            Prefs.init(this)
            val running = Prefs.running
            val l = Strings.current(this)
            tile.state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = l.tileLabel
            if (Build.VERSION.SDK_INT >= 29) {
                tile.subtitle = if (running) l.tileRunning else l.tilePaused
            }
            tile.icon = Icon.createWithResource(this, R.drawable.ic_stat_eye)
            tile.contentDescription = if (running) l.tileDescRunning() else l.tileDescPaused()
            tile.updateTile()
        } catch (e: Exception) {
        }
    }

    companion object {
        /** 计时状态变化后请求系统刷新磁贴（面板未打开时也会在下次打开时由 onStartListening 兜底） */
        fun refresh(ctx: Context) {
            try {
                requestListeningState(ctx, ComponentName(ctx, TimerTileService::class.java))
            } catch (e: Exception) {
                // 磁贴未添加时静默忽略
            }
        }
    }
}
