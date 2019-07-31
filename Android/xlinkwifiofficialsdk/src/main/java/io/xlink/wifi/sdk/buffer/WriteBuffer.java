package io.xlink.wifi.sdk.buffer;

import java.nio.ByteBuffer;

import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 写数据
 *
 * @author Liuxy
 * @2015年1月14日上午11:51:58 </br>
 * @explain
 */
public class WriteBuffer {
    // 当前的数据
    private byte[] buf;
    // 当前写入的索引
    private int index;

    /**
     * @param size 需要写入多大数据
     */
    public WriteBuffer(int size) {
        buf = new byte[size];
        index = 0;
    }

    public void addSize(int size) {
        byte[] addbyte = new byte[size];
        System.arraycopy(addbyte, 0, buf, buf.length, size);
    }

    /**
     * 写2个字节short
     *
     * @param srt
     */
    public void writeShort(short srt) {

        byte[] srtbyte = XTUtils.shortToByteArray(srt);
        writeBytes(srtbyte);
    }

    /**
     * 写2个字节short
     *
     * @param srt
     */
    public void writeShort(int srt) {
        writeShort((short) srt);
    }

    /**
     * 获取byte array
     *
     * @return
     */
    public byte[] array() {
        return buf;
    }

    /**
     * 写4个字节int
     *
     * @param srt
     */
    public void writeInt(int i) {
        byte[] srtbyte = XTUtils.intToByteArray(i);
        writeBytes(srtbyte);
    }

    public void writeLong(long i) {
        byte[] srtbyte = XTUtils.longToByteArray(i);
        writeBytes(srtbyte);
    }


    /**
     * 写入byte[]
     *
     * @param srt
     */
    public void writeBytes(byte[] data) {
        int len = data.length;
        System.arraycopy(data, 0, buf, index, len);
        index += len;
    }

    public void writeFloat(float value) {
        writeBytes(ByteBuffer.allocate(4).putFloat(value).array());
    }
    public void writeDouble(double value) {
        writeBytes(ByteBuffer.allocate(4).putDouble(value).array());
    }

    /**
     * 返回当前写的索引值
     *
     * @return
     */
    public int getIndex() {
        return index;

    }

    /**
     * 写入1个字节的布尔
     *
     * @param srt
     */
    public void writeBoolean(boolean b) {
        byte by = 0;
        if (b) {
            by = 0x01;
        }
        writeByte(by);
    }

    /**
     * 写入1个字节的byte
     *
     * @param srt
     */
    public void writeByte(int b) {
        writeByte((byte) b);
    }

    public void writeByte(byte b) {
        buf[index] = b;
        index++;
    }
}
