package io.xlink.wifi.sdk.decoder;

import io.xlink.wifi.sdk.buffer.ReadBuffer;

/**
 * 数据实体
 */
import java.net.InetAddress;
import java.net.SocketAddress;

/**
 * 
 * 解析一个数据包流程如下<br>
 * （1）→{@link MessageHeader} 先读取头部 确定有多少数据 <br>
 * （2）→ {@link ReadBuffer} 构建一个读数据的类来读内容<br>
 * （3）→ {@link DecoderBuffer}存储该数据一切信息 <br>
 * 
 * @author Liuxy
 * @2015年1月7日上午10:09:36 </br>
 * @explain 解析消息数据
 */
public class DecoderBuffer {
    public int port;
    /*
     * 数据头
     */
    private MessageHeader header;
    /*
     * 数据内容
     */
    private ReadBuffer bodyBuffer;
    /*
     * 数据来源地址 公网这个是空的
     */
    private InetAddress address;
    private SocketAddress remoteSocket;

 
    /**
     * 
     * @param bs
     *            通过头部指定的buff长度读到的byte
     * @param header
     *            头部
     */
    public DecoderBuffer(ReadBuffer bs, MessageHeader header) {
	bodyBuffer = bs;
	this.header = header;
    }

    public InetAddress getAddress() {
	return address;
    }

    public void setAddress(InetAddress address) {
	this.address = address;
    }

    public ReadBuffer getDataBuffer() {
	return bodyBuffer;
    }

    public void setBodyBuffer(ReadBuffer bodyBuffer) {
	this.bodyBuffer = bodyBuffer;
    }

    public int getType() {
	return header.getType();
    }

    public MessageHeader getHeader() {
	return this.header;
    }

    public int getHeaderParseDataLength() {
	return this.header.getDataLength();
    }

    public byte[] getHeaderBuffer() {
	return this.header.getHeaderBuf();
    }
    public SocketAddress getRemoteSocket() {
 	return remoteSocket;
     }

     public void setRemoteSocket(SocketAddress remoteSocket) {
 	this.remoteSocket = remoteSocket;
     }

    public String toString() {
	StringBuffer sb = new StringBuffer();
	if (address != null) {
	    sb.append("address :");
	    sb.append(address + " port" + port);
	}
	sb.append(" length : ");
	sb.append(header.getDataLength());
	sb.append(" type:");
	sb.append(header.getType());
	return sb.toString();
    }

}
