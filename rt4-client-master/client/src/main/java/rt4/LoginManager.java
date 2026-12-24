package rt4;

import com.jogamp.opengl.GLException;
import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;
import plugin.PluginRepository;

import java.io.IOException;
import java.net.Socket;

public class LoginManager {
	@OriginalMember(owner = "client!bg", name = "g", descriptor = "Lclient!i;")
	public static final Packet buffer = new Packet(5000);
	@OriginalMember(owner = "client!nd", name = "r", descriptor = "Lclient!na;")
	public static final JagString ZAP = JagString.parse("zap");
	@OriginalMember(owner = "client!ef", name = "h", descriptor = "Lclient!na;")
	public static final JagString UNZAP = JagString.parse("unzap");
	@OriginalMember(owner = "client!wj", name = "f", descriptor = "Lclient!na;")
	public static final JagString UNDERWATER_LOC_PREFIX = JagString.parse("ul");
	@OriginalMember(owner = "client!i", name = "ic", descriptor = "Lclient!na;")
	public static final JagString MAP_PREFIX = JagString.parse("m");
	@OriginalMember(owner = "client!wb", name = "e", descriptor = "Lclient!na;")
	public static final JagString LOC_PREFIX = JagString.parse("l");
	@OriginalMember(owner = "client!oe", name = "o", descriptor = "Lclient!na;")
	public static final JagString NPC_PREFIX = JagString.parse("n");
	@OriginalMember(owner = "client!nb", name = "a", descriptor = "Lclient!na;")
	public static final JagString UNDERWATER_MAP_PREFIX = JagString.parse("um");
	@OriginalMember(owner = "client!gm", name = "W", descriptor = "Lclient!na;")
	public static final JagString UNDERSCORE = JagString.parse("_");
	@OriginalMember(owner = "client!gd", name = "h", descriptor = "[I")
	public static final int[] WALL_ROTATION_FLAGS = new int[]{16, 32, 64, 128};
	@OriginalMember(owner = "client!rj", name = "Z", descriptor = "[I")
	public static final int[] decodedNpcRegions = new int[64];
	@OriginalMember(owner = "client!e", name = "Dc", descriptor = "Lclient!na;")
	public static final JagString LABELS_SUFFIX = JagString.parse("_labels");
	@OriginalMember(owner = "client!bh", name = "C", descriptor = "Lclient!na;")
	public static final JagString COMPLETE_PERCENT = JagString.parse("<br>(X100(U(Y");
	@OriginalMember(owner = "client!rl", name = "X", descriptor = "I")
	public static int hopStep = 0;
	@OriginalMember(owner = "client!sd", name = "X", descriptor = "Z")
	public static boolean pingFailed = false;
	@OriginalMember(owner = "client!sk", name = "ib", descriptor = "I")
	public static int hopTime = 0;
	@OriginalMember(owner = "client!vk", name = "b", descriptor = "I")
	public static int reply = -2;
	@OriginalMember(owner = "client!hd", name = "a", descriptor = "I")
	public static int loops = 0;
	@OriginalMember(owner = "client!ol", name = "V", descriptor = "I")
	public static int step = 0;
	@OriginalMember(owner = "client!qi", name = "A", descriptor = "I")
	public static int disallowResult = -1;
	@OriginalMember(owner = "client!wh", name = "s", descriptor = "I")
	public static int errors = 0;
	@OriginalMember(owner = "client!bj", name = "Y", descriptor = "I")
	public static int hopLoops = 0;
	@OriginalMember(owner = "client!pl", name = "i", descriptor = "I")
	public static int hopErrors = 0;
	@OriginalMember(owner = "client!pi", name = "P", descriptor = "J")
	public static long serverKey = 0L;
	@OriginalMember(owner = "client!af", name = "c", descriptor = "I")
	public static int loginType = -1;
	@OriginalMember(owner = "client!pg", name = "S", descriptor = "I")
	public static int staffModLevel = 0;
	@OriginalMember(owner = "client!ud", name = "O", descriptor = "I")
	public static int blackmarks = 0;
	@OriginalMember(owner = "client!jk", name = "G", descriptor = "Z")
	public static boolean playerUnderage = false;
	@OriginalMember(owner = "client!ql", name = "c", descriptor = "Z")
	public static boolean parentalChatConsent = false;
	@OriginalMember(owner = "client!qg", name = "W", descriptor = "Z")
	public static boolean playerMember = false;
	@OriginalMember(owner = "client!aa", name = "l", descriptor = "Z")
	public static boolean mapMembers = false;
	@OriginalMember(owner = "client!gm", name = "bb", descriptor = "Z")
	public static boolean mapQuickChat = false;
	@OriginalMember(owner = "client!c", name = "hb", descriptor = "Z")
	public static boolean parentalAdvertConsent = false;
	@OriginalMember(owner = "client!we", name = "H", descriptor = "[[B")
	public static byte[][] mapFilesBuffer;
	@OriginalMember(owner = "client!mf", name = "O", descriptor = "[[B")
	public static byte[][] locationMapFilesBuffer;
	@OriginalMember(owner = "client!cl", name = "V", descriptor = "[I")
	public static int[] underWaterLocationsMapFileIds;
	@OriginalMember(owner = "client!pg", name = "jb", descriptor = "[[B")
	public static byte[][] npcSpawnsFilesBuffer;
	@OriginalMember(owner = "client!client", name = "lb", descriptor = "[I")
	public static int[] mapFileIds;
	@OriginalMember(owner = "client!pa", name = "L", descriptor = "[[B")
	public static byte[][] underWaterMapFilesBuffer;
	@OriginalMember(owner = "client!fl", name = "D", descriptor = "[[I")
	public static int[][] regionsXteaKeys;
	@OriginalMember(owner = "client!te", name = "H", descriptor = "[I")
	public static int[] regionBitPacked;
	@OriginalMember(owner = "client!nm", name = "P", descriptor = "[I")
	public static int[] npcSpawnsFileIds;
	@OriginalMember(owner = "client!hk", name = "bb", descriptor = "[I")
	public static int[] underWaterMapFileIds;
	@OriginalMember(owner = "client!nj", name = "j", descriptor = "[I")
	public static int[] locationsMapFileIds;
	@OriginalMember(owner = "client!bi", name = "Y", descriptor = "[[B")
	public static byte[][] underWaterLocationsMapFilesBuffer;
	@OriginalMember(owner = "client!mh", name = "hb", descriptor = "Lclient!bn;")
	public static Map map;
	@OriginalMember(owner = "client!tb", name = "X", descriptor = "Lclient!se;")
	public static MapElementList mapElementList;
	@OriginalMember(owner = "client!ja", name = "n", descriptor = "I")
	public static int mapFlagX = 0;
	@OriginalMember(owner = "client!gk", name = "h", descriptor = "I")
	public static int mapFlagY = 0;
	@OriginalMember(owner = "client!qf", name = "M", descriptor = "I")
	public static int ticksSinceLastPacket = 0;
	@OriginalMember(owner = "client!nm", name = "U", descriptor = "I")
	public static int mapFilesMissingCount = 0;
	@OriginalMember(owner = "client!t", name = "y", descriptor = "I")
	public static int loadingScreenState = 0;
	@OriginalMember(owner = "client!sk", name = "lb", descriptor = "Z")
	public static boolean glModelsInvalidated = false;
	@OriginalMember(owner = "client!mg", name = "Q", descriptor = "I")
	public static int decodedNpcRegionCount = 0;
	@OriginalMember(owner = "client!mf", name = "X", descriptor = "I")
	public static int loginScreenId;
	@OriginalMember(owner = "client!hd", name = "e", descriptor = "Lclient!qf;")
	public static Sprite menuSideFillSprite;
	@OriginalMember(owner = "client!d", name = "ib", descriptor = "Lclient!qf;")
	public static Sprite menuHeaderFillSprite;
	@OriginalMember(owner = "client!oi", name = "h", descriptor = "Lclient!qf;")
	public static Sprite menuHeaderEdgeSprite;
	@OriginalMember(owner = "client!qi", name = "z", descriptor = "Lclient!qf;")
	public static Sprite menuBottomEdgeSprite;
	@OriginalMember(owner = "client!nb", name = "i", descriptor = "Lclient!qf;")
	public static Sprite menuBottomFillSprite;
	@OriginalMember(owner = "client!qf", name = "X", descriptor = "Lclient!be;")
	public static Component tooltipComponent = null;
	@OriginalMember(owner = "client!vf", name = "c", descriptor = "I")
	public static int menuHighlightTextColor;
	@OriginalMember(owner = "client!pk", name = "Y", descriptor = "I")
	public static int menuTextColor;
	@OriginalMember(owner = "client!da", name = "ab", descriptor = "I")
	public static int menuFillColor;
	@OriginalMember(owner = "client!ii", name = "y", descriptor = "I")
	public static int menuFillTransparency;
	@OriginalMember(owner = "client!ug", name = "p", descriptor = "I")
	public static int menuHighlightColor;
	@OriginalMember(owner = "client!sm", name = "b", descriptor = "I")
	public static int menuHighlightTransparency;
	@OriginalMember(owner = "client!ee", name = "c", descriptor = "I")
	public static int menuHeaderFillSpriteId;
	@OriginalMember(owner = "client!gl", name = "d", descriptor = "I")
	public static int menuBottomFillSpriteId;
	@OriginalMember(owner = "client!nf", name = "e", descriptor = "I")
	public static int menuHeaderEdgeSpriteId;
	@OriginalMember(owner = "client!kk", name = "i", descriptor = "I")
	public static int menuSideFillSpriteId;
	@OriginalMember(owner = "client!uj", name = "E", descriptor = "I")
	public static int menuBottomEdgeSpriteId;
	@OriginalMember(owner = "client!wc", name = "g", descriptor = "I")
	public static int missingLocModelCount = 0;

	@OriginalMember(owner = "client!dm", name = "d", descriptor = "(I)V")
	public static void clear() {
		pingFailed = false;
		hopTime = 0;
		reply = -3;
		loops = 0;
		step = 1;
		errors = 0;
		disallowResult = -1;
	}

