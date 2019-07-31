package io.xlink.wifi.sdk.encoder;

import io.xlink.wifi.sdk.util.MyLog;

/**
 * @author LiuXinYi
 * @Date 2015年8月27日 下午3:37:43
 * @Description []
 * @version 1.0.0
 */
public abstract class BaseTask {
    protected int syncStatus;

    public abstract int run();


    private final String TAG = this.getClass().getSimpleName();

    public void Log(String msg) {
	//MyLog.e(TAG, msg);
    }

    public abstract int initStatus();

    public abstract void callBack(Packet packet);
}
