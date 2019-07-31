package io.xlink.wifi.sdk.listener;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.event.BaseListener;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 向设备发送透传数据的回调<br>
 * 使用方式：<br>
 * {@link XlinkAgent #sendPipeData(XDevice, byte[], SendPipeListener)}
 * 
 * @author Liuxy
 * @explain
 */
public abstract class SendPipeListener extends BaseListener {
    @Override
    public final void onResponse(final Packet packet) {
	// TODO Auto-generated method stub
	XTUtils.postToMainThread(new Runnable() {

	    @Override
	    public void run() {

		onSendLocalPipeData(packet.device, packet.code,
			Math.abs(packet.messageId));
	    }
	});
    }

    /**
     * 发送pipe数据监听回包
     * 
     * @param device
     *            当前发送的设备
     * @param code
     *            发送pipe数据回调的code码
     * @param messageId
     *            消息ID
     */
    public abstract void onSendLocalPipeData(XDevice device, int code,
	    int messageId);
}