	@OriginalMember(owner = "client!ch", name = "b", descriptor = "(B)V")
	public static void loopAuto() {
		if (hopStep == 0) {
			return;
		}
		try {
			if (++hopLoops > 1500) {
				if (Protocol.socket != null) {
					Protocol.socket.close();
					Protocol.socket = null;
				}
				if (hopErrors >= 1) {
					reply = -5;
					hopStep = 0;
					return;
				}
				hopLoops = 0;
				hopErrors++;
				hopStep = 1;
				if (client.worldListPort == client.worldListDefaultPort) {
					client.worldListPort = client.worldListAlternatePort;
				} else {
					client.worldListPort = client.worldListDefaultPort;
				}
			}
			if (hopStep == 1) {
				Protocol.socketRequest = GameShell.signLink.openSocket(client.worldListHostname, client.worldListPort);
				hopStep = 2;
			}
			@Pc(126) int response;
			if (hopStep == 2) {
				if (Protocol.socketRequest.status == 2) {
					throw new IOException();
				}
				if (Protocol.socketRequest.status != 1) {
					return;
				}
				Protocol.socket = new BufferedSocket((Socket) Protocol.socketRequest.result, GameShell.signLink);
				Protocol.socketRequest = null;
				Protocol.socket.write(Protocol.outboundBuffer.data, Protocol.outboundBuffer.offset);
				if (client.musicChannel != null) {
					client.musicChannel.pauseConsumptionCheck();
				}
				if (client.soundChannel != null) {
					client.soundChannel.pauseConsumptionCheck();
				}
				response = Protocol.socket.read();
				if (client.musicChannel != null) {
					client.musicChannel.pauseConsumptionCheck();
				}
				if (client.soundChannel != null) {
					client.soundChannel.pauseConsumptionCheck();
				}
				if (response != 101) {
					reply = response;
					hopStep = 0;
					Protocol.socket.close();
					Protocol.socket = null;
					return;
				}
				hopStep = 3;
			}
			if (hopStep == 3) {
				if (Protocol.socket.available() < 2) {
					return;
				}
				response = Protocol.socket.read() << 8 | Protocol.socket.read();
				WorldList.hopWorld(response);
				if (Player.worldId == -1) {
					hopStep = 0;
					reply = 6;
					Protocol.socket.close();
					Protocol.socket = null;
					return;
				}
				hopStep = 0;
				Protocol.socket.close();
				Protocol.socket = null;
				clear();
			}
		} catch (@Pc(210) IOException ex) {
			if (Protocol.socket != null) {
				Protocol.socket.close();
				Protocol.socket = null;
			}
			if (hopErrors < 1) {
				if (client.worldListPort == client.worldListDefaultPort) {
					client.worldListPort = client.worldListAlternatePort;
				} else {
					client.worldListPort = client.worldListDefaultPort;
				}
				hopStep = 1;
				hopLoops = 0;
				hopErrors++;
			} else {
				reply = -4;
				hopStep = 0;
			}
		}
	}

	@OriginalMember(owner = "client!ri", name = "a", descriptor = "(B)V")
	public static void loop() {
		if (step == 0 || step == 5) {
			return;
		}
		try {
			if (++loops > 2000) {
				if (Protocol.socket != null) {
					Protocol.socket.close();
					Protocol.socket = null;
				}
				if (errors >= 1) {
					reply = -5;
					step = 0;
					return;
				}
				loops = 0;
				if (client.port == client.defaultPort) {
					client.port = client.alternatePort;
				} else {
					client.port = client.defaultPort;
				}
				step = 1;
				errors++;
			}
			if (step == 1) {
				if (GlobalJsonConfig.instance != null) {
					client.hostname = GlobalJsonConfig.instance.ip_management;
					client.port = GlobalJsonConfig.instance.server_port + client.worldListId;
				}
				Protocol.socketRequest = GameShell.signLink.openSocket(client.hostname, client.port);
				step = 2;
			}
			if (step == 2) {
				if (Protocol.socketRequest.status == 2) {
					throw new IOException();
				}
				if (Protocol.socketRequest.status != 1) {
					return;
				}
				Protocol.socket = new BufferedSocket((Socket) Protocol.socketRequest.result, GameShell.signLink);
				Protocol.socketRequest = null;
				@Pc(106) long encodedName = Player.name37 = Player.usernameInput.encode37();
				Protocol.outboundBuffer.offset = 0;
				Protocol.outboundBuffer.p1(14);
				@Pc(120) int nameHash = (int) (encodedName >> 16 & 0x1FL);
				Protocol.outboundBuffer.p1(nameHash);
				Protocol.socket.write(Protocol.outboundBuffer.data, 2);
				if (client.musicChannel != null) {
					client.musicChannel.pauseConsumptionCheck();
				}
				if (client.soundChannel != null) {
					client.soundChannel.pauseConsumptionCheck();
				}
				@Pc(150) int response = Protocol.socket.read();
				if (client.musicChannel != null) {
					client.musicChannel.pauseConsumptionCheck();
				}
				if (client.soundChannel != null) {
					client.soundChannel.pauseConsumptionCheck();
				}
				if (response != 0) {
					reply = response;
					step = 0;
					Protocol.socket.close();
					Protocol.socket = null;
					return;
				}
				step = 3;
			}
			if (step == 3) {
				if (Protocol.socket.available() < 8) {
					return;
				}
				Protocol.socket.read(0, 8, Protocol.inboundBuffer.data);
				Protocol.inboundBuffer.offset = 0;
				serverKey = Protocol.inboundBuffer.g8();
				@Pc(210) int[] key = new int[4];
				Protocol.outboundBuffer.offset = 0;
				key[2] = (int) (serverKey >> 32);
				key[3] = (int) serverKey;
				key[1] = (int) (Math.random() * 9.9999999E7D);
				key[0] = (int) (Math.random() * 9.9999999E7D);
				Protocol.outboundBuffer.p1(10);
				Protocol.outboundBuffer.p4(key[0]);
				Protocol.outboundBuffer.p4(key[1]);
				Protocol.outboundBuffer.p4(key[2]);
				Protocol.outboundBuffer.p4(key[3]);
				Protocol.outboundBuffer.p8(Player.usernameInput.encode37());
				Protocol.outboundBuffer.pjstr(Player.password);
				if (GlobalConfig.LOGIN_EXTRA_INFO) {
					Protocol.outboundBuffer.pjstr(JagString.parse(""));
					Protocol.outboundBuffer.pjstr(JagString.parse(""));
					Protocol.outboundBuffer.pjstr(JagString.parse(""));
				}
				Protocol.outboundBuffer.rsaenc(GlobalConfig.RSA_EXPONENT, GlobalConfig.RSA_MODULUS);
				buffer.offset = 0;
				if (client.gameState == 40) {
					buffer.p1(18);
				} else {
					buffer.p1(16);
				}
				int offset = 0;
				if (GlobalConfig.LOGIN_FAKE_IDX28) {
					// pretend that we're loading the archive so we don't throw the packet size off
					offset = 4;
				}
				buffer.p2(Protocol.outboundBuffer.offset + Buffer.gjstrlen(client.settings) + (159 + offset));
				buffer.p4(530);
				buffer.p1(loginType);
				buffer.p1(client.advertSuppressed ? 1 : 0);
				buffer.p1(1);
				buffer.p1(DisplayMode.getWindowMode());
				buffer.p2(GameShell.canvasWidth);
				buffer.p2(GameShell.canvasHeight);
				buffer.p1(Preferences.antiAliasingMode);
				client.writeUid(buffer);
				buffer.pjstr(client.settings);
				buffer.p4(client.affiliate);
				buffer.p4(Preferences.toInt());
				Preferences.sentToServer = true;
				buffer.p2(Protocol.verifyId);
				buffer.p4(client.js5Archive0.getChecksum());
				buffer.p4(client.js5Archive1.getChecksum());
				buffer.p4(client.js5Archive2.getChecksum());
				buffer.p4(client.js5Archive3.getChecksum());
				buffer.p4(client.js5Archive4.getChecksum());
				buffer.p4(client.js5Archive5.getChecksum());
				buffer.p4(client.js5Archive6.getChecksum());
				buffer.p4(client.js5Archive7.getChecksum());
				buffer.p4(client.js5Archive8.getChecksum());
				buffer.p4(client.js5Archive9.getChecksum());
				buffer.p4(client.js5Archive10.getChecksum());
				buffer.p4(client.js5Archive11.getChecksum());
				buffer.p4(client.js5Archive12.getChecksum());
				buffer.p4(client.js5Archive13.getChecksum());
				buffer.p4(client.js5Archive14.getChecksum());
				buffer.p4(client.js5Archive15.getChecksum());
				buffer.p4(client.js5Archive16.getChecksum());
				buffer.p4(client.js5Archive17.getChecksum());
				buffer.p4(client.js5Archive18.getChecksum());
				buffer.p4(client.js5Archive19.getChecksum());
				buffer.p4(client.js5Archive20.getChecksum());
				buffer.p4(client.js5Archive21.getChecksum());
				buffer.p4(client.js5Archive22.getChecksum());
				buffer.p4(client.js5Archive23.getChecksum());
				buffer.p4(client.js5Archive24.getChecksum());
				buffer.p4(client.js5Archive25.getChecksum());
				buffer.p4(client.js5Archive26.getChecksum());
				buffer.p4(client.js5Archive27.getChecksum());
				if (GlobalConfig.LOGIN_FAKE_IDX28) {
					buffer.p4(0);
				}
				buffer.pdata(Protocol.outboundBuffer.data, Protocol.outboundBuffer.offset);
				Protocol.socket.write(buffer.data, buffer.offset);
				Protocol.outboundBuffer.setKey(key);
				for (@Pc(583) int i = 0; i < 4; i++) {
					key[i] += 50;
				}
				Protocol.inboundBuffer.setKey(key);
				step = 4;
			}
			if (step == 4) {
				if (Protocol.socket.available() < 1) {
					return;
				}
				@Pc(623) int reply = Protocol.socket.read();
				if (reply == 21) {
					step = 7;
				} else if (reply == 29) {
					step = 10;
				} else if (reply == 1) {
					step = 5;
					LoginManager.reply = reply;
					return;
				} else if (reply == 2) {
					step = 8;
				} else if (reply == 15) {
					step = 0;
					LoginManager.reply = reply;
					return;
				} else if (reply == 23 && errors < 1) {
					step = 1;
					errors++;
					loops = 0;
					Protocol.socket.close();
					Protocol.socket = null;
					return;
				} else {
					if (Boolean.getBoolean("9lite.debugBot")) {
						System.out.println("Bot: login reply from the server " + reply);
					}
					LoginManager.reply = reply;
					step = 0;
					Protocol.socket.close();
					Protocol.socket = null;
					return;
				}
			}
			if (step == 6) {
				Protocol.outboundBuffer.offset = 0;
				Protocol.outboundBuffer.p1isaac(17);
				Protocol.socket.write(Protocol.outboundBuffer.data, Protocol.outboundBuffer.offset);
				step = 4;
				return;
			}
			if (step == 7) {
				if (Protocol.socket.available() >= 1) {
					hopTime = (Protocol.socket.read() + 3) * 60;
					step = 0;
					reply = 21;
					Protocol.socket.close();
					Protocol.socket = null;
					return;
				}
				return;
			}
			if (step == 10) {
				if (Protocol.socket.available() >= 1) {
					disallowResult = Protocol.socket.read();
					step = 0;
					reply = 29;
					Protocol.socket.close();
					Protocol.socket = null;
					return;
				}
				return;
			}
			if (step == 8) {
				if (Protocol.socket.available() < 14) {
					return;
				}
				Protocol.socket.read(0, 14, Protocol.inboundBuffer.data);
				Protocol.inboundBuffer.offset = 0;
				staffModLevel = Protocol.inboundBuffer.g1();
				blackmarks = Protocol.inboundBuffer.g1();
				playerUnderage = Protocol.inboundBuffer.g1() == 1;
				parentalChatConsent = Protocol.inboundBuffer.g1() == 1;
				parentalAdvertConsent = Protocol.inboundBuffer.g1() == 1;
				mapQuickChat = Protocol.inboundBuffer.g1() == 1;
				MouseRecorder.enabled = Protocol.inboundBuffer.g1() == 1;
				PlayerList.selfId = Protocol.inboundBuffer.g2();
				playerMember = Protocol.inboundBuffer.g1() == 1;
				mapMembers = Protocol.inboundBuffer.g1() == 1;
				LocTypeList.setAllowMembers(mapMembers);
				ObjTypeList.setAllowMembers(mapMembers);
				if (!client.advertSuppressed) {
					if (playerUnderage && !parentalAdvertConsent || playerMember) {
						try {
							ZAP.browserControlCall(GameShell.signLink.applet);
						} catch (@Pc(910) Throwable ignored) {
						}
					} else {
						try {
							UNZAP.browserControlCall(GameShell.signLink.applet);
						} catch (@Pc(920) Throwable ignored) {
						}
					}
				}
				Protocol.opcode = Protocol.inboundBuffer.g1isaac();
				Protocol.length = Protocol.inboundBuffer.g2();
				step = 9;
			}
			if (step == 9) {
				if (Protocol.socket.available() < Protocol.length) {
					return;
				}
				Protocol.inboundBuffer.offset = 0;
				Protocol.socket.read(0, Protocol.length, Protocol.inboundBuffer.data);
				reply = 2;
				step = 0;
				client.resetGameSessionState();
				SceneGraph.centralZoneX = -1;
				Protocol.readRebuildPacket(false);
				Protocol.opcode = -1;
			}
		} catch (@Pc(977) IOException ex) {
			if (Protocol.socket != null) {
				Protocol.socket.close();
				Protocol.socket = null;
			}
			if (errors >= 1) {
				step = 0;
				reply = -4;
			} else {
				step = 1;
				loops = 0;
				errors++;
				if (client.defaultPort == client.port) {
					client.port = client.alternatePort;
				} else {
					client.port = client.defaultPort;
				}
			}
		}
	}

