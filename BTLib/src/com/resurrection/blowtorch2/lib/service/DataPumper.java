/*
 * Copyright (C) Dan Block 2013
 */
package com.resurrection.blowtorch2.lib.service;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.math.BigInteger;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ProtocolException;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

import javax.net.ssl.SSLHandshakeException;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.SystemClock;
import android.util.Log;

/** Data pumper thread implementation. This object manages itself as a thread, as well as a child
 * thread process to write output data to. */
public class DataPumper extends Thread {

	/** How long to give the writer thread to stop before closing the socket regardless. */
	private static final int WRITER_SHUTDOWN_WAIT_MS = 2000;
	/** Constant indicating the socket polling loop. */
	public static final int MESSAGE_RETRIEVE = 100;
	/** Constant indicating orderly shutdown via user. */
	public static final int MESSAGE_END = 102;
	/** Constant indicating that data transfer should begin. */
	public static final int MESSAGE_INITXFER = 103;
	/** Constant indicating the end of the data transfer. */
	public static final int MESSAGE_ENDXFER = 104;
	/** Contant indicating that compression should start. */
	public static final int MESSAGE_COMPRESS = 105;
	/** Constant indicating that compression should end. */
	public static final int MESSAGE_NOCOMPRESS = 106;
	/** Constant indicating that throttling should begin. */
	public static final int MESSAGE_THROTTLE = 108;
	/** Constant indicating that throttling should end. */
	public static final int MESSAGE_NOTHROTTLE = 109;
	/** How long {@link java.net.Socket#connect} may take. Not a read timeout —
	 *  {@code setSoTimeout(0)} leaves reads waiting forever, by design. */
	private static final int SOCKET_TIMEOUT = 14000;
	/** For putting {@link #SOCKET_TIMEOUT} into a sentence. */
	private static final int MILLIS_PER_SECOND = 1000;
	/** Socket buffer size. */
	private static final int SOCKET_BUFFER_SIZE = 1024;
	/** Throttling delay. */
	private static final int THROTTLE_DELAY = 1500;
	/** Working buffer size for the decompression routine. */
	private static final int DECOMPRESSION_BUFFER_SIZE = 256;
	/** The handler for this thread. */
	private Handler mHandler = null;
	private final ReadPace mPace = new ReadPace();
	/** Wait before the next read, set by each read. */
	private int mNextReadDelay = ReadPace.NORMAL_MS;
	/** The input stream from the socket. */
	private InputStream mReader = null;
	/** The handler to communicate progress and data with. */
	private Handler mReportTo = null;
	/** The compression state. */
	private boolean mCompressed = false;
	/** Zlib inflater object. */
	private Inflater mDecompressor = null;
	/** Indicates the throttling state. */
	private boolean mThrottle = false;
	/** Holder for the output writer thread. */
	private OutputWriterThread mWriterThread = null;
	/** Holder for the host name for the connection. */
	private String mHost = "";
	/** Holder for the port number for the connection. */
	private int mPort;
	/** Holder for the actual socket used to communicate with. */
	private Socket mSocket = null;
	/** Connect over TLS. Set once at construction from the world's setting. */
	private boolean mUseTls = false;
	/** Tracker for MCCP Corruption. */
	private boolean mCorrupted = false;
	/** Tracker for the intention of corrupting the mccp stream. */
	private boolean mDoCorrupt = false;
	/** Set once decompression has thrown. Everything the server still sends is
	 ** compressed, so it must be dropped rather than shown as text — dumping it
	 ** is what put a screenful of binary in front of the player on Achaea. */
	private boolean mMccpBroken = false;
	/** Tracker for if we are connected or not. */
	private boolean mConnected = false;
	/** Tracker for the intention of closing the socket. */
	private boolean mClosing = false;
	/** Null unless {@code .probe connection on}. One reference compare per read/write. */
	private volatile ConnectionHealthProbe mHealth;
	/** Last successful socket read, {@link SystemClock#uptimeMillis()}, 0 if none. */
	private volatile long mLastRxUptime;
	/** Last successful socket write, same clock, 0 if none. */
	private volatile long mLastTxUptime;
	/** Init already posted MESSAGE_DODIALOG — skip duplicate MESSAGE_DISCONNECTED. */
	private boolean mConnectFailureReported = false;
	/** Written once, after TCP and TLS, before the writer thread and the first read.
	 *  Null when no plugin returned bytes. */
	private final byte[] mPreamble;
	
