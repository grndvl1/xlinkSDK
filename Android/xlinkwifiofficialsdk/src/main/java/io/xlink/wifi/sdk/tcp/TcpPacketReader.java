package io.xlink.wifi.sdk.tcp;

import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.XlinkTcpService;
import io.xlink.wifi.sdk.buffer.ReadBuffer;
import io.xlink.wifi.sdk.decoder.DecoderBuffer;
import io.xlink.wifi.sdk.decoder.MessageHeader;
import io.xlink.wifi.sdk.decoder.PacketDecoder;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class TcpPacketReader {

    private static final String LOG_TAG = "TCPreader";

    private Thread readerThread;
    private XlinkTcpService service;
    private InputStream reader;
    private boolean done;

    public TcpPacketReader(XlinkTcpService service, InputStream reader) {
        this.service = service;
        this.init(reader);
    }

    /**
     * Initializes the reader in order to be used. The reader is initialized
     * during the first connection and when reconnecting due to an abruptly
     * disconnection.
     */
    public void init(InputStream reader) {
        this.reader = reader;
        done = false;
        readerThread = new Thread() {
            @Override
            public void run() {
                parsePackets(this);
            }
        };
        readerThread.setName("Tcp Packet Reader");
        readerThread.setDaemon(true);
    }

    /**
     * Starts the packet reader thread and returns once a connection to the
     * server has been established. A connection will be attempted for a maximum
     * of five seconds. An XMPPException will be thrown if the connection fails.
     *
     * @throws XMPPException if the server fails to send an opening stream back for more
     *                       than five seconds.
     */
    public void startup() {
        if (!readerThread.isAlive()) {
            readerThread.start();
        }
    }

    /**
     * Shuts the packet reader down.
     */
    public void shutdown() {

        done = true;

    }

    long lastClickTime;
    public static int read_count = 0;
    public static final int max = 10240;

    private void Log(String text) {
        MyLog.e(LOG_TAG, text);
    }

    private void parsePackets(Thread thread) {
        try {

            Log("read thread  isdone: " + done);
            while (!done && (thread == readerThread) && reader != null) {
                // 读5个字节的头部
                byte[] header = new byte[5];
                int ret = reader.read(header, 0, 5);
                if (ret < 0) { // 这里是服务器主动断开了
                    Log("tcp read ret <0  break");
                    if (XlinkAgent.getInstance().isStop) {
                        return;
                    }
                    service.shutdown(true, XlinkCode.NO_CONNECT_SERVER, false);
                    break;
                }
                if (XlinkProperty.TCP_TYPE == XlinkProperty.TCP_TYPE_HTTP || XlinkTcpService.currentType == XlinkProperty.TCP_TYPE_HTTP) {
                    String temp = XTUtils.buf2String(header);
                    if (temp.contains("HTTP") || temp.contains("http")) {
                        int size = reader.available();
                        readBytes(reader, size);// 把通道的数据读完，扔掉
                        // 这里需要通知下外部，http通道打通,可以发登录包了

                        SendTask task = Packet.getTask(SdkConstants.HTTP_TASK_MSGID);
                        if (task != null) {
                            task.stopTime();
                            Packet packet = new Packet(SdkConstants.SERVER_CODE_SUCCEED);
                            task.getListener().onResponse(packet);
                        }
                        continue;
                    }

                }
                // 读类型
                int type = XTUtils.getHeaderType(header[0]);
                // 有效的类型
                if (type > 0 && type < 16) {
                    read_count = 0;
                    MessageHeader messageHeader = new MessageHeader(header);
                    // 有效的数据
                    if (messageHeader.getDataLength() < max// 不能大于10k字节
                            && messageHeader.getDataLength() > 0) {// 不能小于等于0,ping包除外
                        // 读取内容
                        byte[] body = new byte[messageHeader.getDataLength()];
                        reader.read(body, 0, messageHeader.getDataLength());
                        ReadBuffer buffer = new ReadBuffer(body, 0);
                        // ByteBuf bs = Unpooled.copiedBuffer(body);
                        final DecoderBuffer buff = new DecoderBuffer(buffer, messageHeader);
                        // XTUtils.postToWorkerThread(new Runnable() {
                        // // 切换线程,切换到sdk的工作线程处理包的解析。
                        // @Override
                        // public void run() {}
                        // });
                        // 分派给Decoder处理数据。
                        PacketDecoder.getInstance().dispatchOuterBuff(buff);

                    } else {
                        // 如果是ping 包 判断类型 和数据长度
                        if (messageHeader.getType() == SdkConstants.TYPE_OUTER_PING && messageHeader.getDataLength() == 0) {
                            // TODO 这里就是收到ping的回包了.
                            service.sendHeartPackCount = 0;
                            service.lastActive = System.currentTimeMillis();
                            Log("Tcp refresh heartbeat time" + service.lastActive);
                        } else {
                            // TODO 这里就是 类型对，但是数据长度不对,服务端发送恶意数据.
                            Log("read type =" + messageHeader.getType() + " But DataLength" + messageHeader.getDataLength() + " error  !!untreated packet");
                        }
                    }
                } else {
                    // TODO 这里是类型不对. 有可能是服务器主动断开,导致read未堵塞.
                    if (type == 0) {
                        Log("read type Length is 0 count =" + read_count);
                        read_count++;
                        if (read_count > 100) {
                            break; // 如果超过100次，无效的数据，认为恶意攻击，断开连接
                        }
                    }

                }
            }

            Log("read Thread break logout...");
            // 如果done未改变，而循环退出了，则通知外网掉线了
            if (!done) {
                service.shutdown(true, XlinkCode.CLOUD_STATE_DISCONNECT, true);
            }
        } catch (IOException e) {
            // e.printStackTrace();
            Log("tcp socket read  error:" + e.getMessage());
            // 如果未改变done而异常的话，需要通知外部
            if (!done) {
                done = true;
                service.shutdown(true, XlinkCode.CLOUD_STATE_DISCONNECT, true);
            }
        }
    }

    public static byte[] readBytes(InputStream in, long length)
            throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int read = 0;
        while (read < length) {
            int cur = in.read(buffer, 0, (int) Math.min(1024, length - read));
            if (cur <= 0) {
                break;
            }
            read += cur;
            bo.write(buffer, 0, cur);
        }
        return bo.toByteArray();
    }

}