	@OriginalMember(owner = "client!p", name = "a", descriptor = "(I)V")
	public static void continueDelayedLogin() {
		if (step == 5) {
			step = 6;
		}
	}

	@OriginalMember(owner = "client!se", name = "a", descriptor = "(Lclient!na;Lclient!na;IB)V")
	public static void startLogin(@OriginalArg(0) JagString username, @OriginalArg(1) JagString password, @OriginalArg(2) int authType) {
		// 9Lite: the account plugin keeps the last login it saw here, so the next
		// launch can send it again without the player typing it. Step 521: never for
		// the bot - its password lives in its own account file, and the account the
		// owner's client remembers must not hold the bot's name and password.
		if (!LiteBotHooks.isBot()) {
			LiteHooks.loginAttempted(username.toString(), password.toString());
		}
		Player.password = password;
		loginType = authType;
		Player.usernameInput = username;
		if (Player.usernameInput.strEquals(JagString.EMPTY) || Player.password.strEquals(JagString.EMPTY)) {
			reply = 3;
			if (Boolean.getBoolean("9lite.debugBot")) {
				System.out.println("Bot: login has an empty field, user='" + Player.usernameInput
					+ "' pass=" + Player.password.length() + " chars");
			}
		} else if (Player.worldId == -1) {
			hopLoops = 0;
			hopErrors = 0;
			reply = -3;
			hopStep = 1;
			@Pc(43) Buffer hopBuffer = new Buffer(128);
			hopBuffer.p1(10);
			hopBuffer.p2((int) (Math.random() * 99999.0D));
			hopBuffer.p2(530);
			hopBuffer.p8(Player.usernameInput.encode37());
			hopBuffer.p4((int) (Math.random() * 9.9999999E7D));
			hopBuffer.pjstr(Player.password);
			hopBuffer.p4((int) (Math.random() * 9.9999999E7D));
			hopBuffer.rsaenc(GlobalConfig.RSA_EXPONENT, GlobalConfig.RSA_MODULUS);
			Protocol.outboundBuffer.offset = 0;
			Protocol.outboundBuffer.p1(210);
			Protocol.outboundBuffer.p1(hopBuffer.offset);
			Protocol.outboundBuffer.pdata(hopBuffer.data, hopBuffer.offset);
		} else {
			clear();
		}
	}

	@OriginalMember(owner = "client!ca", name = "h", descriptor = "(I)V")
	public static void setupLoadingScreenRegion() {
		@Pc(10) int zoneX = (Camera.renderX >> 10) + (Camera.originX >> 3);
		@Pc(23) int zoneY = (Camera.renderY >> 10) + (Camera.originY >> 3);
		locationMapFilesBuffer = new byte[18][];
		underWaterLocationsMapFileIds = new int[18];
		npcSpawnsFilesBuffer = new byte[18][];
		mapFileIds = new int[18];
		regionsXteaKeys = new int[18][4];
		underWaterMapFilesBuffer = new byte[18][];
		regionBitPacked = new int[18];
		mapFilesBuffer = new byte[18][];
		npcSpawnsFileIds = new int[18];
		underWaterMapFileIds = new int[18];
		locationsMapFileIds = new int[18];
		underWaterLocationsMapFilesBuffer = new byte[18][];
		@Pc(74) int regionIndex = 0;
		@Pc(80) int regionX;
		for (regionX = (zoneX - 6) / 8; regionX <= (zoneX + 6) / 8; regionX++) {
			for (@Pc(97) int regionY = (zoneY - 6) / 8; regionY <= (zoneY + 6) / 8; regionY++) {
				@Pc(115) int packedRegion = (regionX << 8) + regionY;
				regionBitPacked[regionIndex] = packedRegion;
				mapFileIds[regionIndex] = client.js5Archive5.getGroupId(JagString.concatenate(new JagString[]{MAP_PREFIX, JagString.parseInt(regionX), UNDERSCORE, JagString.parseInt(regionY)}));
				locationsMapFileIds[regionIndex] = client.js5Archive5.getGroupId(JagString.concatenate(new JagString[]{LOC_PREFIX, JagString.parseInt(regionX), UNDERSCORE, JagString.parseInt(regionY)}));
				npcSpawnsFileIds[regionIndex] = client.js5Archive5.getGroupId(JagString.concatenate(new JagString[]{NPC_PREFIX, JagString.parseInt(regionX), UNDERSCORE, JagString.parseInt(regionY)}));
				underWaterMapFileIds[regionIndex] = client.js5Archive5.getGroupId(JagString.concatenate(new JagString[]{UNDERWATER_MAP_PREFIX, JagString.parseInt(regionX), UNDERSCORE, JagString.parseInt(regionY)}));
				underWaterLocationsMapFileIds[regionIndex] = client.js5Archive5.getGroupId(JagString.concatenate(new JagString[]{UNDERWATER_LOC_PREFIX, JagString.parseInt(regionX), UNDERSCORE, JagString.parseInt(regionY)}));
				if (npcSpawnsFileIds[regionIndex] == -1) {
					mapFileIds[regionIndex] = -1;
					locationsMapFileIds[regionIndex] = -1;
					underWaterMapFileIds[regionIndex] = -1;
					underWaterLocationsMapFileIds[regionIndex] = -1;
				}
				regionIndex++;
			}
		}
		for (regionX = regionIndex; regionX < npcSpawnsFileIds.length; regionX++) {
			npcSpawnsFileIds[regionX] = -1;
			mapFileIds[regionX] = -1;
			locationsMapFileIds[regionX] = -1;
			underWaterMapFileIds[regionX] = -1;
			underWaterLocationsMapFileIds[regionX] = -1;
		}
		loadRegion(0, zoneY, zoneX, 8, true, 8);
	}

	@OriginalMember(owner = "client!wj", name = "b", descriptor = "(B)V")
	public static void processLogout() {
		if (Protocol.socket != null) {
			Protocol.socket.close();
			Protocol.socket = null;
		}
		client.unload();
		SceneGraph.clear();
		@Pc(19) int i;
		for (i = 0; i < 4; i++) {
			PathFinder.collisionMaps[i].clear();
		}
		WorldMap.clear(false);
		System.gc();
		MidiPlayer.playFadeOut();
		MidiPlayer.jingle = false;
		MusicPlayer.groupId = -1;
		AreaSoundManager.clear(true);
		SceneGraph.dynamicMapRegion = false;
		Camera.originY = 0;
		SceneGraph.centralZoneX = 0;
		SceneGraph.centralZoneY = 0;
		Camera.originX = 0;
		for (i = 0; i < MiniMap.hintMapMarkers.length; i++) {
			MiniMap.hintMapMarkers[i] = null;
		}
		PlayerList.size = 0;
		NpcList.size = 0;
		for (i = 0; i < 2048; i++) {
			PlayerList.players[i] = null;
			PlayerList.appearanceCache[i] = null;
		}
		for (i = 0; i < 32768; i++) {
			NpcList.npcs[i] = null;
		}
		for (int level = 0; level < 4; level++) {
			for (@Pc(115) int x = 0; x < SceneGraph.SIZE; x++) {
				for (@Pc(122) int y = 0; y < SceneGraph.SIZE; y++) {
					SceneGraph.objStacks[level][x][y] = null;
				}
			}
		}
		// 9Lite: the stacks just went with the session, so the amounts last
		// reported to the shell go with them. Login clears them too (see
		// client.resetGameSessionState); clearing here as well means a session
		// that ends never leaves a snapshot behind for anything to compare with.
		SceneGraph.clearGroundAmounts();
		Camera.resetCameraEffects();
		Protocol.verifyId = 0;
		Protocol.clearQueuedZonePackets();
		VarpDomain.reset();
		InterfaceList.resetToLoginScreen(true);
		PluginRepository.OnLogout();
	}

