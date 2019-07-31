package io.xlink.wifi.sdk.bean;

import io.xlink.wifi.sdk.XDevice;

/**
 * @author LiuXinYi
 * @Date 2015年6月2日 下午5:24:13
 * @Description [封装handler 发送数据实体]
 * @version 1.0.0
 */
public class HandlerMessage {
    public XDevice device;
    public int key;
    public int type;
    public Object value;
    public int channel;
    public byte[] data;
    public int status;
    public int code;
    public byte flag;
    public boolean isSyncPipe;
    public short messageId;
}