	/** Generic constructor.
	 * 
	 * @param host Host name for the connection.
	 * @param port Port number to use.
	 * @param useTls True to put TLS on the socket before anything reads it.
	 * @param useme Handler to report to when interesting things happen.
	 * @param preamble Exact bytes to flush before the first read. Null or empty
	 *        writes nothing. Copied here so a later edit of the caller's array
	 *        cannot change what goes on the wire.
	 */
	public DataPumper(final String host, final int port, final boolean useTls,
			final Handler useme, final byte[] preamble) {
		this.mHost = host;
		this.mPort = port;
		this.mUseTls = useTls;
		mReportTo = useme;
		if (preamble == null || preamble.length == 0) {
			mPreamble = null;
		} else {
			mPreamble = Arrays.copyOf(preamble, preamble.length);
		}
	}

	/**
	 * Flush {@code preamble} as application data. Null, empty, or a null stream
	 * writes nothing and does not flush. Callers use this before starting the
	 * writer and before the first read.
	 */
	static void writePreamble(final OutputStream out, final byte[] preamble) throws IOException {
		if (out == null || preamble == null || preamble.length == 0) {
			return;
		}
		out.write(preamble);
		out.flush();
	}
	
	/** Sends data to the socket asynchronously.
	 * 
	 * @param data the bytes to send to the server.
	 */
	public final void sendData(final byte[] data) {
		if (mWriterThread == null || mWriterThread.mOutputHandler == null) {
			com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor(
					"DataPumper.sendData",
					new IllegalStateException("output writer not ready"));
			return;
		}
		Message msg = mWriterThread.mOutputHandler.obtainMessage(OutputWriterThread.MESSAGE_SEND, data);
		mWriterThread.mOutputHandler.sendMessage(msg);
	}
	
	/** Utility class for housing the output writer thread. */
	class OutputWriterThread extends Thread {
		/** Constant indicating orderly shutdown of this thread. */
		protected static final int MESSAGE_END = 101;
		/** Constant indicating that there is data to send. */
		protected static final int MESSAGE_SEND = 102;
		/** Abstraction from the raw stream. */
		private BufferedOutputStream mWriter = null;
		/** Handler for this thread. */
		private Handler mOutputHandler = null;
		
		/** Generic constructor. 
		 * 
		 * @param stream The stream from the socket to use when writing data.
		 */
		public OutputWriterThread(final BufferedOutputStream stream) {
			mWriter = stream;
		}
		@Override
		public void run() {
			setName("DataPumper-writer");
			Looper.prepare();
			mOutputHandler = new Handler(new WriteHandler());
			Looper.loop();
		}
	}
	
	/** The write queue is contained in this handler callback. */
	private class WriteHandler implements Handler.Callback {

		@Override
		public boolean handleMessage(final Message msg) {
			switch (msg.what) {
			case OutputWriterThread.MESSAGE_SEND:
				//this will always be the same thing.
				byte[] data = (byte[]) msg.obj;
				
				try {
					mWriterThread.mWriter.write(data);
					mWriterThread.mWriter.flush();
					noteTx(data == null ? 0 : data.length);
				} catch (IOException e1) {
					dispatchDialog(e1.getMessage());
					mConnected = false;
				}
				break;
			case OutputWriterThread.MESSAGE_END:
				Log.e("TEST", "OUTPUT WRITER THREAD SHUTTING DOWN");
				
				mWriterThread.mOutputHandler.getLooper().quit();
				break;
			default:
				break;
			}
			return true;
		}
		
	}
	