	@OriginalMember(owner = "client!k", name = "a", descriptor = "(IIIIZIZ)V")
	public static void loadRegion(@OriginalArg(0) int plane, @OriginalArg(1) int zoneY, @OriginalArg(2) int zoneX, @OriginalArg(3) int localTileY, @OriginalArg(4) boolean fromLogin, @OriginalArg(5) int localTileX) {
		if (SceneGraph.centralZoneX == zoneX && zoneY == SceneGraph.centralZoneY && (SceneGraph.centralPlane == plane || SceneGraph.allLevelsAreVisible())) {
			return;
		}
		SceneGraph.centralZoneX = zoneX;
		SceneGraph.centralZoneY = zoneY;
		SceneGraph.centralPlane = plane;
		if (SceneGraph.allLevelsAreVisible()) {
			SceneGraph.centralPlane = 0;
		}
		if (fromLogin) {
			client.setGameState(28);
		} else {
			client.setGameState(25);
		}
		Fonts.drawTextOnScreen(true, LocalizedText.LOADING);
		@Pc(53) int prevOriginY = Camera.originY;
		@Pc(55) int prevOriginX = Camera.originX;
		// How big a scene the cache can actually fill around this area. Computed
		// from the region list before the geometry is derived from it, so the
		// origin, the player's tile and the scene are all built for the same size.
		SceneGraph.availableChunks = availableChunks(zoneX * 8 + 4, zoneY * 8 + 4);
		// The origin and the player's tile are derived from the scene's inset, so
		// the geometry has to be up to date before either is computed - on the
		// first region of a session SceneGraph.init has not run yet.
		SceneGraph.computeGeometry();
		if (SceneGraph.dynamicMapRegion) {
			houseLog("loadRegion: house region plane=" + plane + " zone=" + zoneX + "," + zoneY + " scene="
				+ SceneGraph.SIZE + " fromLogin=" + fromLogin);
		}
		// The scene is centred on the base chunk: half of its chunks lie behind
		// the player, so an extended scene starts further out.
		Camera.originY = (zoneY - 6 - SceneGraph.CHUNK_OFFSET) * 8;
		Camera.originX = (zoneX - 6 - SceneGraph.CHUNK_OFFSET) * 8;
		map = MapList.getContainingSource(SceneGraph.centralZoneX * 8, SceneGraph.centralZoneY * 8);
		@Pc(81) int deltaY = Camera.originY - prevOriginY;
		@Pc(86) int deltaX = Camera.originX - prevOriginX;
		mapElementList = null;
		@Pc(96) int i;
		@Pc(103) Npc npc;
		@Pc(109) int j;
		if (fromLogin) {
			NpcList.size = 0;
			for (i = 0; i < 32768; i++) {
				npc = NpcList.npcs[i];
				if (npc != null) {
					npc.xFine -= deltaX * 128;
					npc.yFine -= deltaY * 128;
					if (npc.xFine >= 0 && npc.xFine <= 13184 && npc.yFine >= 0 && npc.yFine <= 13184) {
						for (j = 0; j < 10; j++) {
							npc.movementQueueX[j] -= deltaX;
							npc.movementQueueY[j] -= deltaY;
						}
						NpcList.ids[NpcList.size++] = i;
					} else {
						NpcList.npcs[i].setNpcType(null);
						NpcList.npcs[i] = null;
					}
				}
			}
		} else {
			for (i = 0; i < 32768; i++) {
				npc = NpcList.npcs[i];
				if (npc != null) {
					for (j = 0; j < 10; j++) {
						npc.movementQueueX[j] -= deltaX;
						npc.movementQueueY[j] -= deltaY;
					}
					npc.xFine -= deltaX * 128;
					npc.yFine -= deltaY * 128;
				}
			}
		}
		for (i = 0; i < 2048; i++) {
			@Pc(265) Player player = PlayerList.players[i];
			if (player != null) {
				for (j = 0; j < 10; j++) {
					player.movementQueueX[j] -= deltaX;
					player.movementQueueY[j] -= deltaY;
				}
				player.xFine -= deltaX * 128;
				player.yFine -= deltaY * 128;
			}
		}
		Player.plane = plane;
		// The server's local tile is inside its own 13 x 13 chunks, which now sit
		// inset from the scene origin.
		PlayerList.self.teleport(localTileX + SceneGraph.TILE_OFFSET, false, localTileY + SceneGraph.TILE_OFFSET);
		// One line per scene build: the size, the inset, the origin and the shift the
		// existing entities were moved by all have to agree, and a rebuild is the only
		// thing that can move them. This is what the north-walk report needed.
		System.out.println("Rebuild: zone " + zoneX + "," + zoneY + " origin " + Camera.originX + "," + Camera.originY
			+ " delta " + deltaX + "," + deltaY + " scene " + SceneGraph.SIZE + " inset " + SceneGraph.TILE_OFFSET
			+ " player " + PlayerList.self.movementQueueX[0] + "," + PlayerList.self.movementQueueY[0]
			+ (fromLogin ? " (login)" : ""));
		@Pc(322) int xEnd = SceneGraph.SIZE;
		@Pc(324) int xStart = 0;
		@Pc(326) int yStart = 0;
		@Pc(328) byte yStep = 1;
		@Pc(330) int yEnd = SceneGraph.SIZE;
		@Pc(332) byte xStep = 1;
		if (deltaY < 0) {
			yStep = -1;
			yEnd = -1;
			yStart = SceneGraph.SIZE - 1;
		}
		if (deltaX < 0) {
			xStep = -1;
			xStart = SceneGraph.SIZE - 1;
			xEnd = -1;
		}
		for (@Pc(358) int x = xStart; x != xEnd; x += xStep) {
			for (@Pc(367) int y = yStart; y != yEnd; y += yStep) {
				@Pc(378) int srcX = deltaX + x;
				@Pc(382) int srcY = y + deltaY;
				for (@Pc(384) int level = 0; level < 4; level++) {
					if (srcX >= 0 && srcY >= 0 && srcX < SceneGraph.SIZE && srcY < SceneGraph.SIZE) {
						SceneGraph.objStacks[level][x][y] = SceneGraph.objStacks[level][srcX][srcY];
					} else {
						SceneGraph.objStacks[level][x][y] = null;
					}
				}
			}
		}
		// The amounts last reported to the shell move with the stacks, or the
		// rebuild would report every item on the ground as a new spawn again.
		SceneGraph.shiftGroundAmounts(-deltaX, -deltaY);
		for (@Pc(451) ChangeLocRequest locRequest = (ChangeLocRequest) ChangeLocRequest.queue.head(); locRequest != null; locRequest = (ChangeLocRequest) ChangeLocRequest.queue.next()) {
			locRequest.y -= deltaY;
			locRequest.x -= deltaX;
			if (locRequest.x < 0 || locRequest.y < 0 || locRequest.x >= SceneGraph.SIZE || locRequest.y >= SceneGraph.SIZE) {
				locRequest.unlink();
			}
		}
		if (fromLogin) {
			Camera.renderX -= deltaX * 128;
			Camera.renderY -= deltaY * 128;
			Camera.lockedTargetY -= deltaY;
			Camera.lockedLookAtX -= deltaX;
			Camera.lockedLookAtY -= deltaY;
			Camera.lockedTargetX -= deltaX;
		} else {
			// 9Lite: mid-walk the camera has to be shifted with everything else. The
			// entities were just moved by delta tiles, self included, but the camera's
			// smoothed position stayed where the old origin put it, so the next
			// updatePlayerCamera saw a gap of delta*128 and the 500-unit snap guard
			// hard-snapped the view onto the player. That is the jolt every chunk
			// boundary produced when walking north or east. Shifting the camera by the
			// same delta keeps the view continuous. Only here: on the login rebuild
			// the camera has not been placed yet, and the snap below initialises it.
			if (Camera.placed) {
				int camOffsetXBefore = Camera.cameraX - PlayerList.self.xFine;
				int camOffsetYBefore = Camera.cameraY - PlayerList.self.yFine;
				Camera.renderX -= deltaX * 128;
				Camera.renderY -= deltaY * 128;
				Camera.cameraX -= deltaX * 128;
				Camera.cameraY -= deltaY * 128;
				// Opt-in line (same switch as the pathfinder diagnostic): the camera's
				// distance from the player must not change, or the view jumps by the
				// chunk the scene just shifted.
				if (Boolean.getBoolean("9lite.debugWalk")) {
					System.out.println("CamShift: delta " + deltaX + "," + deltaY + " offset before "
						+ camOffsetXBefore + "," + camOffsetYBefore + " after "
						+ (Camera.cameraX - PlayerList.self.xFine) + "," + (Camera.cameraY - PlayerList.self.yFine));
				}
			}
			Camera.cameraType = 1;
		}
		SoundPlayer.size = 0;
		if (mapFlagX != 0) {
			mapFlagY -= deltaY;
			mapFlagX -= deltaX;
		}
		if (GlRenderer.enabled && fromLogin && (Math.abs(deltaX) > SceneGraph.SIZE || Math.abs(deltaY) > SceneGraph.SIZE)) {
			FogManager.setInstantFade();
		}
		LightingManager.minimapRenderedPlane = -1;
		SceneGraph.spotanims.clear();
		SceneGraph.projectiles.clear();
	}

	@OriginalMember(owner = "client!dh", name = "a", descriptor = "(Z)V")
	public static void reconnect() {
		Protocol.outboundBuffer.offset = 0;
		Protocol.opcode3 = -1;
		Cs1ScriptRunner.isMenuOpen = false;
		Protocol.length = 0;
		mapFlagX = 0;
		WalkFlag.reset();
		MiniMenu.size = 0;
		Protocol.opcode2 = -1;
		MiniMap.state = 0;
		Player.rebootTimer = 0;
		Protocol.opcode4 = -1;
		Protocol.inboundBuffer.offset = 0;
		ticksSinceLastPacket = 0;
		Protocol.opcode = -1;
		@Pc(35) int i;
		for (i = 0; i < PlayerList.players.length; i++) {
			if (PlayerList.players[i] != null) {
				PlayerList.players[i].faceEntity = -1;
			}
		}
		for (i = 0; i < NpcList.npcs.length; i++) {
			if (NpcList.npcs[i] != null) {
				NpcList.npcs[i].faceEntity = -1;
			}
		}
		Inv.clear();
		Camera.cameraType = 1;
		client.setGameState(30);
		for (i = 0; i < 100; i++) {
			InterfaceList.rectangleDirty[i] = true;
		}
		ClientProt.sendWindowDetails();
	}

	/**
	 * 9Lite: makes the ground of a region the cache has no map for impassable, so
	 * a walk cannot be sent into it. Outside the loaded terrain the collision
	 * map has no flags at all, which the pathfinder reads as open ground: the
	 * client then walks the player into the void at the scene's edge and the
	 * server, which does have the map, keeps correcting him back - seen as the
	 * character jumping two tiles at a time and never getting any further.
	 */
	private static void blockRegionsWithoutTerrain(boolean[] noTerrain) {
		if (noTerrain == null || regionBitPacked == null || PlayerList.self == null) {
			return;
		}
		@Pc(1) int selfX = PlayerList.self.movementQueueX[0];
		@Pc(2) int selfY = PlayerList.self.movementQueueY[0];
		@Pc(3) int blocked = 0;
		for (@Pc(4) int i = 0; i < noTerrain.length && i < regionBitPacked.length; i++) {
			if (!noTerrain[i]) {
				continue;
			}
			@Pc(5) int baseX = (regionBitPacked[i] >> 8) * 64 - Camera.originX;
			@Pc(6) int baseY = (regionBitPacked[i] & 0xFF) * 64 - Camera.originY;
			// Never wall in the tile the player is standing on: a region without
			// data is still somewhere he can already be, and blocking it would
			// trap him instead of stopping him at its edge.
			if (selfX >= baseX && selfX < baseX + 64 && selfY >= baseY && selfY < baseY + 64) {
				continue;
			}
			for (@Pc(7) int plane = 0; plane < 4; plane++) {
				for (@Pc(8) int x = Math.max(0, baseX); x < Math.min(SceneGraph.SIZE, baseX + 64); x++) {
					for (@Pc(9) int y = Math.max(0, baseY); y < Math.min(SceneGraph.SIZE, baseY + 64); y++) {
						PathFinder.collisionMaps[plane].flags[x][y] = 0xFFFFFF;
					}
				}
			}
			blocked++;
		}
		if (blocked > 0) {
			System.out.println("Scene: " + blocked + " region(s) in this scene have no map data; their ground is impassable");
		}
	}

	@OriginalMember(owner = "client!ca", name = "a", descriptor = "(ZI)V")
	public static void readStaticLocs(@OriginalArg(0) boolean underwater) {
		@Pc(13) int regionCount = mapFilesBuffer.length;
		@Pc(19) byte[][] locFiles;
		if (GlRenderer.enabled && underwater) {
			locFiles = underWaterLocationsMapFilesBuffer;
		} else {
			locFiles = locationMapFilesBuffer;
		}
		for (@Pc(25) int i = 0; i < regionCount; i++) {
			@Pc(32) byte[] locData = locFiles[i];
			if (locData != null) {
				@Pc(45) int baseX = (regionBitPacked[i] >> 8) * 64 - Camera.originX;
				@Pc(56) int baseY = (regionBitPacked[i] & 0xFF) * 64 - Camera.originY;
				client.audioLoop();
				SceneGraph.readLocs(baseX, underwater, locData, baseY, PathFinder.collisionMaps);
			}
		}
	}

	/**
	 * 9Lite: the largest odd chunk count, from 13 up to what the GPU plugin asks
	 * for, whose square around the given scene centre is covered by regions the
	 * cache has map data for. A region without a map group is one the cache does
	 * not ship (open water, or an area the server never streams); building it
	 * gives an empty, walkable void at the scene's edge.
	 */
	private static int availableChunks(int centreX, int centreY) {
		if (mapFileIds == null || regionBitPacked == null || SceneGraph.dynamicMapRegion) {
			return GlobalConfig.SCENE_CHUNKS;
		}
		@Pc(1) int chunks = GlobalConfig.SCENE_CHUNKS;
		for (; chunks > 13; chunks -= 2) {
			@Pc(2) int half = chunks * 4;
			@Pc(3) boolean covered = true;
			for (@Pc(4) int i = 0; i < mapFileIds.length && covered; i++) {
				if (mapFileIds[i] != -1) {
					continue;
				}
				@Pc(5) int regionX = (regionBitPacked[i] >> 8) * 64;
				@Pc(6) int regionY = (regionBitPacked[i] & 0xFF) * 64;
				if (regionX < centreX + half && regionX + 64 > centreX - half
					&& regionY < centreY + half && regionY + 64 > centreY - half) {
					covered = false;
				}
			}
			if (covered) {
				break;
			}
		}
		return chunks;
	}

