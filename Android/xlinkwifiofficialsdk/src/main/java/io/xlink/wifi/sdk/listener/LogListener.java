package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.util.MyLog;

/**
 * @author LiuXinYi
 * @Description [日志监听器]
 * {@link MyLog #setListener(LogListener)}
 * @version 1.0.0
 */
public interface LogListener {
    /**
     * 日志等级
     * 
     * @param level
     * 
     * @param tag
     *            日志详细信息
     * @param log
     */
    void onLog(char level, String tag, String log);
}
