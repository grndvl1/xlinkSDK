package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.manage.XDeviceManage;
import io.xlink.wifi.sdk.util.XTUtils;

public abstract class SubscribeDeviceListener extends BaseListener {
    @Override
    public final void onResponse(final Packet packet) {
	XDeviceManage.getInstance().updataDevice(packet.device);
	XTUtils.postToMainThread(new Runnable() {

	    @Override
	    public void run() {
		onSubscribeDevice(packet.device, packet.code);

	    }
	});
    }

    /**
     * 订阅设备回调
     * 
     * @param device
     *            当前订阅的设备
     * @param code
     *            订阅返回值
     */
    public abstract void onSubscribeDevice(XDevice device, int code);
}