	/** 9Lite: appends one line to the temporary house scene log (9lite-house.log). */
	public static void houseLog(String message) {
		try (java.io.FileWriter writer = new java.io.FileWriter("9lite-house.log", true)) {
			writer.write(System.currentTimeMillis() + " " + message + System.lineSeparator());
		} catch (java.io.IOException ignored) {
		}
	}

	/**
	 * 9Lite: one line per rebuild stage with {@code -D9lite.debugRebuild}, because
	 * "entering a new chunk is laggy" needs numbers before anything is changed.
	 */
	private static void rebuildMark(String stage, long start) {
		if (Boolean.getBoolean("9lite.debugRebuild")) {
			System.out.println("Rebuild: " + stage + " +" + (System.currentTimeMillis() - start) + " ms");
		}
	}

	/**
	 * 9Lite: one line per sub-step of a rebuild phase, with the time that step took
	 * rather than the time since the rebuild began. Returns the new mark.
	 */
	private static long rebuildStep(String stage, long since) {
		final long now = System.currentTimeMillis();
		if (Boolean.getBoolean("9lite.debugRebuild")) {
			System.out.println("Rebuild:   " + stage + " " + (now - since) + " ms");
		}
		return now;
	}

	@OriginalMember(owner = "client!gd", name = "c", descriptor = "(I)V")
	public static void rebuildMap() {
		try {
			rebuildMapScene();
		} catch (GLException ex) {
			if (!recoverFromGlOutOfMemory(ex)) {
				throw ex;
			}
		}
	}

	/**
	 * 9Lite: what to do when an HD scene build asks for more GPU memory than the
	 * driver has free - mining, another 3D program or simply a big scene. The
	 * exception used to leave rebuildMap, reach GameShell's crash handler and end
	 * the client with error_game_crash. Instead the failed build's buffers are
	 * freed and the scene is tried again at the vanilla 13 chunks; when that is
	 * already the size, the client switches to SD the same way the display options
	 * do. True means the caller returns and rebuildMap runs again next tick.
	 */
	private static boolean recoverFromGlOutOfMemory(GLException ex) {
		if (!GlRenderer.enabled || !isGlOutOfMemory(ex)) {
			return false;
		}
		// The scene that failed, as built: the cache can clamp it below the configured
		// size (the login backdrop has no map data past 13 chunks), and the message has
		// to name the size that actually ran out.
		final int chunks = SceneGraph.CHUNKS > 0 ? SceneGraph.CHUNKS : GlobalConfig.SCENE_CHUNKS;
		final String message = glErrorMessage(ex);
		releaseGlMemory();
		if (!SceneGraph.dynamicMapRegion && chunks > 13 && GlobalConfig.SCENE_CHUNKS > 13) {
			System.out.println("GPU: out of GPU memory building the " + chunks + "-chunk scene (" + message
				+ "); freed old buffers and retrying with 13 chunks");
			GlobalConfig.forceSceneChunks(13);
			return true;
		}
		System.out.println("GPU: out of GPU memory building the " + chunks + "-chunk scene (" + message
			+ "); switching to SD for the rest of this session - the saved display mode is now SD,"
			+ " turn HD back on in the graphics options when the GPU has memory free");
		DisplayMode.setWindowMode(false, 0, true, DisplayMode.getWindowMode(), -1, -1);
		return !GlRenderer.enabled;
	}

	/**
	 * 9Lite: out of GPU memory outside a scene build - a frame drawn in HD, a
	 * texture or model upload while drawing. The render loop used to pass the
	 * exception to GameShell's crash handler and end the client with
	 * error_game_crash. Free the buffers queued for deletion and switch to SD the
	 * same way a failed 13-chunk scene build does (reloadResourcesOnDisplayModeChange
	 * clears the HD scene and asks for a rebuild in SD). True means the caller
	 * skips the failed frame and the next one is drawn in SD.
	 */
	public static boolean recoverFromRenderGlOutOfMemory(GLException ex) {
		if (!GlRenderer.enabled || !isGlOutOfMemory(ex)) {
			return false;
		}
		final int chunks = SceneGraph.CHUNKS > 0 ? SceneGraph.CHUNKS : GlobalConfig.SCENE_CHUNKS;
		final String message = glErrorMessage(ex);
		releaseGlMemory();
		System.out.println("GPU: out of GPU memory drawing a frame in the " + chunks + "-chunk scene (" + message
			+ "); switching to SD for the rest of this session - the saved display mode is now SD,"
			+ " turn HD back on in the graphics options when the GPU has memory free");
		DisplayMode.setWindowMode(false, 0, true, DisplayMode.getWindowMode(), -1, -1);
		return !GlRenderer.enabled;
	}

	/** True when a JOGL exception is the driver reporting GL_OUT_OF_MEMORY (0x505). */
	private static boolean isGlOutOfMemory(Throwable error) {
		Throwable cause = error;
		for (int depth = 0; cause != null && depth < 8; depth++, cause = cause.getCause()) {
			final String message = cause.getMessage();
			if (message == null) {
				continue;
			}
			final String lower = message.toLowerCase(java.util.Locale.ROOT);
			if (message.contains("0x505") || lower.contains("gl_out_of_memory") || lower.contains("out of memory")) {
				return true;
			}
		}
		return false;
	}

	/** The GL error text on one line, short enough to read in the log. */
	private static String glErrorMessage(GLException ex) {
		String message = String.valueOf(ex.getMessage()).replace('\n', ' ').replace('\r', ' ').trim();
		final int limit = 160;
		if (message.length() > limit) {
			message = message.substring(0, limit) + "...";
		}
		return message;
	}

	/**
	 * 9Lite: the tile and model buffers of the failed build (and of the scene it
	 * was replacing) are only queued for deletion when their Java objects are
	 * collected. Collect them now and run the cleaner so the driver gets those
	 * buffers back before the retry asks for new ones.
	 */
	private static void releaseGlMemory() {
		System.gc();
		if (GlRenderer.enabled) {
			GlCleaner.process();
		}
	}

	/**
	 * 9Lite: test hooks for the fallback above, so it can be checked on a GPU that
	 * has memory to spare (docs/PROGRESS.md step 856). -D9lite.simulateGlOom=&lt;n&gt;
	 * fails the next n HD scene builds larger than 13 chunks, and every build after
	 * the first failure, so n=1 checks the shrink retry and n=2 checks the shrink
	 * followed by the SD switch. -D9lite.simulateGlOomSmall=true also fails the
	 * 13-chunk login backdrop.
	 */
	private static int simulatedGlOomLeft = Integer.getInteger("9lite.simulateGlOom", 0);
	private static final boolean simulatedGlOomSmall = Boolean.getBoolean("9lite.simulateGlOomSmall");
	private static boolean simulatedGlOomFired = false;