	/** Startup and initialization routine. */
	public final void init()  {
		this.setName("DataPumper");
		InetAddress addr = null;
		mClosing = false;
		
		sendWarning(new String(Colorizer.getBrightCyanColor() + "Attempting connection to: " + Colorizer.getBrightYellowColor() + mHost + ":" + mPort + "\n"
		// "Connect timeout", not "Timeout": SOCKET_TIMEOUT is only passed to
		// Socket.connect. setSoTimeout(0) below means reads never time out, so a
		// player reading this as "the client gives up after 14 s of silence" was
		// being told the opposite of what the socket does. The number comes from
		// the constant rather than the sentence, so the two cannot drift apart.
		+ Colorizer.getBrightCyanColor() + "Connect timeout: " + (SOCKET_TIMEOUT / MILLIS_PER_SECOND)
		+ " seconds." + Colorizer.getWhiteColor() + "\n"));
		
		try {
			addr = InetAddress.getByName(mHost);
		} catch (UnknownHostException e) {
			dispatchDialog("Unknown Host: " + e.getMessage());
			return;
		}
		
		String ip = addr.getHostAddress();
		
		if (!ip.equals(mHost)) {
			sendWarning(Colorizer.getBrightCyanColor() + "Looked up: " + Colorizer.getBrightYellowColor() + ip + Colorizer.getBrightCyanColor() + " for "
			+ Colorizer.getBrightYellowColor() + mHost + Colorizer.getWhiteColor() + "\n");
		}
		
		mSocket = new Socket();
		try {
			
			mSocket = new Socket();
			SocketAddress adr = new InetSocketAddress(addr, mPort);
			mSocket.setKeepAlive(true);
			mSocket.setSoTimeout(0);
			mSocket.connect(adr, SOCKET_TIMEOUT);
			if (mUseTls) {
				// Wrap the socket that is already connected rather than asking
				// the factory to dial: this keeps SOCKET_TIMEOUT governing the
				// TCP connect, which createSocket(host, port) would not.
				//
				// TLS goes on here, under everything else. MCCP inflates bytes
				// this class reads out of the socket's stream further down, so
				// the layering the protocols need — socket, then TLS, then
				// decompression — falls out of doing this before mReader is
				// built, and nothing in the MCCP path has to know.
				Socket secured = startTls(mSocket);
				if (secured == null) {
					return;
				}
				mSocket = secured;
			}
			// First application bytes. NAWS and the read loop both happen later.
			writePreamble(mSocket.getOutputStream(), mPreamble);
			sendWarning(Colorizer.getBrightCyanColor() + "Connected to: " + Colorizer.getBrightYellowColor() + mHost + Colorizer.getBrightCyanColor() + "!" + Colorizer.getWhiteColor() + "\n");
			
			mSocket.setSendBufferSize(SOCKET_BUFFER_SIZE);
			mWriterThread = new OutputWriterThread(new BufferedOutputStream(mSocket.getOutputStream()));
			mWriterThread.start();
			
			mConnected = true;
			mReader = new BufferedInputStream(mSocket.getInputStream());
			mDecompressor = new Inflater(false);
			
			mReportTo.sendEmptyMessage(Connection.MESSAGE_CONNECTED);
		} catch (SocketException e) {
			dispatchDialog("Socket Exception: " + e.getMessage());
		} catch (SocketTimeoutException e) {
			dispatchDialog("Operation timed out.");
		} catch (ProtocolException e) {
			dispatchDialog("Protocol Exception: " + e.getMessage());
		} catch (IOException e) {
			dispatchDialog("I/O error: " + e.getMessage());
		}
	}
	
