package io.xlink.wifi.sdk.tcp;

import java.io.IOException;
import java.io.OutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.XlinkTcpService;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.encoder.EncodeBuffer;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.global.SdkConstants;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;

/**
 * 发包，
 *
 * @author Liuxy
 * @2014-5-29上午11:52:03 </br>
 */
public class PacketWriter {
    private Thread writerThread;
    private final BlockingQueue<SendTask> queue;
    public Boolean done;
    private static PacketWriter packetWriter;

    public static PacketWriter getInstance() {
        if (packetWriter == null) {
            packetWriter = new PacketWriter();
        }
        return packetWriter;
    }

    /**
     * Timestamp when the last stanza was sent to the server. This information
     * is used by the keep alive process to only send heartbeats when the
     * connection has been idle.
     */
    public long lastActive;

    /**
     * Creates a new packet writer with the specified connection.
     */
    private PacketWriter() {
        this.queue = new ArrayBlockingQueue<SendTask>(500, true);
        // init();
    }

    /**
     * Initializes the writer in order to be used. It is called at the first
     * connection and also is invoked if the connection is disconnected by an
     * error.
     */
    private void initThread() {
        writerThread = new Thread() {
            public void run() {
                writePackets();
            }
        };
        writerThread.setName("Packet Writer");
        writerThread.setDaemon(true);
        done = false;
        writerThread.start();
    }

    public void workerThreadSendPacket(SendTask packet) {
        sendPacket(packet);
    }

    private void sendPacket(SendTask packet) {
        // 如果线程还在while
        if (!done) {
            try {
                queue.put(packet);
            } catch (InterruptedException ie) {
                ie.printStackTrace();
                return;
            }
            synchronized (queue) {
                queue.notifyAll();
            }
        }

    }

    private void sendPacket(SendTask packet, boolean front) {
        // 如果线程还在while
        if (!done) {
            try {
                if (!front) {
                    queue.put(packet);
                } else {
                    List<SendTask> lists = new ArrayList<SendTask>();
                    queue.drainTo(lists);
                    queue.clear();
                    queue.put(packet);
                    queue.addAll(lists);
                }
            } catch (InterruptedException ie) {
                ie.printStackTrace();
                return;
            }
            synchronized (queue) {
                queue.notifyAll();
            }
        }

    }


    /**
     * Sends the specified packet to the server.
     *
     * @param packet the packet to send.
     */
    public void mainThreadSendPacket(final SendTask packet) {
        XTUtils.postToWorkerThread(new Runnable() {

            @Override
            public void run() {
                sendPacket(packet);
            }
        });

    }

    public void mainThreadSendPacketFront(final SendTask packet) {
        XTUtils.postToWorkerThread(new Runnable() {

            @Override
            public void run() {
                sendPacket(packet, true);
            }
        });

    }

    /**
     * Starts the packet writer thread and opens a connection to the server. The
     * packet writer will continue writing packets until {@link #shutdown} or an
     * error occurs.
     */
    public synchronized void startup() {
        if (writerThread == null) {
            initThread();
        } else {
            if (writerThread.isAlive()) {
                Log("startup fail writerThread.isAlive() is true");
            } else {
                writerThread.interrupt();
                writerThread = null;
                initThread();
            }
        }
    }

    /**
     * @return
     */
    public boolean isRun() {
        if (writerThread != null && writerThread.isAlive()) {
            return true;
        }
        return false;
    }

    private XlinkTcpService tcpService;
    private OutputStream tcpWriter;
    private XlinkUdpService udpService;
    private DatagramSocket udpSocket;

    public void initTcpServer(XlinkTcpService tcpService,
                              OutputStream outputStream) {
        this.tcpService = tcpService;
        this.tcpWriter = outputStream;
    }

    public void initUdpServer(XlinkUdpService udpService,
                              DatagramSocket udpSocket) {
        this.udpService = udpService;
        this.udpSocket = udpSocket;
    }