	private static void rebuildMapScene() {
		ClientProt.ping(false);
		final long rebuildStart = System.currentTimeMillis();
		if (SceneGraph.dynamicMapRegion) {
			houseLog("rebuildMap: house rebuild start");
		}
		mapFilesMissingCount = 0;
		@Pc(12) boolean fileExists = true;
		@Pc(14) int id;
		// 9Lite: a loc file that will not unpack is the difference between a far
		// region with houses on it and one that is bare floor (step 191).

		for (id = 0; id < mapFilesBuffer.length; id++) {
			if (mapFileIds[id] != -1 && mapFilesBuffer[id] == null) {
				mapFilesBuffer[id] = client.js5Archive5.fetchFile(mapFileIds[id], 0);
				if (mapFilesBuffer[id] == null) {
					mapFilesMissingCount++;
					fileExists = false;
				}
			}
			if (locationsMapFileIds[id] != -1 && locationMapFilesBuffer[id] == null) {
				// A region outside the server's area can be missing its key, and the
				// cache then gives up a garbage group; skip that region instead of
				// dropping the whole scene.
				try {
					locationMapFilesBuffer[id] = client.js5Archive5.fetchFile(locationsMapFileIds[id], regionsXteaKeys[id], 0);
				} catch (RuntimeException ex) {
					locationMapFilesBuffer[id] = null;
				}
				if (locationMapFilesBuffer[id] != null && locationMapFilesBuffer[id].length <= 1
						&& client.js5Archive5.lastUnpackFailed(locationsMapFileIds[id])) {
					// 9Lite: the group came back as the one-byte "could not decode" file
					// even though the region does have a key entry. Some regions of this
					// cache store their landscape unencrypted while the key list still
					// lists a key for them, and XORing plain bytes with a key makes
					// garbage. Retry the same group with no key before giving up on it;
					// the unpacked copy has to be dropped first or the empty file is
					// served from the cache. A region with no locations unpacks to a
					// single zero byte as well; that is the real file, and retrying it
					// without its key only logged a false "would not unpack" note.
					client.js5Archive5.discardUnpacked(locationsMapFileIds[id]);
					byte[] plain = client.js5Archive5.fetchFile(locationsMapFileIds[id], 0);
					if (plain != null && plain.length > 1) {
						locationMapFilesBuffer[id] = plain;
						System.out.println("Scene: loc file for region " + (regionBitPacked[id] >> 8) + ","
							+ (regionBitPacked[id] & 0xFF) + " decoded without a key");
					}
				}
				if (locationMapFilesBuffer[id] == null) {
					fileExists = false;
					mapFilesMissingCount++;
				}
			}

			if (GlRenderer.enabled) {
				if (underWaterMapFileIds[id] != -1 && underWaterMapFilesBuffer[id] == null) {
					underWaterMapFilesBuffer[id] = client.js5Archive5.fetchFile(underWaterMapFileIds[id], 0);
					if (underWaterMapFilesBuffer[id] == null) {
						fileExists = false;
						mapFilesMissingCount++;
					}
				}
				if (underWaterLocationsMapFileIds[id] != -1 && underWaterLocationsMapFilesBuffer[id] == null) {
					underWaterLocationsMapFilesBuffer[id] = client.js5Archive5.fetchFile(underWaterLocationsMapFileIds[id], 0);
					if (underWaterLocationsMapFilesBuffer[id] == null) {
						mapFilesMissingCount++;
						fileExists = false;
					}
				}
			}

			if (npcSpawnsFileIds != null && npcSpawnsFilesBuffer[id] == null && npcSpawnsFileIds[id] != -1) {
				try {
					npcSpawnsFilesBuffer[id] = client.js5Archive5.fetchFile(npcSpawnsFileIds[id], regionsXteaKeys[id], 0);
				} catch (RuntimeException ex) {
					npcSpawnsFilesBuffer[id] = null;
				}
				if (npcSpawnsFilesBuffer[id] == null) {
					mapFilesMissingCount++;
					fileExists = false;
				}
			}
		}

		// Which regions of this scene the cache could not supply. Taken here, before
		// readStaticTerrain releases the bytes it has read, so "no file" means the
		// cache has no map group for the region rather than "already read".
		// Tally every loc slot rather than the fetches of this pass. The buffers are
		// kept across rebuilds now, so counting fetches read "0 loc files read" on
		// later scenes, and a group the cache cannot decode arrives as a one-byte
		// empty file, which every caller counts as a successful read: that is how a
		// region drawing bare floor still reported "0 failed to unpack" (step 198).
		int locFilesRead = 0;
		int locFilesEmpty = 0;
		int locFilesFailed = 0;
		StringBuilder locFileFailures = null;
		for (int slot = 0; slot < locationMapFilesBuffer.length; slot++) {
			if (locationsMapFileIds[slot] == -1) {
				continue;
			}
			byte[] locFile = locationMapFilesBuffer[slot];
			if (locFile != null && locFile.length > 1) {
				locFilesRead++;
				continue;
			}
			if (locFile == null) {
				locFilesFailed++;
			} else {
				locFilesEmpty++;
			}
			// The slot's packed region is what the map group was named after, so the
			// line can name the region instead of an index into the fetch array.
			locFileFailures = locFileFailures == null ? new StringBuilder() : locFileFailures.append("; ");
			locFileFailures.append(regionBitPacked[slot] >> 8).append(',').append(regionBitPacked[slot] & 0xFF);
		}
		System.out.println("Scene: " + locFilesRead + " loc files read, " + locFilesEmpty + " empty, "
			+ locFilesFailed + " missing" + (locFileFailures == null ? "" : " (regions " + locFileFailures + ")"));
		@Pc(1) boolean[] noTerrain = new boolean[mapFilesBuffer.length];
		for (int d = 0; d < mapFilesBuffer.length; d++) {
			noTerrain[d] = mapFilesBuffer[d] == null;
		}
		if (mapElementList == null) {
			if (map == null || !client.js5Archive23.isGroupNameValid(JagString.concatenate(new JagString[]{map.group, LABELS_SUFFIX}))) {
				mapElementList = new MapElementList(0);
			} else if (client.js5Archive23.isGroupReady(JagString.concatenate(new JagString[]{map.group, LABELS_SUFFIX}))) {
				mapElementList = MapElementList.create(JagString.concatenate(new JagString[]{map.group, LABELS_SUFFIX}), client.js5Archive23);
			} else {
				fileExists = false;
				mapFilesMissingCount++;
			}
		}

		if (!fileExists) {
			loadingScreenState = 1;
			return;
		}

		missingLocModelCount = 0;
		fileExists = true;
		@Pc(320) int chunkX;
		@Pc(309) int chunkY;
		for (id = 0; id < mapFilesBuffer.length; id++) {
			@Pc(294) byte[] locData = locationMapFilesBuffer[id];
			if (locData != null) {
				chunkY = (regionBitPacked[id] & 0xFF) * 64 - Camera.originY;
				chunkX = (regionBitPacked[id] >> 8) * 64 - Camera.originX;
				if (SceneGraph.dynamicMapRegion) {
					chunkY = 10;
					chunkX = 10;
				}
				fileExists &= areLocModelsReady(chunkX, chunkY, locData);
			}
			if (GlRenderer.enabled) {
				locData = underWaterLocationsMapFilesBuffer[id];
				if (locData != null) {
					chunkX = (regionBitPacked[id] >> 8) * 64 - Camera.originX;
					chunkY = (regionBitPacked[id] & 0xFF) * 64 - Camera.originY;
					if (SceneGraph.dynamicMapRegion) {
						chunkY = 10;
						chunkX = 10;
					}
					fileExists &= areLocModelsReady(chunkX, chunkY, locData);
				}
			}
		}
		if (!fileExists) {
			loadingScreenState = 2;
			return;
		}

		if (loadingScreenState != 0) {
			Fonts.drawTextOnScreen(true, JagString.concatenate(new JagString[]{LocalizedText.LOADING, COMPLETE_PERCENT}));
		}

		client.audioLoop();
		client.unloadForRebuild();
		@Pc(420) boolean hasUnderWaterMap = false;
		@Pc(427) int i;
		if (GlRenderer.enabled && Preferences.highWaterDetail) {
			for (i = 0; i < mapFilesBuffer.length; i++) {
				if (underWaterLocationsMapFilesBuffer[i] != null || underWaterMapFilesBuffer[i] != null) {
					hasUnderWaterMap = true;
					break;
				}
			}
		}
		long mark = System.currentTimeMillis();
		SceneGraph.init(GlobalConfig.sceneRadius(), hasUnderWaterMap);
		if (SceneGraph.dynamicMapRegion) {
			houseLog("rebuildMap: house arrays allocated, scene " + SceneGraph.SIZE + " x " + SceneGraph.SIZE);
		}
		mark = rebuildStep("arrays allocated", mark);
		for (i = 0; i < 4; i++) {
			PathFinder.collisionMaps[i].clear();
		}
		for (i = 0; i < 4; i++) {
			for (chunkX = 0; chunkX < SceneGraph.SIZE; chunkX++) {
				for (chunkY = 0; chunkY < SceneGraph.SIZE; chunkY++) {
					SceneGraph.renderFlags[i][chunkX][chunkY] = 0;
				}
			}
		}
		AreaSoundManager.clear(false);
		mark = rebuildStep("collision maps + render flags cleared", mark);
		if (GlRenderer.enabled) {
			ShadowManager.shadowMapImage.clear();
			// The shadow grid covers the whole scene, not the server's 13 chunks.
			@Pc(1) int shadowChunks = Math.min(SceneGraph.CHUNKS, ShadowManager.gridChunks());
			for (i = 0; i < shadowChunks; i++) {
				for (chunkX = 0; chunkX < shadowChunks; chunkX++) {
					ShadowManager.shadows[i][chunkX].outputToSprite = true;
				}
			}
		}
		if (GlRenderer.enabled) {
			LightingManager.clearLightGrid();
		}
		if (GlRenderer.enabled) {
			FogManager.setDefaultChunksAtmosphere();
		}
		client.audioLoop();
		// 9Lite: this used to be a full System.gc() on every map rebuild - 27-32 ms of
		// the client thread blocked for nothing, measured on three region changes.
		// The scene arrays it was collecting were just released and the young
		// generation collects on its own; nothing here needs the pause.
		mark = rebuildStep("gc skipped", mark);
		ClientProt.ping(true);
		SceneGraph.load(false);
		mark = rebuildStep("scene load", mark);
		if (!SceneGraph.dynamicMapRegion) {
			readStaticTerrain(false);
			blockRegionsWithoutTerrain(noTerrain);
			mark = rebuildStep("terrain", mark);
			if (SceneGraph.SIZE > 104) {
				int loadedRegions = 0;
				for (int r = 0; r < mapFilesBuffer.length; r++) {
					if (mapFilesBuffer[r] != null) {
						loadedRegions++;
					}
				}
				System.out.println("Scene: " + SceneGraph.SIZE + " x " + SceneGraph.SIZE + " tiles, "
					+ loadedRegions + " of " + mapFilesBuffer.length + " map regions loaded, terrain "
					+ (SceneGraph.TILE_OFFSET + 52) + " tiles ahead");
			}
			ClientProt.ping(true);
			if (GlRenderer.enabled) {
				i = PlayerList.self.movementQueueX[0] >> 3;
				chunkX = PlayerList.self.movementQueueY[0] >> 3;
				FogManager.setLightPosition(chunkX, i);
			}
			readStaticLocs(false);
			mark = rebuildStep("locs", mark);
			rebuildMark("terrain and locs", rebuildStart);
			// Always printed: a scene whose far regions had no key draws terrain with
			// nothing on it, and this is the number that shows it (step 191).
			System.out.println("Scene: " + SceneGraph.locsPlaced + " locs placed in a "
				+ SceneGraph.SIZE + " x " + SceneGraph.SIZE + " scene");
			if (npcSpawnsFilesBuffer != null) {
				decodeNpcFiles();
			}
		}
		if (SceneGraph.dynamicMapRegion) {
			readDynamicTerrain(false);
			ClientProt.ping(true);
			if (GlRenderer.enabled) {
				i = PlayerList.self.movementQueueX[0] >> 3;
				chunkX = PlayerList.self.movementQueueY[0] >> 3;
				FogManager.setLightPosition(chunkX, i);
			}
			readDynamicLocs(false);
		}
		client.unloadForRebuild();
		ClientProt.ping(true);
		if (GlRenderer.enabled && simulatedGlOomLeft > 0
				&& (SceneGraph.SIZE > 104 || simulatedGlOomSmall || simulatedGlOomFired)) {
			simulatedGlOomLeft--;
			simulatedGlOomFired = true;
			throw new GLException("GL-Error 0x505 while creating mutable storage for target 0x8892 -> buffer 2 of size 44316");
		}
		SceneGraph.buildScene(PathFinder.collisionMaps, false);
		// 9Lite: the occluder arrays are grown on demand now, so this count says
		// whether an extended scene ever exceeded the 500 the vanilla scene sized.
		System.out.println("Scene: " + SceneGraph.occluderCount + " occluders, "
			+ SceneGraph.occluders.length + " slots");
		rebuildMark("geometry", rebuildStart);
		if (GlRenderer.enabled) {
			LightingManager.buildLightGrid();
		}
		ClientProt.ping(true);
		i = SceneGraph.firstVisibleLevel;
		if (i > Player.plane) {
			i = Player.plane;
		}
		if (i < Player.plane - 1) {
		}
		if (SceneGraph.allLevelsAreVisible()) {
			SceneGraph.setBaseLevel(0);
		} else {
			SceneGraph.setBaseLevel(SceneGraph.firstVisibleLevel);
		}
		SceneGraph.unload();
		if (GlRenderer.enabled && hasUnderWaterMap) {
			SceneGraph.setUnderwater(true);
			SceneGraph.load(true);
			if (!SceneGraph.dynamicMapRegion) {
				readStaticTerrain(true);
				ClientProt.ping(true);
				readStaticLocs(true);
			}
			if (SceneGraph.dynamicMapRegion) {
				readDynamicTerrain(true);
				ClientProt.ping(true);
				readDynamicLocs(true);
			}
			client.unloadForRebuild();
			ClientProt.ping(true);
			SceneGraph.buildScene(PathFinder.collisionMaps, true);
			ClientProt.ping(true);
			SceneGraph.unload();
			SceneGraph.setUnderwater(false);
		}
		if (GlRenderer.enabled) {
			@Pc(1) int shadowChunks = Math.min(SceneGraph.CHUNKS, ShadowManager.gridChunks());
			for (chunkX = 0; chunkX < shadowChunks; chunkX++) {
				for (chunkY = 0; chunkY < shadowChunks; chunkY++) {
					ShadowManager.shadows[chunkX][chunkY].buildShadowMesh(SceneGraph.tileHeights[0], chunkX * 8, chunkY * 8);
				}
			}
		}
		rebuildMark("shadows", rebuildStart);
		for (chunkX = 0; chunkX < SceneGraph.SIZE; chunkX++) {
			for (chunkY = 0; chunkY < SceneGraph.SIZE; chunkY++) {
				Protocol.spawnGroundObject(chunkY, chunkX);
			}
		}
		rebuildMark("ground items", rebuildStart);
		ScriptRunner.updateRoofRemovalMode();
		client.audioLoop();
		ChangeLocRequest.flush();
		client.unloadForRebuild();
		glModelsInvalidated = false;
		if (GameShell.frame != null && Protocol.socket != null && client.gameState == 25) {
			Protocol.outboundBuffer.p1isaac(20);
			Protocol.outboundBuffer.p4(1057001181);
		}
		if (!SceneGraph.dynamicMapRegion) {
			int reach = 6 + SceneGraph.CHUNK_OFFSET;
			@Pc(815) int maxRegionY = (SceneGraph.centralZoneY + reach) / 8;
			@Pc(821) int minRegionY = (SceneGraph.centralZoneY - reach) / 8;
			chunkX = (SceneGraph.centralZoneX - reach) / 8;
			chunkY = (SceneGraph.centralZoneX + reach) / 8;
			for (@Pc(837) int prefetchX = chunkX - 1; prefetchX <= chunkY + 1; prefetchX++) {
				for (@Pc(850) int prefetchY = minRegionY - 1; prefetchY <= maxRegionY + 1; prefetchY++) {
					if (prefetchX < chunkX || prefetchX > chunkY || prefetchY < minRegionY || prefetchY > maxRegionY) {
						client.js5Archive5.prefetchGroup(JagString.concatenate(new JagString[]{MAP_PREFIX, JagString.parseInt(prefetchX), UNDERSCORE, JagString.parseInt(prefetchY)}));
						client.js5Archive5.prefetchGroup(JagString.concatenate(new JagString[]{LOC_PREFIX, JagString.parseInt(prefetchX), UNDERSCORE, JagString.parseInt(prefetchY)}));
					}
				}
			}
		}
		Protocol.replayQueuedZonePackets();
		if (SceneGraph.dynamicMapRegion) {
			houseLog("rebuildMap: house scene ready, locs placed " + SceneGraph.locsPlaced);
		}
		if (client.gameState == 28) {
			client.setGameState(10);
		} else {
			client.setGameState(30);
			if (Protocol.socket != null) {
				Protocol.outboundBuffer.p1isaac(110);
			}
		}
		WorldMap.restorePreviousMap();
		client.audioLoop();
		GameShell.resetTimer();
	}

