package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 设置设备授权码接口回调<br>
 * 使用方式:<br>
 * {@link XlinkAgent #setDeviceAuthorizeCode(XDevice, String, String, SetDeviceAuthorizeListener)}
 * 
 * @author Liuxy
 * @explain
 */
public abstract class SetDeviceAuthorizeListener extends BaseListener {
    @Override
    public final void onResponse(final Packet packet) {
	// TODO Auto-generated method stub
	XTUtils.postToMainThread(new Runnable() {

	    @Override
	    public void run() {
		onSetLocalDeviceAuthorizeCode(packet.device, packet.code,
			Math.abs(packet.messageId));
	    }
	});
    }

    /**
     * 设置设备密码回调
     * 
     * @param device
     *            当前设备
     * @param code
     *            设置设备密码回调Code
     * @param messageId
     *            消息ID
     */
    public abstract void onSetLocalDeviceAuthorizeCode(XDevice device, int code, int messageId);
}