	/**
	 * Put TLS on an already-connected socket, or explain why not.
	 *
	 * <p><b>Certificates are checked, including the host name.</b> A plain
	 * {@code SSLSocket} on Android validates the chain but <i>not</i> that the
	 * certificate belongs to the host you dialled — without the endpoint
	 * identification algorithm below, anyone holding any valid certificate can
	 * sit in the middle and the connection still looks encrypted. That would be
	 * decoration rather than security, so it is switched on explicitly.
	 *
	 * <p>Self-signed certificates are therefore refused, which some MUDs use.
	 * That is the deliberate first version: refusing is honest and the failure
	 * says what happened. Accepting them safely needs a remembered fingerprint
	 * and a dialog, and that is a bigger thing than a checkbox.
	 *
	 * @param plain the connected TCP socket to wrap.
	 * @return the TLS socket, or null when the handshake failed — in which case
	 *         the player has already been told and the caller must give up.
	 */
	private Socket startTls(final Socket plain) {
		try {
			SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
			// autoClose true: closing the TLS socket must close the TCP one under
			// it, or killNetThreads leaves the connection half-shut.
			SSLSocket tls = (SSLSocket) factory.createSocket(plain, mHost, mPort, true);
			SSLParameters params = tls.getSSLParameters();
			params.setEndpointIdentificationAlgorithm("HTTPS");
			tls.setSSLParameters(params);
			tls.setUseClientMode(true);
			tls.startHandshake();
			SSLSession session = tls.getSession();
			sendWarning(Colorizer.getBrightCyanColor() + "TLS: "
					+ Colorizer.getBrightYellowColor() + session.getProtocol()
					+ Colorizer.getBrightCyanColor() + ", cipher "
					+ Colorizer.getBrightYellowColor() + session.getCipherSuite()
					+ Colorizer.getWhiteColor() + "\n");
			return tls;
		} catch (SSLHandshakeException e) {
			// The common one, and the one worth explaining: an expired,
			// self-signed or wrong-host certificate all land here, and "I/O
			// error" would send the player looking at their network.
			closeQuietly(plain);
			dispatchDialog("TLS failed: the server's certificate was not accepted.\n\n"
					+ e.getMessage()
					+ "\n\nA self-signed certificate will always fail here. If the"
					+ " world does not offer a real certificate, turn TLS off for"
					+ " it — the port is probably a plain one.");
			return null;
		} catch (IOException e) {
			closeQuietly(plain);
			dispatchDialog("TLS failed: " + e.getMessage());
			return null;
		}
	}

	/** Closing a socket we are already abandoning must not mask the real error. */
	private void closeQuietly(final Socket s) {
		try {
			if (s != null) {
				s.close();
			}
		} catch (IOException ignored) {
			// Nothing useful to do: the caller is reporting a worse failure.
		}
	}

	/** Quick little helper method to send off the error dialog.
	 * 
	 * @param str The message to put in the dialog.
	 */
	private void dispatchDialog(final String str) {
		mConnectFailureReported = true;
		mReportTo.sendMessage(mReportTo.obtainMessage(Connection.MESSAGE_DODIALOG, str));
	}
	
	/** Quick little helper method to send off a processor warning.
	 * 
	 * @param str The processor warning to send.
	 */
	public final void sendWarning(final String str) {
		mReportTo.sendMessage(mReportTo.obtainMessage(Connection.MESSAGE_PROCESSORWARNING, str));
		
	}
	
	@Override
	public final void run() {
		Looper.prepare();
		init();
		if (!mConnected || mReader == null) {
			// Failed DNS/TCP — exit cleanly. Leaving a Looper here made isAlive()==true
			// and blocked every later initXfer / MESSAGE_STARTUP until manual reconnect.
			Log.w("BlowTorch", "DataPumper connect failed for " + mHost + ":" + mPort);
			// init() already posted MESSAGE_DODIALOG for DNS/socket errors; a second
			// MESSAGE_DISCONNECTED would run doDisconnect(3s) on top of dispatchDialog(20s).
			if (mReportTo != null && !mConnectFailureReported) {
				mReportTo.sendEmptyMessage(Connection.MESSAGE_DISCONNECTED);
			}
			return;
		}
		mHandler = new Handler(new ReadHandler());
		mHandler.sendEmptyMessage(MESSAGE_RETRIEVE);
		Looper.loop();
	}
	