    /**
     * Starts the keep alive process. A white space (aka heartbeat) is going to
     * be sent to the server every 90 seconds (by default) since the last stanza
     * was sent to the server.
     */
    public void shutdown() {
        writerThread = null;
        done = true;
        synchronized (queue) {
            queue.notifyAll();
            queue.clear();
        }
    }

    /**
     * 清空消息队列
     */
    public void clearPacketQueue() {
        synchronized (queue) {
            queue.notifyAll();
            queue.clear();
        }
    }

    /**
     * 获取下一个包
     *
     * @return
     */
    private SendTask _nextPacket() {
        SendTask packet = null;
        while (!done && (packet = queue.poll()) == null) {
            try {
                synchronized (queue) {
                    queue.wait();
                }
            } catch (InterruptedException ie) {
            }
        }
        if (packet != null) {
            return packet;
        } else {
            return null;
        }
    }

    private void Log(String msg) {
        MyLog.e(" Write", msg);
    }

    /**
     * 把数据发出去
     */
    private void writePackets() {

        while (!done) {
            SendTask task = _nextPacket();
            // 如果任务是空的
            if (task == null) {
                Log("writePackets task null");
                continue;
            }
            // 如果有数据监听，就把任务放到队列里，等待数据返回 回调
            if (task.getListener() != null && task.getMeesagid() != null) {
                Packet.put(task.getMeesagid(), task); // 添加队列
                task.startTime();// 启动定时器,判断数据超时
            }

            EncodeBuffer buffer = task.getEncodeBuff();
            if (buffer == null) {
                Log("writePackets EncodeBuffer null");
                continue;
            }
            // tcp的数据包
            if (buffer.getChannel_type() == SdkConstants.PACKET_TYPE_TCP) {
                sendTcpData(task);
            }// udp的数据包
            else if (buffer.getChannel_type() == SdkConstants.PACKET_TYPE_UDP) {
                sendUdpData(task);
            }
        }
        Log("write therad logout done:" + done);
        // TODO 这里读的线程 退出了 需要做什么事情呢？

    }

    /**
     * 发送 tcp 的数据
     *
     * @param task
     */
    public void sendTcpData(SendTask task) {
        if (tcpWriter == null) {
            // 这里是未初始化
            return;
        }

        try {
//	    Log("TCP send :" + task.getEncodeBuff()+"data->"+(XTUtils.getHexBinString(task.getEncodeBuff().buff.array())));
            //Log("TCP send :" + task.getEncodeBuff());
            tcpWriter.write(task.getEncodeBuff().buff.array());
        } catch (IOException e) {
            // e.printStackTrace();
            // 发送tcp数据失败
            XlinkTcpService.getInstance().shutdown(true,
                    XlinkCode.CLOUD_STATE_DISCONNECT, true);
        }
    }

    /**
     * 发送 udp 的数据
     *
     * @param task
     */
    public void sendUdpData(SendTask task) {
        if (udpSocket == null || task == null) {
            return;
        }
        EncodeBuffer buffer = task.getEncodeBuff();

        DatagramPacket packet = new DatagramPacket(buffer.buff.array(),
                buffer.buff.array().length);

        packet.setAddress(buffer.getAddress());
        packet.setPort(buffer.getPort());

        String dev = "";
        if (task.getDevice() != null) {
            dev = task.getDevice().toString();
        }
        Log("udp sendData device:" + dev + " len :" + packet.getLength()
                + " type:" + buffer.getType() + " addr:" + buffer.getAddress() + " port:" + buffer.getPort());
        try {
            udpSocket.send(packet);
            if (buffer.getType() == SdkConstants.TYPE_LOCAL_PIPE) {
            }
        } catch (IOException e) {
            Log("udp socket error");
            // 这里是发送异常
            XlinkUdpService.getInstance().shutdown(true,
                    XlinkCode.LOCAL_THREAD_ERROR);
        }

    }
}
