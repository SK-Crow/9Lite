package rt4;

import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URL;
import java.util.Hashtable;

/**
 * 2009Lite Android SignLink.
 *
 * <p>Same privileged request queue as the desktop client, backed by plain
 * worker threads instead of the AWT event queue, and with cache files in the
 * app's private files directory.</p>
 */
public final class SignLink implements Runnable {

	public static String javaVersion = "1.8";
	public static String osName = "android";
	public static String javaVendor = "Android";
	public static Method setFocusCycleRoot;
	public static Method setFocusTraversalKeysEnabled;
	public static final int clientMode = 1;

	private static final Hashtable fileCache = new Hashtable(16);
	private static volatile long breakConnectionsUntil = 0L;
	private static File homeDir;

	public FileOnDisk cacheData;
	public FileOnDisk cacheMasterIndex;
	public FileOnDisk uid;
	public FileOnDisk[] cacheIndexes;
	public Object applet;
	public Object eventQueue;

	private PrivilegedRequest requestQueueHead = null;
	private PrivilegedRequest requestQueueTail = null;
	private boolean stop = false;
	private final String cacheSubDir;
	private final int cacheId;
	private final Thread thread;

	public static void setHomeDir(File dir) {
		homeDir = dir;
	}

	public static File getHomeDir() {
		if (homeDir == null) {
			String prop = System.getProperty("9lite.home");
			if (prop != null && !prop.isEmpty()) {
				homeDir = new File(prop);
			} else {
				homeDir = new File(System.getProperty("java.io.tmpdir", "/tmp"));
			}
		}
		return homeDir;
	}

	public static File getFile(String cacheSubDir, int storeId, String name) {
		File cachedFile = (File) fileCache.get(name);
		if (cachedFile != null) {
			return cachedFile;
		}
		File dir = new File(getHomeDir(), "cache");
		if (cacheSubDir != null && !cacheSubDir.isEmpty()) {
			dir = new File(dir, cacheSubDir);
		}
		if (!dir.exists()) {
			dir.mkdirs();
		}
		File file = new File(dir, name);
		try {
			if (!file.exists()) {
				file.createNewFile();
			}
			RandomAccessFile randomAccessFile = new RandomAccessFile(file, "rw");
			int firstByte = randomAccessFile.read();
			randomAccessFile.seek(0L);
			randomAccessFile.write(firstByte);
			randomAccessFile.seek(0L);
			randomAccessFile.close();
		} catch (Exception ex) {
			ex.printStackTrace();
		}
		fileCache.put(name, file);
		return file;
	}

	public SignLink(Object applet, int cacheId, String cacheSubDir, int archiveCount) throws Exception {
		this.cacheSubDir = cacheSubDir;
		this.cacheId = cacheId;
		this.applet = applet;
		File prefsDir = getHomeDir();
		if (!prefsDir.exists()) {
			prefsDir.mkdirs();
		}
		this.uid = new FileOnDisk(getFile(null, this.cacheId, "random.dat"), "rw", 25L);
		this.cacheData = new FileOnDisk(getFile(this.cacheSubDir, this.cacheId, "main_file_cache.dat2"), "rw", 104857600L);
		this.cacheMasterIndex = new FileOnDisk(getFile(this.cacheSubDir, this.cacheId, "main_file_cache.idx255"), "rw", 1048576L);
		this.cacheIndexes = new FileOnDisk[archiveCount];
		for (int i = 0; i < archiveCount; i++) {
			this.cacheIndexes[i] = new FileOnDisk(getFile(this.cacheSubDir, this.cacheId, "main_file_cache.idx" + i), "rw", 1048576L);
		}
		this.stop = false;
		this.thread = new Thread(this, "SignLink");
		this.thread.setPriority(10);
		this.thread.setDaemon(true);
		this.thread.start();
	}

	public void breakConnection() {
		breakConnectionsUntil = MonotonicClock.currentTimeMillis() + 5000L;
	}

	public boolean isFullScreenSupported() {
		return false;
	}

	public PrivilegedRequest openPreferences(String cacheSubDir) {
		PrivilegedRequest request = new PrivilegedRequest();
		try {
			File prefs = new File(getHomeDir(), "jagex_" + cacheSubDir + "_preferences.dat");
			request.objectArg = cacheSubDir;
			request.result = new FileOnDisk(prefs, "rw", 10000L);
			request.status = 1;
		} catch (Throwable ex) {
			request.status = 2;
		}
		return request;
	}

	public PrivilegedRequest setCursor(Object component, int[] pixels, int height, int width, Object hotSpot) {
		PrivilegedRequest request = new PrivilegedRequest();
		request.status = 1;
		return request;
	}

	private PrivilegedRequest enqueue(int type, int intArg1, Object objectArg, int intArg2) {
		PrivilegedRequest request = new PrivilegedRequest();
		request.intArg1 = intArg1;
		request.intArg2 = intArg2;
		request.type = type;
		request.objectArg = objectArg;
		synchronized (this) {
			if (this.requestQueueTail == null) {
				this.requestQueueTail = this.requestQueueHead = request;
			} else {
				this.requestQueueTail.next = request;
				this.requestQueueTail = request;
			}
			this.notify();
		}
		return request;
	}

	public PrivilegedRequest exitFullScreen(Object frame) {
		PrivilegedRequest request = new PrivilegedRequest();
		request.status = 1;
		return request;
	}

