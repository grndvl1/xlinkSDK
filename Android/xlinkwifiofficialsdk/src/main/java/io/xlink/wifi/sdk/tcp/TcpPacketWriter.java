package io.xlink.wifi.sdk.tcp;

import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.XlinkTcpService;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.SendTask;
import io.xlink.wifi.sdk.util.MyLog;
import java.io.IOException;
import java.io.OutputStream;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * 发包（已经废弃,使用PacketWriter代替）
 * 
 * @author Liuxy
 * @2014-5-29上午11:52:03 </br>
 */
@Deprecated
public class TcpPacketWriter {
    private Thread writerThread;
    private OutputStream writer;
    private XlinkTcpService service;
    private final BlockingQueue<byte[]> queue;
    public Boolean done;

    /**
     * Timestamp when the last stanza was sent to the server. This information
     * is used by the keep alive process to only send heartbeats when the
     * connection has been idle.
     */
    public long lastActive;

    /**
     * Creates a new packet writer with the specified connection.
     * 
     * @param connection
     *            the connection.
     */
    public TcpPacketWriter(XlinkTcpService service) {
	this.queue = new ArrayBlockingQueue<byte[]>(500, true);
	this.service = service;
	init();
    }

    /**
     * Initializes the writer in order to be used. It is called at the first
     * connection and also is invoked if the connection is disconnected by an
     * error.
     */
    public void init() {

	done = false;

	writerThread = new Thread() {
	    public void run() {
		writePackets(this);
	    }
	};
	writerThread.setName("Tcp Packet Writer");
	writerThread.setDaemon(true);
    }

    /**
     * Sends the specified packet to the server.
     * 
     * @param packet
     *            the packet to send.
     */
    public void sendPacket(SendTask packet) {
	if (!done) {
	    if (packet.getListener() != null) {
		if (packet.getMeesagid() != null) {
		    // 这里就是有messag id
		    Packet.put(packet.getMeesagid(), packet);
		    packet.startTime();
		}
	    }
	    try {
		queue.put(packet.getBuff().array());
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
     * Starts the packet writer thread and opens a connection to the server. The
     * packet writer will continue writing packets until {@link #shutdown} or an
     * error occurs.
     */
    public void startup() {
	if (writerThread != null && writerThread.isAlive()) {
	    writerThread.interrupt();
	}
	writerThread.start();
    }

    /**
     * Starts the keep alive process. A white space (aka heartbeat) is going to
     * be sent to the server every 90 seconds (by default) since the last stanza
     * was sent to the server.
     */
    /**
     * 心跳次数
     */
    public static int sendHeartPackCount = 0;

    public void shutdown() {
	done = true;
	synchronized (queue) {
	    queue.notifyAll();
	}
    }

    private byte[] _nextPacket() {
	byte[] packet = null;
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
	MyLog.e("Write", msg);
    }

    /**
     * 把数据发出去
     * 
     * @param thisThread
     */
    private void writePackets(Thread thisThread) {
	try {
	    // && (writerThread == thisThread)
	    while (!done) {
		byte[] packet = _nextPacket();
		if (packet != null) {
		    synchronized (writer) {
			writer.write(packet, 0, packet.length);
			writer.flush();
			// for (byte b : packet) {
			// Log(XTUtils.getBinString(b));
			// }
		    }
		}
	    }
	    Log("write therad logout");
//	    service.shutdown(true, XlinkCode.LOGIN_STATE_DISCONNECT);
	} catch (IOException ioe) {
	    ioe.printStackTrace();
	    Log("write therad err logout");
//	    service.shutdown(true, XlinkCode.LOGIN_STATE_DISCONNECT);
	}
    }
}