	@OriginalMember(owner = "client!dm", name = "a", descriptor = "(BII[B)Z")
	public static boolean areLocModelsReady(@OriginalArg(1) int offsetX, @OriginalArg(2) int offsetY, @OriginalArg(3) byte[] data) {
		@Pc(15) boolean allReady = true;
		@Pc(17) int locId = -1;
		@Pc(22) Buffer buf = new Buffer(data);
		nextLoc:
		while (true) {
			@Pc(26) int locIdDelta = buf.gVarSmart();
			if (locIdDelta == 0) {
				return allReady;
			}
			@Pc(33) int packedPos = 0;
			locId += locIdDelta;
			@Pc(39) boolean locFound = false;
			while (true) {
				@Pc(78) int locShape;
				@Pc(95) LocType locType;
				do {
					@Pc(72) int tileX;
					@Pc(68) int tileY;
					do {
						do {
							do {
								do {
									@Pc(45) int posDelta;
									while (locFound) {
										posDelta = buf.gsmarts();
										if (posDelta == 0) {
											continue nextLoc;
										}
										buf.g1();
									}
									posDelta = buf.gsmarts();
									if (posDelta == 0) {
										continue nextLoc;
									}
									packedPos += posDelta - 1;
									@Pc(58) int localY = packedPos & 0x3F;
									@Pc(64) int localX = packedPos >> 6 & 0x3F;
									tileY = offsetY + localY;
									tileX = offsetX + localX;
									locShape = buf.g1() >> 2;
								} while (tileX <= 0);
							} while (tileY <= 0);
													} while (tileX >= SceneGraph.SIZE - 1);
						} while (tileY >= SceneGraph.SIZE - 1);
					locType = LocTypeList.get(locId);
				} while (locShape == 22 && !Preferences.showGroundDecorations && locType.interactable == 0 && locType.blockwalk != 1 && !locType.forcedecor);
				locFound = true;
				if (!locType.isReady()) {
					allReady = false;
					missingLocModelCount++;
				}
			}
		}
	}

	@OriginalMember(owner = "client!t", name = "a", descriptor = "(ZB)V")
	public static void readDynamicLocs(@OriginalArg(0) boolean underwater) {
		@Pc(19) byte levelCount;
		@Pc(21) byte[][] locFiles;
		if (GlRenderer.enabled && underwater) {
			locFiles = underWaterLocationsMapFilesBuffer;
			levelCount = 1;
		} else {
			levelCount = 4;
			locFiles = locationMapFilesBuffer;
		}
		for (@Pc(29) int level = 0; level < levelCount; level++) {
			client.audioLoop();
			for (@Pc(36) int chunkX = 0; chunkX < 13; chunkX++) {
				for (@Pc(43) int chunkY = 0; chunkY < 13; chunkY++) {
					@Pc(56) int chunkData = Protocol.buildAreaChunks[level][chunkX][chunkY];
					if (chunkData != -1) {
						@Pc(67) int srcLevel = chunkData >> 24 & 0x3;
						if (!underwater || srcLevel == 0) {
							@Pc(77) int rotation = chunkData >> 1 & 0x3;
							@Pc(83) int srcChunkX = chunkData >> 14 & 0x3FF;
							@Pc(89) int srcChunkY = chunkData >> 3 & 0x7FF;
							@Pc(99) int packedRegion = srcChunkY / 8 + (srcChunkX / 8 << 8);
							for (@Pc(101) int regionIdx = 0; regionIdx < regionBitPacked.length; regionIdx++) {
								if (regionBitPacked[regionIdx] == packedRegion && locFiles[regionIdx] != null) {
									readDynamicRegionLocs(PathFinder.collisionMaps, level, locFiles[regionIdx], srcLevel, rotation, chunkX * 8, chunkY * 8, underwater, (srcChunkX & 0x7) * 8, (srcChunkY & 0x7) * 8);
									break;
								}
							}
						}
					}
				}
			}
		}
	}

	@OriginalMember(owner = "client!rj", name = "a", descriptor = "([Lclient!mj;I[BIIIIZIIB)V")
	public static void readDynamicRegionLocs(@OriginalArg(0) CollisionMap[] collisionMaps, @OriginalArg(1) int destLevel, @OriginalArg(2) byte[] data, @OriginalArg(3) int srcLevel, @OriginalArg(4) int chunkRotation, @OriginalArg(5) int destBaseX, @OriginalArg(6) int destBaseY, @OriginalArg(7) boolean underwater, @OriginalArg(8) int srcBaseX, @OriginalArg(9) int srcBaseY) {
		@Pc(7) int locId = -1;
		@Pc(12) Buffer buf = new Buffer(data);
		while (true) {
			@Pc(20) int locIdDelta = buf.gVarSmart();
			if (locIdDelta == 0) {
				return;
			}
			locId += locIdDelta;
			@Pc(31) int packedPos = 0;
			while (true) {
				@Pc(35) int posDelta = buf.gsmarts();
				if (posDelta == 0) {
					break;
				}
				packedPos += posDelta - 1;
				@Pc(50) int localY = packedPos & 0x3F;
				@Pc(56) int localX = packedPos >> 6 & 0x3F;
				@Pc(60) int level = packedPos >> 12;
				@Pc(64) int attributes = buf.g1();
				@Pc(68) int locShape = attributes >> 2;
				@Pc(72) int locRotation = attributes & 0x3;
				if (srcLevel == level && localX >= srcBaseX && localX < srcBaseX + 8 && srcBaseY <= localY && srcBaseY + 8 > localY) {
					@Pc(103) LocType locType = LocTypeList.get(locId);
					@Pc(120) int destX = rotateLocX(localY & 0x7, chunkRotation, locRotation, locType.length, locType.width, localX & 0x7) + destBaseX;
					@Pc(137) int destY = rotateLocY(locType.width, chunkRotation, locType.length, localX & 0x7, locRotation, localY & 0x7) + destBaseY;
					if (destX > 0 && destY > 0 && destX < SceneGraph.SIZE - 1 && destY < SceneGraph.SIZE - 1) {
						@Pc(154) CollisionMap collisionMap = null;
						if (!underwater) {
							@Pc(159) int collisionLevel = destLevel;
							if ((SceneGraph.renderFlags[1][destX][destY] & 0x2) == 2) {
								collisionLevel = destLevel - 1;
							}
							if (collisionLevel >= 0) {
								collisionMap = collisionMaps[collisionLevel];
							}
						}
						SceneGraph.addLoc(destLevel, !underwater, destLevel, underwater, collisionMap, locId, locShape, destX, destY, locRotation + chunkRotation & 0x3);
					}
				}
			}
		}
	}

	@OriginalMember(owner = "client!eb", name = "a", descriptor = "(IIIIIII)I")
	public static int rotateLocX(@OriginalArg(0) int srcY, @OriginalArg(1) int chunkRotation, @OriginalArg(2) int locRotation, @OriginalArg(3) int locLength, @OriginalArg(4) int locWidth, @OriginalArg(6) int srcX) {
		if ((locRotation & 0x1) == 1) {
			@Pc(10) int temp = locWidth;
			locWidth = locLength;
			locLength = temp;
		}
		@Pc(18) int rotation = chunkRotation & 0x3;
		if (rotation == 0) {
			return srcX;
		} else if (rotation == 1) {
			return srcY;
		} else if (rotation == 2) {
			return 7 + 1 - srcX - locWidth;
		} else {
			return 7 + 1 - srcY - locLength;
		}
	}

	@OriginalMember(owner = "client!th", name = "a", descriptor = "(IIBIIII)I")
	public static int rotateLocY(@OriginalArg(0) int locWidth, @OriginalArg(1) int chunkRotation, @OriginalArg(3) int locLength, @OriginalArg(4) int srcX, @OriginalArg(5) int locRotation, @OriginalArg(6) int srcY) {
		if ((locRotation & 0x1) == 1) {
			@Pc(9) int temp = locWidth;
			locWidth = locLength;
			locLength = temp;
		}
		@Pc(29) int rotation = chunkRotation & 0x3;
		if (rotation == 0) {
			return srcY;
		} else if (rotation == 1) {
			return 7 + 1 - srcX - locWidth;
		} else if (rotation == 2) {
			return 1 + 7 - locLength - srcY;
		} else {
			return srcX;
		}
	}

	@OriginalMember(owner = "client!mh", name = "h", descriptor = "(B)V")
	public static void decodeNpcFiles() {
		@Pc(10) int regionCount = npcSpawnsFilesBuffer.length;
		for (@Pc(16) int i = 0; i < regionCount; i++) {
			if (npcSpawnsFilesBuffer[i] != null) {
				@Pc(25) int regionSlot = -1;
				for (@Pc(27) int j = 0; j < decodedNpcRegionCount; j++) {
					if (decodedNpcRegions[j] == regionBitPacked[i]) {
						regionSlot = j;
						break;
					}
				}
				if (regionSlot == -1) {
					decodedNpcRegions[decodedNpcRegionCount] = regionBitPacked[i];
					regionSlot = decodedNpcRegionCount++;
				}
				@Pc(67) int npcIndex = 0;
				@Pc(74) Buffer buf = new Buffer(npcSpawnsFilesBuffer[i]);
				while (buf.offset < npcSpawnsFilesBuffer[i].length && npcIndex < 511) {
					@Pc(97) int npcSlot = npcIndex++ << 6 | regionSlot;
					@Pc(103) int packedSpawn = buf.g2();
					@Pc(107) int spawnPlane = packedSpawn >> 14;
					@Pc(113) int localX = packedSpawn >> 7 & 0x3F;
					@Pc(125) int tileX = localX + (regionBitPacked[i] >> 8) * 64 - Camera.originX;
					@Pc(129) int localY = packedSpawn & 0x3F;
					@Pc(142) int tileY = localY + (regionBitPacked[i] & 0xFF) * 64 - Camera.originY;
					@Pc(148) NpcType npcType = NpcTypeList.get(buf.g2());
					if (NpcList.npcs[npcSlot] == null && (npcType.loginscreenproperties & 0x1) > 0 && spawnPlane == SceneGraph.centralPlane && tileX >= 0 && npcType.size + tileX < SceneGraph.SIZE && tileY >= 0 && tileY + npcType.size < SceneGraph.SIZE) {
						NpcList.npcs[npcSlot] = new Npc();
						@Pc(198) Npc npc = NpcList.npcs[npcSlot];
						NpcList.ids[NpcList.size++] = npcSlot;
						npc.lastSeenLoop = client.loop;
						npc.setNpcType(npcType);
						npc.setSize(npc.type.size);
						npc.targetAngle = npc.currentAngle = PathingEntity.ANGLES[npc.type.spawndirection];
						npc.turnSpeed = npc.type.rotationspeed;
						if (npc.turnSpeed == 0) {
							npc.currentAngle = 0;
						}
						npc.basTypeId = npc.type.bastypeid;
						npc.teleport(npc.getSize(), tileX, tileY, true);
					}
				}
			}
		}
	}

