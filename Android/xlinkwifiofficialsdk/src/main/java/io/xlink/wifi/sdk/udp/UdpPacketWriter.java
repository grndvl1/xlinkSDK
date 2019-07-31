package io.xlink.wifi.sdk.udp;

import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.encoder.EncodeBuffer;
import io.xlink.wifi.sdk.encoder.Packet;
import io.xlink.wifi.sdk.encoder.SendTask;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import android.util.Log;

/**
 * 发包（已经废弃,使用PacketWriter代替）
 * 
 * @author Liuxy
 * @2014-5-29上午11:52:03 </br>
 */
@Deprecated
public class UdpPacketWriter {

    private Thread writerThread;
    private XlinkUdpService service;
    /**
     * 阻塞的容器 请确保 SendBuffer 不能是相同内存对象
     */
    private final BlockingQueue<EncodeBuffer> queue;

    private boolean done;
    DatagramSocket socket;

    /**
     * Timestamp when the last stanza was sent to the server. This information
     * is used by the keep alive process to only send heartbeats when the
     * connection has been idle.
     */

    public UdpPacketWriter(XlinkUdpService service, DatagramSocket socket) {
	this.queue = new ArrayBlockingQueue<EncodeBuffer>(500, true);
	this.service = service;
	this.socket = socket;
	init();
    }

    /**
     * Initializes the writer in order to be used. It is called at the first
     * connection and also is invoked if the connection is disconnected by an
     * error.
     */
    protected void init() {
	done = false;
	writerThread = new Thread() {
	    public void run() {
		writePackets(this);
	    }
	};
	writerThread.setName("XtService UDP Packet Writer");
	writerThread.setDaemon(true);
    }

    /**
     * Sends the specified packet to the server.
     * 
     * @param packet
     *            the packet to send.
     */
    public void sendPacket(SendTask task) {
	if (!done) {

	    if (task.getListener() != null && task.getMeesagid() != null) {
		// 这里就是有messag id
		Packet.put(task.getMeesagid(), task);
		task.startTime();
	    }
	    try {
		queue.put(task.getEncodeBuff());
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

	writerThread.start();
	Log("writerThread to start");
    }

    String TAG_LOG = "PacketWriter";

    public void Log(String msg) {
	Log.e(TAG_LOG, msg);
    }

    /**
     * Shuts down the packet writer. Once this method has been called, no
     * further packets will be written to the server.
     */
    public void shutdown() {
	done = true;
	synchronized (queue) {
	    queue.notifyAll();
	    queue.clear();
	}
    }

    /**
     * 获取下一个任务，当无下一个任务时，会柱塞住。<br>
     * 直到 queue.notify();
     * 
     * @return
     */
    private DatagramPacket _nextPacket() {
	EncodeBuffer sendBuf = null;
	// Wait until there's a packet or we're done.
	while (!done && (sendBuf = queue.poll()) == null) {
	    try {
		synchronized (queue) {
		    queue.wait();
		}
	    } catch (InterruptedException ie) {
	    }
	}
	DatagramPacket packet = null;
	if (sendBuf != null) {
	    packet = new DatagramPacket(sendBuf.buff.array(),
		    sendBuf.buff.array().length);
	    packet.setAddress(sendBuf.getAddress());
	    packet.setPort(sendBuf.getPort());
	    /*Log("udp sendData Port: " + packet.getPort() + " ip:"
		    + packet.getAddress() + " len :" + packet.getLength()
		    + " type:" + sendBuf.getType());*/
	}

	return packet;
    }

    private void writePackets(Thread thisThread) {
	try {

	    while (!done && (writerThread == thisThread)) {
		// String packet = nextPacket();
		DatagramPacket packet = _nextPacket();
		if (packet != null) {
		    // if (packet.getAddress() != null) {

		    socket.send(packet);
		    Log("发送成功:" + packet.getLength() + "  "
			    + packet.getAddress());
		}
	    }

	    // }
	} catch (IOException e) {
	    e.printStackTrace();
	    if (!done) {
		done = true;
	    }
	    queue.clear();
	    Log.e("PacketWriter", "IO异常");
	    service.shutdown(true, XlinkCode.LOCAL_THREAD_ERROR);
	}
    }

    /**
     * Starts the keep alive process. A white space (aka heartbeat) is going to
     * be sent to the server every 90 seconds (by default) since the last stanza
     * was sent to the server.
     */
    private boolean isKeepAlive = false;

    public boolean isKeepAlive() {
	return isKeepAlive;
    }

    public void stopKeepAlive() {
	isKeepAlive = false;
    }

    // Timer keepAliveTimer;
    // TimerTask keepAliveTask;
    //
    // public void startKeepAliveProcess() {
    // keepAliveTimer = new Timer();
    // keepAliveTask = new TimerTask() {
    //
    // @Override
    // public void run() {
    //
    // }
    // };
    // keepAliveTimer.schedule(keepAliveTask, 20 * 1000, 20 * 1000);
    // }

    // /**
    // * A TimerTask that keeps connections to the server alive by sending a
    // space
    // * character on an interval.
    // */
    // private class KeepAliveTask implements Runnable {
    //
    // private Thread thread;
    //
    // protected void setThread(Thread thread) {
    // this.thread = thread;
    // }
    //
    // public void run() {
    // while (!done && keepAliveThread == thread && isKeepAlive) {
    //
    // try {
    // Thread.sleep(20 * 1000);
    // } catch (InterruptedException ie) {
    // }
    // }
    // isKeepAlive = false;
    // }
    // }
}
