package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalMember;
import org.openrs2.deob.annotation.Pc;

public class ObjTypeList {
	@OriginalMember(owner = "client!cb", name = "Y", descriptor = "Lclient!n;")
	public static final SoftLruHashTable types = new SoftLruHashTable(64);
	@OriginalMember(owner = "client!tl", name = "c", descriptor = "Lclient!n;")
	public static final SoftLruHashTable models = new SoftLruHashTable(50);
	@OriginalMember(owner = "client!jd", name = "c", descriptor = "Lclient!n;")
	public static final SoftLruHashTable objectSpriteCache = new SoftLruHashTable(100);
	@OriginalMember(owner = "client!tg", name = "f", descriptor = "Z")
	public static boolean allowMembers;
	@OriginalMember(owner = "client!sj", name = "r", descriptor = "Lclient!ve;")
	public static Js5 modelsArchive;
	@OriginalMember(owner = "client!um", name = "U", descriptor = "Lclient!dd;")
	public static SoftwareFont font;
	@OriginalMember(owner = "client!wa", name = "X", descriptor = "[Lclient!na;")
	public static JagString[] defaultOps = null;
	@OriginalMember(owner = "client!ld", name = "g", descriptor = "[Lclient!na;")
	public static JagString[] defaultIops = null;
	@OriginalMember(owner = "client!nh", name = "eb", descriptor = "I")
	public static int capacity;
	@OriginalMember(owner = "client!nd", name = "n", descriptor = "Lclient!ve;")
	public static Js5 archive;

	/** 9Lite: set when an empty item file was seen, so its note is printed once. */
	private static boolean emptyObjectSeen;

	/** 9Lite: how many item files in this cache carry no bytes at all. */
	public static int emptyObjectCount;

	@OriginalMember(owner = "client!th", name = "a", descriptor = "(ZBLclient!ve;Lclient!dd;Lclient!ve;)V")
	public static void init(@OriginalArg(2) Js5 objArchive, @OriginalArg(3) SoftwareFont softwareFont, @OriginalArg(4) Js5 modelsJs5) {
		allowMembers = true;
		modelsArchive = modelsJs5;
		archive = objArchive;
		@Pc(23) int lastGroup = archive.capacity() - 1;
		capacity = archive.getGroupCapacity(lastGroup) + lastGroup * 256;
		defaultIops = new JagString[]{null, null, null, null, LocalizedText.DROP};
		defaultOps = new JagString[]{null, null, LocalizedText.TAKE, null, null};
		font = softwareFont;
	}

	@OriginalMember(owner = "client!fk", name = "a", descriptor = "(IB)Lclient!h;")
	public static ObjType get(@OriginalArg(0) int id) {
		@Pc(6) ObjType obj = (ObjType) types.get(id);
		if (obj != null) {
			return obj;
		}
		@Pc(25) byte[] data = archive.fetchFile(getGroupId(id), getFileId(id));
		obj = new ObjType();
		obj.id = id;
		// 9Lite: an item file with no bytes is not a definition. Measured in step 502: the
		// last group of the object archive (ids 4608 to 4863, 256 of them) holds empty
		// files, and decoding one read past its end in Buffer.g1, which stopped the client
		// at startup from Equipment.init. Whether those files have arrived when that walk
		// runs decides if it stops, which is why a kill changed the timing.
		if (data != null && data.length == 0) {
			emptyObjectCount++;
			if (!emptyObjectSeen) {
				emptyObjectSeen = true;
				System.out.println("ObjType: item " + id
					+ " is an empty item file, taken as empty (the count follows the item walk)");
			}
			data = null;
		}
		if (data != null) {
			// A definition that still ends before its last field must not stop the client
			// either; it is taken as empty and the id and byte count are printed.
			try {
				obj.decode(new Buffer(data));
			} catch (RuntimeException ex) {
				System.out.println("ObjType: item " + id + " has " + data.length
					+ " bytes and its definition ends early (" + ex + "), taken as empty");
				obj = new ObjType();
				obj.id = id;
			}
		}
		obj.postDecode();
		if (obj.certtemplate != -1) {
			obj.generateCertificate(get(obj.certlink), get(obj.certtemplate));
		}
		if (obj.lentTemplate != -1) {
			obj.generateLent(get(obj.lentLink), get(obj.lentTemplate));
		}
		if (!allowMembers && obj.members) {
			obj.name = LocalizedText.MEMBERS_OBJECT;
			obj.team = 0;
			obj.iops = defaultIops;
			obj.stockMarket = false;
			obj.ops = defaultOps;
		}
		types.put(obj, id);
		return obj;
	}

	@OriginalMember(owner = "client!i", name = "r", descriptor = "(I)V")
	public static void removeSoft() {
		types.removeSoft();
		models.removeSoft();
		objectSpriteCache.removeSoft();
	}

	@OriginalMember(owner = "client!ob", name = "a", descriptor = "(B)V")
	public static void clear() {
		emptyObjectCount = 0;
		types.clear();
		models.clear();
		objectSpriteCache.clear();
	}

	@OriginalMember(owner = "client!pf", name = "c", descriptor = "(II)V")
	public static void clean() {
		types.clean(5);
		models.clean(5);
		objectSpriteCache.clean(5);
	}

	@OriginalMember(owner = "client!al", name = "a", descriptor = "(ZI)V")
	public static void setAllowMembers(@OriginalArg(0) boolean allow) {
		if (allow != allowMembers) {
			allowMembers = allow;
			clear();
		}
	}

	@OriginalMember(owner = "client!rc", name = "a", descriptor = "(Z)V")
	public static void clearModels() {
		models.clear();
	}

	@OriginalMember(owner = "client!wa", name = "e", descriptor = "(B)V")
	public static void clearSprites() {
		objectSpriteCache.clear();
	}

	@OriginalMember(owner = "client!ub", name = "a", descriptor = "(IB)I")
	public static int getFileId(@OriginalArg(0) int id) {
		return id & 0xFF;
	}

	@OriginalMember(owner = "client!bh", name = "a", descriptor = "(IB)I")
	public static int getGroupId(@OriginalArg(0) int id) {
		return id >>> 8;
	}
}