	/** The reader thread is managed by this handler callback. */
	private class ReadHandler implements Handler.Callback {
		@Override
		public boolean handleMessage(final Message msg) {
			//boolean doRestart = true;
			switch (msg.what) {
			case MESSAGE_THROTTLE:
				mThrottle = true;
				break;
			case MESSAGE_NOTHROTTLE:
				mHandler.removeMessages(MESSAGE_RETRIEVE);
				mThrottle = false;
				mHandler.sendEmptyMessage(MESSAGE_RETRIEVE);
				
				break;
			case MESSAGE_RETRIEVE:
				try {
					getData();
				}  catch (IOException e) {
					throw new RuntimeException(e);
				}
				break;
			case MESSAGE_END:
				shutdownSocket();
				break;
			case MESSAGE_INITXFER:
				break;
			case MESSAGE_ENDXFER:
				mHandler.removeMessages(MESSAGE_RETRIEVE);
				break;
			case MESSAGE_COMPRESS:
				// The answer the long wait was for; read on.
				mHandler.removeMessages(MESSAGE_RETRIEVE);
				mNextReadDelay = ReadPace.NORMAL_MS;
				try {
					useCompression((byte[]) msg.obj);
				} catch (UnsupportedEncodingException e) {
					throw new RuntimeException(e);
				}
				break;
			case MESSAGE_NOCOMPRESS:
				stopCompression();
				break;
			default:
				break;
			}
			if (!mHandler.hasMessages(MESSAGE_RETRIEVE) && mConnected && !mClosing
					&& msg.what != MESSAGE_END) {
				//only send if there are no messages already in queue.
				if (!mThrottle) {
					mHandler.sendEmptyMessageDelayed(MESSAGE_RETRIEVE, mNextReadDelay);
				} else {
					mHandler.sendEmptyMessageDelayed(MESSAGE_RETRIEVE, THROTTLE_DELAY);
				}
			}
			
			if(mClosing && msg.what != MESSAGE_END) {
				shutdownSocket();
			}
			return true;
		}

		private void shutdownSocket() {
			if (mHandler != null) {
				mHandler.removeMessages(MESSAGE_RETRIEVE);
			}
			Log.e("TEST", "DATA PUMPER STARTING END SEQUENCE");
			try {
				if (mWriterThread != null && mWriterThread.mOutputHandler != null) {
					mWriterThread.mOutputHandler.sendEmptyMessage(OutputWriterThread.MESSAGE_END);
					try {
						// Bounded, and deliberately so. MESSAGE_END only gets read when
						// the writer comes back round its loop; a writer blocked in a
						// send on a half-open socket never does. Waiting for it here
						// would be waiting for something that only the socket close
						// below can free — so give it a moment, then go and do that.
						mWriterThread.join(WRITER_SHUTDOWN_WAIT_MS);
						if (mWriterThread.isAlive()) {
							mWriterThread.interrupt();
							com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor(
									"DataPumper.shutdownSocket",
									new IllegalStateException("writer thread still running after "
											+ WRITER_SHUTDOWN_WAIT_MS + "ms; closing the socket anyway"));
						}
					} catch (InterruptedException e) {
						com.resurrection.blowtorch2.lib.util.BlowTorchLogger.logMinor(
								"DataPumper.shutdownSocket", e);
					}
				}
				if (mReader != null) {
					mReader.close();
				}
				if (mSocket != null) {
					mSocket.close();
				}
			} catch (IOException e1) {
				e1.printStackTrace();
			}
			Log.e("TEST", "Net reader thread stopping self.");
			
			Looper.myLooper().quit();
			DataPumper.this.interrupt();
			//Looper.myLooper().quit();
		}
	}
		
