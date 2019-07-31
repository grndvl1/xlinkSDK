package io.xlink.wifi.sdk.util;

import java.net.InetAddress;
import java.net.UnknownHostException;

public class DNSLookupThread extends Thread {
    private InetAddress addr;
    private String hostname;

    public DNSLookupThread(String hostname) {
	this.hostname = hostname;
    }

    public void run() {
	try {
	    InetAddress add = InetAddress.getByName(hostname);
	    set(add);
	} catch (UnknownHostException e) {
	}
    }

    private synchronized void set(InetAddress addr) {
	this.addr = addr;
    }

    public synchronized InetAddress getInetAddress() {
	if (null != this.addr) {
	    return addr;
	}
	return null;
    }
}