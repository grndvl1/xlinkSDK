package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * @author LiuXinYi
 * @Date 2015年5月8日 下午7:06:38
 * @Description [主动修改设备数据端点监听器]
 * @version 1.0.0
 */
public abstract class SetDataPointListener extends BaseListener {
    @Override
    public final void onResponse(final Packet packet) {
	// TODO Auto-generated method stub
	XTUtils.postToMainThread(new Runnable() {

	    @Override
	    public void run() {
		onSetDataPoint(packet.device, packet.code, packet.messageId);
	    }
	});
    }

    /**
     * 
     * @param xdevice
     *            设备对象
     * @param code
     *            设置设备数据端点回调Code
     * @param messageId
     *            消息ID
     */
    public abstract void onSetDataPoint(XDevice xdevice, int code, int messageId);
}
