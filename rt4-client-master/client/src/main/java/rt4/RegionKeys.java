package rt4;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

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
		try (FileReader reader = new FileReader("xteas.json")) {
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
			System.out.println("RegionKeys: loaded " + KEYS.size() + " region keys");
		} catch (Exception ex) {
			System.out.println("RegionKeys: xteas.json not readable, extended scene scenery will be missing: " + ex);
		}
	}
}