	@OriginalMember(owner = "client!ha", name = "a", descriptor = "(ZB)V")
	public static void readDynamicTerrain(@OriginalArg(0) boolean underwater) {
		@Pc(11) byte levelCount;
		@Pc(13) byte[][] terrainFiles;
		if (GlRenderer.enabled && underwater) {
			levelCount = 1;
			terrainFiles = underWaterMapFilesBuffer;
		} else {
			terrainFiles = mapFilesBuffer;
			levelCount = 4;
		}
		for (@Pc(21) int level = 0; level < levelCount; level++) {
			client.audioLoop();
			for (@Pc(32) int chunkX = 0; chunkX < 13; chunkX++) {
				for (@Pc(39) int chunkY = 0; chunkY < 13; chunkY++) {
					@Pc(52) int chunkData = Protocol.buildAreaChunks[level][chunkX][chunkY];
					@Pc(54) boolean found = false;
					if (chunkData != -1) {
						@Pc(65) int srcLevel = chunkData >> 24 & 0x3;
						if (!underwater || srcLevel == 0) {
							@Pc(76) int srcChunkY = chunkData >> 3 & 0x7FF;
							@Pc(82) int rotation = chunkData >> 1 & 0x3;
							@Pc(88) int srcChunkX = chunkData >> 14 & 0x3FF;
							@Pc(98) int packedRegion = (srcChunkX / 8 << 8) + srcChunkY / 8;
							for (@Pc(100) int regionIdx = 0; regionIdx < regionBitPacked.length; regionIdx++) {
								if (regionBitPacked[regionIdx] == packedRegion && terrainFiles[regionIdx] != null) {
									SceneGraph.readDynamicTerrain(rotation, chunkX * 8, level, PathFinder.collisionMaps, chunkY * 8, terrainFiles[regionIdx], srcLevel, (srcChunkY & 0x7) * 8, (srcChunkX & 0x7) * 8, underwater);
									found = true;
									break;
								}
							}
						}
					}
					if (!found) {
						SceneGraph.clearTerrainRegion(level, chunkY * 8, chunkX * 8, 8, 8);
					}
				}
			}
		}
	}

	@OriginalMember(owner = "client!ha", name = "a", descriptor = "(I)V")
	public static void processInterface() {
		if (!Cs1ScriptRunner.isMenuOpen) {
			if (MiniMenu.clickProcessingState != 0) {
				ScriptRunner.interfaceMouseX = Mouse.lastHandledClickX;
				ScriptRunner.interfaceMouseY = Mouse.lastHandledClickY;
			} else if (Mouse.clickButton == 0) {
				ScriptRunner.interfaceMouseX = Mouse.lastMouseX;
				ScriptRunner.interfaceMouseY = Mouse.lastMouseY;
			} else {
				ScriptRunner.interfaceMouseX = Mouse.clickX;
				ScriptRunner.interfaceMouseY = Mouse.clickY;
			}
			MiniMenu.size = 1;
			MiniMenu.ops[0] = LocalizedText.CANCEL;
			MiniMenu.opBases[0] = JagString.EMPTY;
			MiniMenu.actions[0] = 1005;
			MiniMenu.cursors[0] = MiniMenu.defaultCursorId;
			MiniMenu.lastBankItem = -1;
			MiniMenu.lastBankSlot = -1;
		}
		if (InterfaceList.topLevelInterface != -1) {
			InterfaceList.updateAnimations(InterfaceList.topLevelInterface);
		}
		@Pc(60) int i;
		for (i = 0; i < InterfaceList.rectangles; i++) {
			if (InterfaceList.rectangleDirty[i]) {
				InterfaceList.rectangleRedraw[i] = true;
			}
			InterfaceList.rectangleDirtySnapshot[i] = InterfaceList.rectangleDirty[i];
			InterfaceList.rectangleDirty[i] = false;
		}
		tooltipComponent = null;
		Cs1ScriptRunner.gameSceneTooltipX = -1;
		InterfaceList.viewportX = -1;
		InterfaceList.mouseOverInventoryInterface = null;
		if (GlRenderer.enabled) {
			ScriptRunner.glSceneNeedsRender = true;
		}
		InterfaceList.currentRenderLoop = client.loop;
		if (InterfaceList.topLevelInterface != -1) {
			InterfaceList.rectangles = 0;
			Cs1ScriptRunner.renderTopLevelInterface();
		}
		if (GlRenderer.enabled) {
			GlRaster.resetClipRegion();
		} else {
			SoftwareRaster.resetClip();
		}
		if (!Cs1ScriptRunner.isMenuOpen) {
			PluginRepository.OnMiniMenuCreate();
		}
		MiniMenu.sort();
		// 9Lite: after the sort, because add() refuses entries once the menu is open.
		MiniMenu.appendInventoryTagEntries();
		MiniMenu.appendBankPlaceholderEntries();
		LiteHooks.menuChanged();
		if (Cs1ScriptRunner.isMenuOpen) {
			if (InterfaceList.useStyledMenu) {
				MiniMenu.drawB();
			} else {
				MiniMenu.drawA();
			}
		} else if (tooltipComponent != null) {
			MiniMenu.renderTooltip(tooltipComponent, Cs1ScriptRunner.tooltipRenderY, Cs1ScriptRunner.tooltipRenderX);
		} else if (Cs1ScriptRunner.gameSceneTooltipX != -1) {
			MiniMenu.renderTooltip(null, InterfaceList.viewportX, Cs1ScriptRunner.gameSceneTooltipX);
		}
		i = Cs1ScriptRunner.isMenuOpen ? -1 : getActiveCursorId();
		if (i == -1) {
			i = ScriptRunner.scriptCursorId;
		}
		InterfaceList.setCursor(i);
		if (MiniMenu.minimapWalkState == 1) {
			MiniMenu.minimapWalkState = 2;
		}
		if (Protocol.viewportWalkState == 1) {
			Protocol.viewportWalkState = 2;
		}
		if (Cheat.rectDebug == 3) {
			for (@Pc(189) int j = 0; j < InterfaceList.rectangles; j++) {
				if (InterfaceList.rectangleDirtySnapshot[j]) {
					if (GlRenderer.enabled) {
						GlRaster.fillRectAlpha(InterfaceList.rectangleX[j], InterfaceList.rectangleY[j], InterfaceList.rectangleWidth[j], InterfaceList.rectangleHeight[j], 16711935, 128);
					} else {
						SoftwareRaster.fillRectAlpha(InterfaceList.rectangleX[j], InterfaceList.rectangleY[j], InterfaceList.rectangleWidth[j], InterfaceList.rectangleHeight[j], 16711935, 128);
					}
				} else if (InterfaceList.rectangleRedraw[j]) {
					if (GlRenderer.enabled) {
						GlRaster.fillRectAlpha(InterfaceList.rectangleX[j], InterfaceList.rectangleY[j], InterfaceList.rectangleWidth[j], InterfaceList.rectangleHeight[j], 16711680, 128);
					} else {
						SoftwareRaster.fillRectAlpha(InterfaceList.rectangleX[j], InterfaceList.rectangleY[j], InterfaceList.rectangleWidth[j], InterfaceList.rectangleHeight[j], 16711680, 128);
					}
				}
			}
		}
		AreaSoundManager.redraw(Protocol.sceneDelta, PlayerList.self.xFine, PlayerList.self.yFine, Player.plane);
		Protocol.sceneDelta = 0;
	}

	@OriginalMember(owner = "client!tb", name = "h", descriptor = "(I)I")
	public static int getActiveCursorId() {
		if (Keyboard.pressedKeys[Keyboard.KEY_SHIFT] && MiniMenu.size > 2) {
			final int shifted = LiteHooks.shiftClickMenuEntry();
			if (shifted >= 0 && shifted < MiniMenu.size) {
				return MiniMenu.cursors[shifted];
			}
		}
		return Cheat.shiftClick && Keyboard.pressedKeys[Keyboard.KEY_SHIFT] && MiniMenu.size > 2 ? MiniMenu.cursors[MiniMenu.shiftClickIndex()] : MiniMenu.cursors[MiniMenu.size - 1];
	}

	@OriginalMember(owner = "client!gn", name = "a", descriptor = "(ZI)V")
	public static void readStaticTerrain(@OriginalArg(0) boolean underwater) {
		@Pc(7) byte levelCount;
		@Pc(9) byte[][] terrainFiles;
		if (GlRenderer.enabled && underwater) {
			levelCount = 1;
			terrainFiles = underWaterMapFilesBuffer;
		} else {
			levelCount = 4;
			terrainFiles = mapFilesBuffer;
		}
		@Pc(18) int regionCount = terrainFiles.length;
		@Pc(20) int i;
		@Pc(38) int baseX;
		@Pc(49) int baseY;
		@Pc(53) byte[] terrainData;
		for (i = 0; i < regionCount; i++) {
			baseX = (regionBitPacked[i] >> 8) * 64 - Camera.originX;
			baseY = (regionBitPacked[i] & 0xFF) * 64 - Camera.originY;
			terrainData = terrainFiles[i];
			if (terrainData != null) {
				client.audioLoop();
				int centre = (SceneGraph.CHUNK_OFFSET + 6) * 8;
				SceneGraph.readTerrain(PathFinder.collisionMaps, underwater, SceneGraph.centralZoneX * 8 - centre, baseY, baseX, SceneGraph.centralZoneY * 8 - centre, terrainData);
			}
		}
		for (i = 0; i < regionCount; i++) {
			baseX = (regionBitPacked[i] >> 8) * 64 - Camera.originX;
			baseY = (regionBitPacked[i] & 0xFF) * 64 - Camera.originY;
			terrainData = terrainFiles[i];
			if (terrainData == null && SceneGraph.centralZoneY < 800) {
				client.audioLoop();
				for (@Pc(130) int level = 0; level < levelCount; level++) {
					SceneGraph.clearTerrainRegion(level, baseY, baseX, 64, 64);
				}
			}
		}
	}

	@OriginalMember(owner = "client!j", name = "g", descriptor = "(I)V")
	public static void clearLoginScreenSprites() {
		menuBottomFillSprite = null;
		menuHeaderFillSprite = null;
		menuSideFillSprite = null;
		menuHeaderEdgeSprite = null;
		menuBottomEdgeSprite = null;
	}
}
