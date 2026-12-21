package rt4;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.File;
import java.io.FileReader;
import java.util.HashMap;

/**
 * 9Lite: XTEA keys for map regions.
 *
 * <p>The server only sends the keys for the regions inside its own 104 x 104 area,
 * which is all a vanilla scene ever reads. An extended scene ({@link GlobalConfig#SCENE_CHUNKS})
 * asks the cache for regions further out, and the 2009scape cache encrypts every
 * region's location file, so those need their keys from somewhere. They are not
 * secret - they ship with the server - and the copy in {@code xteas.json} next to
 * the client config holds them all.</p>
 *
 * <p>Missing file or missing region just means that region's scenery does not
 * load; terrain is unencrypted and still appears.</p>
 */
public final class RegionKeys {
	private static final String FILE = "xteas.json";
	private static final HashMap<Integer, int[]> KEYS = new HashMap<>();
	private static boolean loaded;

	private RegionKeys() {
	}

	public static int[] get(int regionId) {
		load();
		return KEYS.get(regionId);
	}

	private static synchronized void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		File file = resolve();
		if (file == null) {
			// This is not cosmetic: without the keys the cache cannot read any
			// region's location file outside the server's own area, so the extended
			// scene shows terrain and no scenery at all - no houses, walls or trees -
			// and there is no collision data out there either. The shipped AppImage
			// used to run from a data directory with no copy of the file, so this
			// was the normal case in a release build.
			System.out.println("RegionKeys: xteas.json not found next to the client, in the AppImage payload"
				+ " or in client/ - extended scene scenery and collision will be missing");
			return;
		}
		try (FileReader reader = new FileReader(file)) {
			JsonObject root = new Gson().fromJson(reader, JsonObject.class);
			for (JsonElement element : root.getAsJsonArray("xteas")) {
				JsonObject entry = element.getAsJsonObject();
				String[] parts = entry.get("keys").getAsString().split(",");
				int[] keys = new int[4];
				for (int i = 0; i < 4; i++) {
					keys[i] = Integer.parseInt(parts[i].trim());
				}
				KEYS.put(Integer.parseInt(entry.get("regionId").getAsString()), keys);
			}
			System.out.println("RegionKeys: loaded " + KEYS.size() + " region keys from " + file.getPath());
		} catch (Exception ex) {
			System.out.println("RegionKeys: " + file.getPath() + " is not readable, extended scene scenery will be missing: " + ex);
		}
	}

	/**
	 * 9Lite: wherever the client was started from. In order: the data directory the
	 * launcher runs in (which is where a release build keeps its copy), the AppImage
	 * payload via {@code NINE_LITE_HOME}, and the source tree, so a run straight from
	 * {@code client/} or from the repository root finds one too.
	 */
	private static File resolve() {
		String home = System.getProperty("9lite.home");
		if (home == null || home.isEmpty()) {
			home = System.getenv("NINE_LITE_HOME");
		}
		String[] candidates = home == null || home.isEmpty()
			? new String[]{FILE, "client/" + FILE, "../client/" + FILE}
			: new String[]{FILE, home + "/" + FILE, "client/" + FILE, "../client/" + FILE};
		for (String candidate : candidates) {
			File file = new File(candidate);
			if (file.isFile()) {
				return file;
			}
		}
		return null;
	}
}
