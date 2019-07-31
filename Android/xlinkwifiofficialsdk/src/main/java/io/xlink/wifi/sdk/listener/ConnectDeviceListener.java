package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 连接设备回调监听器<br>
 * 使用方式:<br>
 * {@link XlinkAgent #connectDevice(XDevice, String, ConnectDeviceListener)}
 * 
 * @author Liuxy
 * @explain
 */
public abstract class ConnectDeviceListener extends BaseListener {

    @Override
    public final void onResponse(final Packet packet) {
	// TODO Auto-generated method stub
	
	// 待定
	XTUtils.postToMainThread(new Runnable() {

	    @Override
	    public void run() {
		onConnectDevice(packet.device, packet.code);

	    }
	});
    }

    /**
     * 连接设备回调
     * 
     * @param xDeivce
     *            当前连接设备
     * @param result
     *            返回值，返回值请查看{@link XlinkCode}
     * 
     */
    public abstract void onConnectDevice(XDevice xDevice, int result);

}
