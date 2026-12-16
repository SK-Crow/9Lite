/*
 * 9Lite tree ids (not RuneLite code).
 *
 * Which scene objects are trees, and which are the stumps a tree becomes when
 * it is chopped down. Taken from 2009scape's own `WoodcuttingNode` enum (server
 * source, read only): every constant is `WoodcuttingNode(full, empty, ...)`, and
 * `WoodcuttingListener` replaces the tree with its empty id for its respawn
 * time (`SceneryBuilder.replace(node, node.transform(emptyId), duration)`).
 *
 * As with mining, the server picks the stump's respawn duration from the tree's
 * own min/max range and the online player count. `tools/gen_resource_respawns.py`
 * copies those ranges for these ids into `resource_respawns.txt`, so
 * `RespawnTimers` can calculate each tree's time.
 */
package net.runelite.client.plugins.woodcutting;

import java.util.Arrays;

/** The ids of trees and of their stumps. */
final class WoodcuttingNodes {
	private static final int[] TREES = {
		1276, 1277, 1278, 1279, 1280, 1281, 1282, 1283, 1284, 1285, 1286, 1289, 1290, 1291,
		1306, 1307, 1308, 1309, 1315, 1316, 1318, 1319, 1330, 1331, 1332, 1365, 1383, 1384,
		2023, 2289, 2409, 2887, 2889, 2890, 2892, 2893, 3033, 3034, 3035, 3036, 3037, 3879,
		3881, 3882, 3883, 4060, 4674, 4818, 4820, 5551, 5552, 5553, 5902, 5903, 5904, 8409,
		8444, 8467, 8488, 8513, 9034, 9036, 10041, 14308, 14309, 15062, 16264, 16265, 21273,
		24168, 28951, 28952, 28953, 30132, 30133, 32294, 37477, 37478, 37479, 37480, 37481,
		37482, 37483, 37652, 37821, 37823
	};

	private static final int[] STUMPS = {
		0, 1341, 1342, 1343, 1345, 1347, 1348, 1349, 1351, 1352, 1353, 1354, 1355, 1356, 1357,
		1358, 1359, 2310, 2894, 2895, 3371, 3880, 3884, 4061, 5554, 7399, 7400, 7401, 7402,
		9035, 9037, 21274, 23054, 24169, 28954, 28955, 28956, 37653, 37822, 37824
	};

	private WoodcuttingNodes() {
	}

	/** A tree that can be chopped. */
	static boolean isTree(int id) {
		return Arrays.binarySearch(TREES, id) >= 0;
	}

	/** The stump a tree leaves behind. */
	static boolean isStump(int id) {
		return Arrays.binarySearch(STUMPS, id) >= 0;
	}
}
