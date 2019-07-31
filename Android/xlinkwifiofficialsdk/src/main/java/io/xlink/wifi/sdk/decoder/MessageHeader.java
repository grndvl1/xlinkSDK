package io.xlink.wifi.sdk.decoder;

import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 解析消息头部 存储数据包的类型，大小，是否响应，还是请求包 等信息
 *第一个字节中包含version,type,isResponse数据(其中1-3位表示版本,第4位isResonse,第5-8位 type),协议头总共5个字节,除了第一个字节外,2-5个字节表示数据长度(不包括头的固定5个字节)
 * @author 刘欣怡
 * @2014年12月30日上午10:34:29 </br>
 */
public class MessageHeader {
    // 类型
    private int type = -1;
    private boolean response = false; // 数据包是回包
    // 协议头第一个byte
    private byte fix_header_buf;
    // 数据大小
    private int dataLength = -1;

    //协议版本 V3新增
    private int version = 0;
    // 协议头数据
    private byte[] headerBuf;

    public MessageHeader(byte[] buf) {
        headerBuf = buf;
        fix_header_buf = buf[0];
        type = getHeaderType(fix_header_buf);
        response = getHeaderResponse(fix_header_buf);
        version = getHeaderVersion(fix_header_buf);
        this.dataLength = getFixHeaderRemainLength(buf);
    }


    public int getDataLength() {
        return dataLength;
    }

    private int getFixHeaderRemainLength(byte[] buf) {

	/*
     * ByteBuf bf = Unpooled.wrappedBuffer(buf, 1, 4); int intValue =
	 * bf.readInt();
	 */
        int intValue = 0;

        intValue |= buf[4] & 0x000000FF;
        intValue |= (buf[3] & 0x000000FF) << 8;
        intValue |= (buf[2] & 0x000000FF) << 16;
        intValue |= (buf[1] & 0x000000FF) << 24;
        // MyLog.e("MessageHeader ", "获取收到数据实体长度：" + intValue);
        return intValue;
    }

    //
    private int getHeaderType(byte byte0) {
        int intValue = 0;
        intValue |= (byte0 >> 4) & 0x0F;
        return intValue;
    }


    private int getHeaderVersion(byte byte0) {
        int version =0;
        version |=(byte0)&0x07;
        return version;
    }

    private boolean getHeaderResponse(byte byte0) {
        int intValue = 0;
        intValue |= (byte0 >> 3) & 0x01;
        return (intValue == 1);
    }

    public int getVersion() {
        return version;
    }

    public void setVersion(int version) {
        this.version = version;
    }

    public boolean isValid() {

        return (type > 0 && type < 16);
    }

    public int getType() {
        return type;
    }

    public boolean isResponse() {
        return response;
    }

    public String toString() {
        return String.format("Fix message header %s; type: %d; response: %s;",
                XTUtils.getBinString(fix_header_buf), type, response ? "true"
                        : "false");
    }

    public byte[] getHeaderBuf() {
        return headerBuf;
    }

    public byte getByte() {
        return this.fix_header_buf;
    }

    public byte getResponseByte() {
        byte resp = fix_header_buf;
        resp = (byte) (this.type << 4);
        resp |= (byte) ((1 << 3) & 0x8);
        return resp;
    }
}
