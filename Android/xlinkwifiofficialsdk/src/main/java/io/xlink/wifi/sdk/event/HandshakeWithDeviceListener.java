package io.xlink.wifi.sdk.event;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.util.XTUtils;

public abstract class HandshakeWithDeviceListener extends BaseListener {
    // 复写不了
    // @Override
    // protected final void onResponse(K,Y) {
    //
    // }
    @Override
    public final void onResponse(final Packet packet) {
	// TODO Auto-generated method stub
	/*
	 * XTUtils.postToMainThread(new Runnable() {
	 * 
	 * @Override public void run() {
	 * 
	 * 
	 * } });
	 */
	onHandshakeWithDevice(packet.device, packet.code);
    }

    public abstract void onHandshakeWithDevice(XDevice device, int code);
}
