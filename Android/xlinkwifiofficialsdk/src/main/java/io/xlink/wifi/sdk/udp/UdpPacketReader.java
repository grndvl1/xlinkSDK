package io.xlink.wifi.sdk.udp;

import android.util.Log;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

import io.xlink.wifi.sdk.XlinkAgent;
import io.xlink.wifi.sdk.XlinkCode;
import io.xlink.wifi.sdk.XlinkUdpService;
import io.xlink.wifi.sdk.buffer.ReadBuffer;
import io.xlink.wifi.sdk.decoder.PacketDecoder;
import io.xlink.wifi.sdk.decoder.ReciveTask;
import io.xlink.wifi.sdk.global.XlinkProperty;
import io.xlink.wifi.sdk.util.MyLog;
import io.xlink.wifi.sdk.util.XTUtils;
import io.xlink.wifi.sdk.util.XlinkDTSLUtils;

public class UdpPacketReader {

    private static final String LOG_TAG = "PacketReader";

    private Thread readerThread;
    private XlinkUdpService service;
    private boolean done;
    private DatagramSocket socket;

    public UdpPacketReader(final XlinkUdpService service, DatagramSocket socket) {
	this.service = service;
	this.socket = socket;
	this.init();
    }

    /**
     * Initializes the reader in order to be used. The reader is initialized
     * during the first connection and when reconnecting due to an abruptly
     * disconnection.
     */
    protected void init() {
	done = false;
	readerThread = new Thread() {
	    @Override
	    public void run() {
		parsePackets(this);
	    }
	};
	readerThread.setName("UDP Packet Reader");
	readerThread.setDaemon(true);
    }

    /**
     * Starts the packet reader thread and returns once a connection to the
     * server has been established. A connection will be attempted for a maximum
     * of five seconds. An XMPPException will be thrown if the connection fails.
     * 
     *             if the server fails to send an opening stream back for more
     *             than five seconds.
     */
    public void startup() {
	readerThread.start();
	Log("reader Thread to start。");
    }

    String TAG_LOG = "PacketReader";

    public void Log(String msg) {
	//MyLog.e(TAG_LOG, msg);
    }

    /**
     * Shuts the packet reader down.
     */
    public void shutdown() {
	done = true;
    }

    long lastClickTime;
    byte[] message;
    DatagramPacket receivePacket;

    private void parsePackets(Thread thread) {
	try {

	    Log.e(LOG_TAG, "done" + done);
	    while (!done && (thread == readerThread) && socket != null) {
		// service.lock.acquire(); // 打开广播锁，接收数据。

		receivePacket = newPacket();
		socket.receive(receivePacket);

		// 先把数据给抛出去
		byte[] data = XTUtils.subBytes(receivePacket.getData(), 0,
			receivePacket.getLength());

			/*receivePacket.getSocketAddress();
			ReadBuffer readData = new ReadBuffer(data, 0);
			PacketDecoder.getInstance().dispatchInnerBuff(
					receivePacket.getAddress(), readData,
					receivePacket.getPort(),
					socket.getRemoteSocketAddress());*/

			Log.v("NDK", "udp收到的数据的port:"+receivePacket.getPort());

			if(XlinkAgent.getInstance().getUseDTLS() && receivePacket.getPort()!= XlinkProperty.DEVICE_PORT){
				//5987为扫描包不需要解密
				ReciveTask reciveTask=new ReciveTask();
				reciveTask.setReceivePacket(receivePacket);
				reciveTask.setRemoteSocket(socket.getRemoteSocketAddress());
				XlinkDTSLUtils.getInstance().putDecryptTask(reciveTask);
			}else{
				receivePacket.getSocketAddress();
				ReadBuffer readData = new ReadBuffer(data, 0);
				PacketDecoder.getInstance().dispatchInnerBuff(
						receivePacket.getAddress(), readData,
						receivePacket.getPort(),
						socket.getRemoteSocketAddress());
			}
		// if (socket.getReceiveBufferSize() > 0) {} else {
		// Log("socket.getReceiveBufferSize()==0");
		// try {
		// Thread.sleep(1000);
		// } catch (InterruptedException e) {
		// }
		// }
		// service.lock.release();
	    }
	    Log("read thread stop ");
	    // service.lock.release();// 释放广播锁，降低耗电
	} catch (IOException e) {
	    // e.printStackTrace();
	    // service.lock.release();
	    MyLog.e(LOG_TAG, "udp read error:" + e.getMessage());
	    if (!done) {
		notifyConnectionError(e);
	    }
	}
    }

    public DatagramPacket newPacket() {
	return new DatagramPacket(new byte[1024], 1024);
    }

	private void notifyConnectionError(Exception e) {

		done = true;
		if (XlinkAgent.getInstance().isStop) {
			return;
		}
		service.shutdown(true, XlinkCode.LOCAL_THREAD_ERROR);
		MyLog.e(LOG_TAG, e.getMessage());
	}

}