	public PrivilegedRequest openUrlStream(URL url) {
		return this.enqueue(4, 0, url, 0);
	}

	public PrivilegedRequest openSocket(String hostname, int port) {
		System.out.println("openSocket(" + hostname + ":" + port + ")");
		return this.enqueue(1, 0, hostname, port);
	}

	public PrivilegedRequest unloadGlNatives(Class targetClass) {
		PrivilegedRequest request = new PrivilegedRequest();
		request.status = 1;
		return request;
	}

	public PrivilegedRequest getDeclaredMethod(Class targetClass, Class[] parameterTypes, String name) {
		return this.enqueue(8, 0, new Object[]{targetClass, name, parameterTypes}, 0);
	}

	@Override
	public void run() {
		while (true) {
			PrivilegedRequest request;
			synchronized (this) {
				while (true) {
					if (this.stop) {
						return;
					}
					if (this.requestQueueHead != null) {
						request = this.requestQueueHead;
						this.requestQueueHead = this.requestQueueHead.next;
						if (this.requestQueueHead == null) {
							this.requestQueueTail = null;
						}
						break;
					}
					try {
						this.wait();
					} catch (InterruptedException ex) {
					}
				}
			}
			try {
				int type = request.type;
				Object[] args;
				if (type == 1) {
					if (breakConnectionsUntil > MonotonicClock.currentTimeMillis()) {
						throw new IOException();
					}
					request.result = new Socket(InetAddress.getByName((String) request.objectArg), request.intArg2);
				} else if (type == 2) {
					Thread thread = new Thread((Runnable) request.objectArg);
					thread.setDaemon(true);
					int priority = Math.max(Thread.MIN_PRIORITY, Math.min(Thread.MAX_PRIORITY, request.intArg2));
					thread.setPriority(priority);
					thread.start();
					request.result = thread;
				} else if (type == 3) {
					if (MonotonicClock.currentTimeMillis() < breakConnectionsUntil) {
						throw new IOException();
					}
					String ip = (request.intArg2 >> 24 & 0xFF) + "." + (request.intArg2 >> 16 & 0xFF) + "." + (request.intArg2 >> 8 & 0xFF) + "." + (request.intArg2 & 0xFF);
					request.result = InetAddress.getByName(ip).getHostName();
				} else if (type == 4) {
					if (breakConnectionsUntil > MonotonicClock.currentTimeMillis()) {
						throw new IOException();
					}
					request.result = new DataInputStream(((URL) request.objectArg).openStream());
				} else if (type == 8) {
					args = (Object[]) request.objectArg;
					if (((Class) args[0]).getClassLoader() == null) {
						throw new SecurityException();
					}
					request.result = ((Class) args[0]).getDeclaredMethod((String) args[1], (Class[]) args[2]);
				} else if (type == 9) {
					args = (Object[]) request.objectArg;
					if (((Class) args[0]).getClassLoader() == null) {
						throw new SecurityException();
					}
					request.result = ((Class) args[0]).getDeclaredField((String) args[1]);
				} else if (type == 12) {
					String cacheSubDir = (String) request.objectArg;
					File prefs = new File(getHomeDir(), "jagex_" + cacheSubDir + "_preferences.dat");
					request.result = new FileOnDisk(prefs, "rw", 10000L);
				} else if (type == 16) {
					request.result = null;
				} else {
					throw new Exception();
				}
				request.status = 1;
			} catch (Throwable ex) {
				request.status = 2;
			}
		}
	}

	public PrivilegedRequest loadGlNatives(Class targetClass) {
		PrivilegedRequest request = new PrivilegedRequest();
		request.status = 1;
		return request;
	}

	public void stop() {
		synchronized (this) {
			this.stop = true;
			this.notifyAll();
		}
		try {
			this.thread.join();
		} catch (InterruptedException ex) {
		}
		if (this.cacheData != null) {
			try {
				this.cacheData.close();
			} catch (IOException ex) {
			}
		}
		if (this.cacheMasterIndex != null) {
			try {
				this.cacheMasterIndex.close();
			} catch (IOException ex) {
			}
		}
		if (this.cacheIndexes != null) {
			for (int i = 0; i < this.cacheIndexes.length; i++) {
				if (this.cacheIndexes[i] != null) {
					try {
						this.cacheIndexes[i].close();
					} catch (IOException ex) {
					}
				}
			}
		}
		if (this.uid != null) {
			try {
				this.uid.close();
			} catch (IOException ex) {
			}
		}
	}

	public Object getAudioSource() {
		return null;
	}

	public PrivilegedRequest getDeclaredField(String name, Class targetClass) {
		return this.enqueue(9, 0, new Object[]{targetClass, name}, 0);
	}

	public PrivilegedRequest getReverseDns(int ip) {
		return this.enqueue(3, 0, null, ip);
	}

	public PrivilegedRequest enterFullScreen(int bitDepth, int height, int width) {
		PrivilegedRequest request = new PrivilegedRequest();
		request.status = 2;
		return request;
	}

	public PrivilegedRequest startThread(int priority, Runnable runnable) {
		return this.enqueue(2, 0, runnable, priority);
	}

	public PrivilegedRequest openUrl(String url) {
		return this.enqueue(16, 0, url, 0);
	}

	public PrivilegedRequest getDisplayModes() {
		PrivilegedRequest request = new PrivilegedRequest();
		request.status = 2;
		return request;
	}
}
