package io.xlink.wifi.sdk.listener;

import java.util.List;

import io.xlink.wifi.sdk.XDevice;
import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.bean.DataPoint;
import io.xlink.wifi.sdk.bean.EventNotify;

/**
 * Xlink sdk 全局监听器，使用sdk请确保至少有一个。<br>
 * 有包括调用{@link XlinkAgent #start()}<br>
 * {@link XlinkAgent #login(int, String)}的回调.<br>
 * 当sdk网络变化的回调<br>
 * 设备状态发送改变的回调<br>
 * 收到设备主动推送的数据回调<br>
 *
 * @author Liuxy
 */
public interface XlinkNetListener {
    /**
     * 调用start成功后，当绑定局域网网络，成功或者失败，都会回调
     *
     * @param code start code码 <br>
     *             {@link XlinkCode #SUCCEED}<br>
     *             start成功<br>
     *             {@link XlinkCode #UDP_CONNECT_ERROR}<br>
     *             绑定端口错误
     */
    public abstract void onStart(int code);

    /**
     * 调用login成功后，当连接xlink服务器，成功或者失败，都会回调
     *
     * @param code 登录代码如下：<br>
     *             {@link XlinkCode #SUCCEED}<br>
     *             登录成功<br>
     *             {@link XlinkCode #SERVER_CODE_INVALID_KEY}<br>
     *             用户授权码错误<br>
     *             {@link XlinkCode #TCP_CONNECT_ERROR}<br>
     *             连接服务器失败<br>
     *             {@link XlinkCode #TIMEOUT}<br>
     *             登录服务器超时<br>
     *             {@link XlinkCode #SERVER_CODE_UNAVAILABLE_ID}<br>
     *             非法的appid<br>
     *             {@link XlinkCode # SERVER_CODE_UNAUTHORIZED}<br>
     *             服务器内部错误
     */
    public abstract void onLogin(int code);

    /**
     * 本地网络断开
     *
     * @param code 断开原因<br>
     *             {@link XlinkCode #UDP_THREAD_ERROR}<br>
     *             局域网内的udp socket异常（一般都是网络切换导致的） <br>
     *             {@link XlinkCode #UDP_SERVICE_KILL} <br>
     *             搭载udp的service被停止了
     */
    public abstract void onLocalDisconnect(int code);

    /**
     * 云端网络断开
     *
     * @param code 断开原因 <br>
     *             {@link XlinkCode # TCP_THREAD_ERROR }<br>
     *             socket异常（一般都是网络切换导致,或者服务器主动关闭）<br>
     *             {@link XlinkCode # TCP_KEEPALIVE_ERROR}<br>
     *             和服务器心跳超时。（本地网络差，导致心跳包发不出）<br>
     *             {@link XlinkCode # TCP_SERVICE_KILL}<br>
     *             搭载socket的service被停止了
     */
    public abstract void onDisconnect(int code);

    /**
     * 局域网内收到设备的pipe数据
     *
     * @param device 设备
     * @param data   数据
     */
    public abstract void onRecvPipeData(short messageId,XDevice device, byte[] data);

    /**
     * 云端收到设备的pipe数据
     *
     * @param device 设备
     * @param data   数据
     */
    public abstract void onRecvPipeSyncData(short messageId,XDevice device, byte[] data);

    /**
     * 设备状态发生改变
     *
     * @param xdevice 状态值
     * @param state   1. {@link XlinkCode#DEVICE_CHANGED_CONNECTING}<br>
     *                设备重新连接中<br>
     *                2.{@link XlinkCode #DEVICE_CHANGED_OFFLINE}<br>
     *                设备掉线<br>
     *                3.{@link XlinkCode #DEVICE_CHANGED_CONNECT_SUCCEED}<br>
     *                设备重新连接成功<br>
     */
    public abstract void onDeviceStateChanged(XDevice xdevice, int state);

//    /**
//     * 设备数据端点发送改变
//     *
//     * @param xDevice 设备实体
//     * @param key     point key
//     * @param value   point value
//     * @param channel 通道（区分是本地更新端点，还是远程更新端点）
//     * @param type    区分value的类型
//     */
//    public abstract void onDataPointUpdate(XDevice xDevice, int key, Object value, int channel, int type);

    /**
     * 设备数据端点发送改变 V2
     *
     * @param xDevice    设备实体
     * @param dataPionts point
     * @param channel    通道（区分是本地更新端点，还是远程更新端点）
     */
    public abstract void onDataPointUpdate(XDevice xDevice, List<DataPoint> dataPionts, int channel);

    /**
     * @param eventNotify: notyfyFlags:
     *                     bit0:来自server的事件
     *                     bit1:来自其他device的事件
     *                     bit2:来自其他APP的事件
     *                     bit3:收到事件后要不要应答, 默认都不需要应答
     *                     bit4-7:预留 Reserved
     *                     formId :发送者ID 如果是服务端发送的消息, id为0
     *                     messageType:
     *                     1:设备端点变化发送的通知
     *                     2:设备端点变化引起的警报
     *                     3:设备管理员推送的分享消息
     *                     4:厂商推送的消息广播
     *                     5:设备属性变化通知
     *                     当 messageType=1 or 2 时,
     *                     notifyData: 前2个字节为字符串长度,后面的所有数据为UTF8格式的字符串
     */
    public abstract void onEventNotify(EventNotify eventNotify);
}