	/** Utility method to interrpt a blocked socket. */
	public final void interruptSocket() {
		try {
			mSocket.close();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
	
	/** Called when compression should be initated.
	 * 
	 * @param input The data to start the compression with. This is whatever followed IAC SB MCCP2 IAC SE
	 * @throws UnsupportedEncodingException Thrown when a String<==>byte[] conversion is given a bad encoding option.
	 */
	private void useCompression(final byte[] input) throws UnsupportedEncodingException {
		//Log.e("PUMP","COMPRESSION BEGINNING NOW!");
		mCompressed = true;
		mCorrupted = false;
		if (input == null) {
			return;
		}
		if (input.length > 0) {
			byte[] data = doDecompress(input);
			if (data == null) { return; }
			Message msg = mReportTo.obtainMessage(Connection.MESSAGE_PROCESS, data); //get a send data message.
			synchronized (mReportTo) {
				mReportTo.sendMessage(msg); //report to mom and dad.
			}
		}
	}
	
	/** Utility method to set the compression use flag. */
	private void stopCompression() {
		mCompressed = false;
	}
		
	/** Utility method to convert byte[] to a hex string.
	 * 
	 * @param bytes The byte array to convert.
	 * @return The hex string representation.
	 */
	public static String toHex(final byte[] bytes) {
	    BigInteger bi = new BigInteger(1, bytes);
	    return String.format("%0" + (bytes.length << 1) + "X", bi);
	}

	/** The main data fetching routine. This takes care of reading data, managing disconnection and decompression.
	 * 
	 * @throws IOException Thrown when there is a problem with the socket.
	 */
	private void getData() throws IOException {
		int numtoread = 0;
		try {
			numtoread = mReader.available();
		} catch (IOException e) {
			if (!mClosing) {
				Log.w("BlowTorch", "Socket available() failed — disconnect", e);
				mReportTo.sendEmptyMessage(Connection.MESSAGE_DISCONNECTED);
			}
			mConnected = false;
			return;
			
		}
		if (numtoread < 1) {
			mReader.mark(1);
			try {
				if (mReader.read() == -1) {
					if (!mClosing) {
						Log.w("BlowTorch", "Connection terminated by peer (EOF)");
						sendWarning("\n" + Colorizer.getRedColor() + "Connection terminated by peer." + Colorizer.getWhiteColor() + "\n");
						mReportTo.sendEmptyMessage(Connection.MESSAGE_TERMINATED_BY_PEER);
					}
					mConnected = false;
					return;
				}
				mReader.reset();
				numtoread = mReader.available();
				if (numtoread < 1) {
					numtoread = 1;
				}
			} catch (IOException e) { 
				e.printStackTrace();
				if (!mClosing) {
					Log.w("BlowTorch", "Socket probe read failed — disconnect", e);
					mReportTo.sendEmptyMessage(Connection.MESSAGE_DISCONNECTED);
				}
				mConnected = false;
				return;
			}
		}
		if (numtoread >= 1) {
			byte[] data = new byte[numtoread];
			try {
				mReader.read(data, 0, numtoread);
				noteRx(numtoread);
			} catch (IOException e) {
				if (!mClosing) {
					Log.w("BlowTorch", "Socket read failed — disconnect", e);
					mReportTo.sendEmptyMessage(Connection.MESSAGE_DISCONNECTED);
				}
				mConnected = false;
			}
			
			if (mMccpBroken) {
				// Stream is still zlib on the wire; Connection is tearing us down
				// for a reconnect without MCCP. Read and drop, never display.
				return;
			}

			mNextReadDelay = mCompressed ? mPace.afterCompressed() : mPace.afterPlain(data);

			if (mCompressed) {
				data = doDecompress(data);
				if (data == null) { return; }
			}
			
			if (mReportTo != null) {
				Message msg = mReportTo.obtainMessage(Connection.MESSAGE_PROCESS, data); //get a send data message.
				synchronized (mReportTo) {
					mReportTo.sendMessage(msg); //report to mom and dad.
				}
			} 

			data = null; //free data to the garbage collector.
		}
	}
		
	/** The workhorse decompression rotine.
	 * 
	 * @param data Bytes in.
	 * @return Bytes out.
	 * @throws UnsupportedEncodingException Thown when there is a a problem with string encoding.
	 */
	private byte[] doDecompress(final byte[] data) throws UnsupportedEncodingException {
		int count = 0;
		
		byte[] decompressedData = null;
		
		if (mDoCorrupt) {
			mDoCorrupt = false;
			if (data.length > 1) {
				mDecompressor.setInput(data, 1, data.length - 1);
			}
		} else {
			mDecompressor.setInput(data, 0, data.length);
		}
		
		byte[] tmp = new byte[DECOMPRESSION_BUFFER_SIZE];
		
		while (!mDecompressor.needsInput()) {
			try {
				count = mDecompressor.inflate(tmp, 0, tmp.length);
			} catch (DataFormatException e) {
				Log.w("BlowTorch", "MCCP inflate failed — falling back to plain telnet", e);
				mDecompressor = new Inflater(false);
				mCompressed = false;
				mCorrupted = true;
				mMccpBroken = true;
				if (mReportTo != null) {
					mReportTo.sendEmptyMessage(Connection.MESSAGE_MCCPFATALERROR);
				}
				return null;
			}
			if (mDecompressor.finished()) {
				int pos = data.length - mDecompressor.getRemaining();
				int length = mDecompressor.getRemaining();
				ByteBuffer b = ByteBuffer.allocate(length);
				b.put(data, pos, length);
				b.rewind();
				mNextReadDelay = mPace.afterPlain(b.array());
				if (mReportTo != null) {
					Message msg = mReportTo.obtainMessage(Connection.MESSAGE_PROCESS, b.array()); //get a send data message.
					synchronized (mReportTo) {
						mReportTo.sendMessage(msg); //report to mom and dad.
					}
				} 
				mCompressed = false;
				mDecompressor = new Inflater(false);
				mCorrupted = false;
				return null;
			}
			if (decompressedData == null && count > 0) {
				ByteBuffer dcStart = ByteBuffer.allocate(count);
				dcStart.put(tmp, 0, count);
				decompressedData = dcStart.array();
			} else { //already have data, append tmp to us
				if (count > 0) { //only perform this step if the inflation yielded results.
				ByteBuffer tmpbuf = ByteBuffer.allocate(decompressedData.length + count);
				tmpbuf.put(decompressedData, 0, decompressedData.length);
				tmpbuf.put(tmp, 0, count);
				tmpbuf.rewind();
				decompressedData = tmpbuf.array();
				}
			}
		} //end while
		if (mCorrupted) {
			return null;
		} else {
			return decompressedData;
		}
	}

	/** Utility function to corrup the MCCP stream. */
	public final void corruptMe() {
		mDoCorrupt = true;
	}

	/** Utility method to get if the socket is connected. 
	 * 
	 * @return Weather or not the socket is connected.
	 */
	public final boolean isConnected() {
		return mConnected;
	}

	void setHealthProbe(final ConnectionHealthProbe probe) {
		mHealth = probe;
	}

	private void noteRx(final int bytes) {
		long now = SystemClock.uptimeMillis();
		mLastRxUptime = now;
		ConnectionHealthProbe h = mHealth;
		if (h != null) {
			h.recordRx(now, bytes);
		}
	}

	private void noteTx(final int bytes) {
		long now = SystemClock.uptimeMillis();
		mLastTxUptime = now;
		ConnectionHealthProbe h = mHealth;
		if (h != null) {
			h.recordTx(now, bytes);
		}
	}

	void fillHealthLive(final ConnectionHealthProbe.Live live) {
		if (live == null) {
			return;
		}
		live.pumpConnected = mConnected;
		live.closing = mClosing;
		live.compressed = mCompressed;
		live.lastRxUptime = mLastRxUptime;
		live.lastTxUptime = mLastTxUptime;
		live.pumpThread = ConnectionHealthProbe.describeThread(this, 8);
		live.writerThread = ConnectionHealthProbe.describeThread(mWriterThread, 8);
		live.writerHasQueuedSend = mWriterThread != null && mWriterThread.mOutputHandler != null
				&& mWriterThread.mOutputHandler.hasMessages(OutputWriterThread.MESSAGE_SEND);
		if (mSocket == null) {
			live.socketPresent = false;
			return;
		}
		live.socketPresent = true;
		live.socketConnected = mSocket.isConnected();
		live.socketClosed = mSocket.isClosed();
		live.socketInputShutdown = mSocket.isInputShutdown();
		live.socketOutputShutdown = mSocket.isOutputShutdown();
		try {
			live.keepAlive = mSocket.getKeepAlive();
		} catch (SocketException e) {
			live.keepAlive = false;
		}
		try {
			live.soTimeoutMs = mSocket.getSoTimeout();
		} catch (SocketException e) {
			live.soTimeoutMs = -1;
		}
	}

	/** True while MCCP2 decompression is active on the inbound stream. */
	public final boolean isCompressed() {
		return mCompressed;
	}

	/** Utility method to close the socket, including the reader and writer threads. */
	public final void closeSocket() {
		try {
			mClosing = true;
			mConnected = false;
			if (mSocket != null) {
				mSocket.shutdownInput();
				mSocket.shutdownOutput();
				mSocket.close();
			}
			if (mReader != null) {
				mReader.close();
			}
			mSocket = null;
			this.interrupt();
		} catch (IOException e) {
			e.printStackTrace();
		}
		
	}
	
	/** Getter for mHandler.
	 * 
	 * @return The mHandler handler for the reader thread.
	 */
	public final Handler getHandler() {
		return mHandler;
	}
		
}
