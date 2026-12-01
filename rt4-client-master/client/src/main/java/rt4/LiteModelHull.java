/*
 * 9Lite model hulls (not RuneLite code).
 *
 * RuneLite outlines a highlighted actor by asking its injected client for the
 * model's convex hull in screen space. This client has no such call, but it does
 * keep every model's vertices (`vertexX`/`vertexY`/`vertexZ`) and the transform
 * that turns them into screen coordinates is visible in `SoftwareModel.render`
 * and in the picking block that projects the model's eight bounding-box corners.
 * This class repeats that transform over all the vertices and returns the convex
 * hull of the results, which is what an outline needs.
 *
 * Screen points come back in canvas pixels, the same space the client's own
 * overlay hook draws in.
 */
package rt4;

import org.openrs2.deob.annotation.OriginalArg;
import org.openrs2.deob.annotation.OriginalClass;
import org.openrs2.deob.annotation.OriginalMember;

@OriginalClass("client!ak+lite")
public final class LiteModelHull {

	@OriginalMember(owner = "client!ak+lite", name = "project", descriptor = "(Lclient!ak;IIIIIIII)[I")
	public static int[] project(@OriginalArg(0) Model model, @OriginalArg(1) int orientation,
		@OriginalArg(2) int sceneX, @OriginalArg(3) int sceneZ, @OriginalArg(4) int sceneY,
		@OriginalArg(5) int sinPitch, @OriginalArg(6) int cosPitch,
		@OriginalArg(7) int sinYaw, @OriginalArg(8) int cosYaw) {
		final int[] vx;
		final int[] vy;
		final int[] vz;
		if (model instanceof SoftwareModel) {
			SoftwareModel software = (SoftwareModel) model;
			vx = software.vertexX;
			vy = software.vertexY;
			vz = software.vertexZ;
		} else if (model instanceof GlModel) {
			GlModel gl = (GlModel) model;
			vx = gl.vertexX;
			vy = gl.vertexY;
			vz = gl.vertexZ;
		} else {
			return null;
		}
		if (vx == null || vy == null || vz == null) {
			return null;
		}

		final int count = Math.min(vx.length, Math.min(vy.length, vz.length));
		if (count < 3) {
			return null;
		}

		int yawSin = 0;
		int yawCos = 0;
		if (orientation != 0) {
			yawSin = MathUtils.sin[orientation & 0x7FF];
			yawCos = MathUtils.cos[orientation & 0x7FF];
		}

		final int[] xs = new int[count];
		final int[] ys = new int[count];
		int points = 0;
		for (int i = 0; i < count; i++) {
			// The model's own space, exactly as the picking block converts it:
			// X stays X, the model's Y runs into the scene's Z, and its Z is height.
			int bx = vx[i];
			int by = vy[i];
			int bz = vz[i];

			if (orientation != 0) {
				int t = bz * yawSin + bx * yawCos >> 16;
				bz = bz * yawCos - bx * yawSin >> 16;
				bx = t;
			}

			bx += sceneX;
			by += sceneZ;
			bz += sceneY;

			int t = bz * sinYaw + bx * cosYaw >> 16;
			bz = bz * cosYaw - bx * sinYaw >> 16;
			bx = t;

			t = by * cosPitch - bz * sinPitch >> 16;
			bz = by * sinPitch + bz * cosPitch >> 16;

			// The client's own near plane: `SoftwareModel.render` culls a whole model
			// below 50, and a vertex just past that projects to a point thousands of
			// pixels away, which turns a close model's hull into a screen-sized
			// polygon. Dropping those keeps the outline on the model.
			if (bz <= 50) {
				continue;
			}

			xs[points] = (bx << 9) / bz + Rasteriser.centerX;
			ys[points] = (t << 9) / bz + Rasteriser.centerY;
			points++;
		}

		if (points < 3) {
			return null;
		}

		return convexHull(xs, ys, points);
	}

	/**
	 * Andrew's monotone chain over the projected vertices. Returns the hull as
	 * x,y pairs, or null when every point is on one line (nothing to outline).
	 */
	@OriginalMember(owner = "client!ak+lite", name = "convexHull", descriptor = "([IIII)[I")
	private static int[] convexHull(int[] xs, int[] ys, int count) {
		final Integer[] order = new Integer[count];
		for (int i = 0; i < count; i++) {
			order[i] = i;
		}
		java.util.Arrays.sort(order, (a, b) -> xs[a] != xs[b] ? Integer.compare(xs[a], xs[b]) : Integer.compare(ys[a], ys[b]));

		final int[] hull = new int[count + 1];
		int size = 0;
		for (int pass = 0; pass < 2; pass++) {
			final int start = size;
			for (int k = 0; k < count; k++) {
				final int index = pass == 0 ? order[k] : order[count - 1 - k];
				final int px = xs[index];
				final int py = ys[index];
				while (size >= start + 2 && cross(xs[hull[size - 2]], ys[hull[size - 2]],
					xs[hull[size - 1]], ys[hull[size - 1]], px, py) <= 0) {
					size--;
				}
				hull[size++] = index;
			}
			size--;
		}

		if (size < 3) {
			return null;
		}

		final int[] result = new int[size * 2];
		for (int i = 0; i < size; i++) {
			result[i * 2] = xs[hull[i]];
			result[i * 2 + 1] = ys[hull[i]];
		}
		return result;
	}

	@OriginalMember(owner = "client!ak+lite", name = "cross", descriptor = "(IIIIII)J")
	private static long cross(@OriginalArg(0) int ax, @OriginalArg(1) int ay, @OriginalArg(2) int bx,
		@OriginalArg(3) int by, @OriginalArg(4) int cx, @OriginalArg(5) int cy) {
		return (long) (bx - ax) * (cy - ay) - (long) (by - ay) * (cx - ax);
	}
}
