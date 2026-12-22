package rt4;

/**
 * 9Lite Android: a flat, read-only copy of a software ({@link SoftwareModel})
 * mesh for the GLES mesh probe (docs/ANDROID_HD_PLAN.md). Every kept triangle
 * adds three corners with position, face normal and palette colour. No GL or
 * AWT types, so both the desktop and the Android core compile it.
 */
public final class ModelMeshExport {
	public final int sourceTriangles;
	public final int triangleCount;
	public final int texturedTriangles;
	public final int cornerCount;
	/** 3 floats per corner: x, y (up), z in raw model units. */
	public final float[] positions;
	/** 3 floats per corner: r, g, b in 0..1 from the game palette. */
	public final float[] colors;
	/** 3 floats per corner: face normal. */
	public final float[] normals;
	/** Texture id per kept triangle, or -1 when the triangle is not textured. */
	public final short[] textureIds;
	/** 2 floats per corner: HD-style UVs (barycentric coords of the texture anchor triangle). */
	public final float[] uvs;
	public final float minX, minY, minZ, maxX, maxY, maxZ;

	private ModelMeshExport(int sourceTriangles, int triangleCount, int texturedTriangles, int cornerCount,
			float[] positions, float[] colors, float[] normals, short[] textureIds, float[] uvs,
			float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
		this.textureIds = textureIds;
		this.uvs = uvs;
		this.sourceTriangles = sourceTriangles;
		this.triangleCount = triangleCount;
		this.texturedTriangles = texturedTriangles;
		this.cornerCount = cornerCount;
		this.positions = positions;
		this.colors = colors;
		this.normals = normals;
		this.minX = minX;
		this.minY = minY;
		this.minZ = minZ;
		this.maxX = maxX;
		this.maxY = maxY;
		this.maxZ = maxZ;
	}

	/**
	 * Copies the opaque, non-degenerate triangles of {@code model}. Returns null
	 * when the model has no usable triangles.
	 */
	public static ModelMeshExport from(SoftwareModel model) {
		if (model == null || model.vertexCount <= 0) {
			return null;
		}
		int triCount = model.getTriangleCount();
		int[] triA = model.getTriangleVertexA();
		int[] triB = model.getTriangleVertexB();
		int[] triC = model.getTriangleVertexC();
		int[] faceA = model.getFaceColorA();
		int[] faceB = model.getFaceColorB();
		int[] info = model.getTriangleInfo();
		byte[] alpha = model.getTriangleAlpha();
		short[] textures = model.getTriangleTextures();
		if (triCount <= 0 || triA == null || triB == null || triC == null || faceA == null
				|| model.vertexX == null || model.vertexY == null || model.vertexZ == null) {
			return null;
		}
		int vc = model.vertexCount;
		float[] positions = new float[triCount * 9];
		float[] colors = new float[triCount * 9];
		float[] normals = new float[triCount * 9];
		float[] uvs = new float[triCount * 6];
		short[] texIds = new short[triCount];
		byte[] texIndex = model.getTriangleTextureIndex();
		int[] facesP = model.getTextureFacesP();
		int[] facesM = model.getTextureFacesM();
		int[] facesN = model.getTextureFacesN();
		int kept = 0;
		int textured = 0;
		float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, minZ = Float.MAX_VALUE;
		float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

		for (int i = 0; i < triCount; i++) {
			int a = triA[i];
			int b = triB[i];
			int c = triC[i];
			if (a < 0 || b < 0 || c < 0 || a >= vc || b >= vc || c >= vc || a == b || b == c || a == c) {
				continue;
			}
			if (alpha != null && (alpha[i] & 0xFF) == 0) {
				continue;
			}
			float ax = model.vertexX[a], ay = model.vertexY[a], az = model.vertexZ[a];
			float bx = model.vertexX[b], by = model.vertexY[b], bz = model.vertexZ[b];
			float cx = model.vertexX[c], cy = model.vertexY[c], cz = model.vertexZ[c];
			float ux = bx - ax, uy = by - ay, uz = bz - az;
			float vx = cx - ax, vy = cy - ay, vz = cz - az;
			float nx = uy * vz - uz * vy;
			float ny = uz * vx - ux * vz;
			float nz = ux * vy - uy * vx;
			float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
			if (len < 1e-5f) {
				continue;
			}
			nx /= len;
			ny /= len;
			nz /= len;

			int base = kept * 9;
			positions[base] = ax; positions[base + 1] = ay; positions[base + 2] = az;
			positions[base + 3] = bx; positions[base + 4] = by; positions[base + 5] = bz;
			positions[base + 6] = cx; positions[base + 7] = cy; positions[base + 8] = cz;

			for (int k = 0; k < 3; k++) {
				normals[base + k * 3] = nx;
				normals[base + k * 3 + 1] = ny;
				normals[base + k * 3 + 2] = nz;
			}
			putColor(colors, base, Rasteriser.palette[faceA[i] & 0xFFFF]);
			if (info != null && info[i] != -1) {
				putColor(colors, base + 3, faceB == null ? Rasteriser.palette[faceA[i] & 0xFFFF] : Rasteriser.palette[faceB[i] & 0xFFFF]);
				putColor(colors, base + 6, Rasteriser.palette[info[i] & 0xFFFF]);
			} else {
				putColor(colors, base + 3, Rasteriser.palette[faceA[i] & 0xFFFF]);
				putColor(colors, base + 6, Rasteriser.palette[faceA[i] & 0xFFFF]);
			}
			texIds[kept] = textures == null ? -1 : textures[i];
			if (texIds[kept] != -1) {
				textured++;
				int tA = a, tB = b, tC = c;
				if (texIndex != null && texIndex[i] != -1 && facesP != null && facesM != null && facesN != null) {
					int ti = texIndex[i] & 0xFF;
					if (ti < facesP.length && ti < facesM.length && ti < facesN.length
							&& facesP[ti] >= 0 && facesP[ti] < vc && facesM[ti] >= 0 && facesM[ti] < vc
							&& facesN[ti] >= 0 && facesN[ti] < vc) {
						tA = facesP[ti];
						tB = facesM[ti];
						tC = facesN[ti];
					}
				}
				putAnchorUvs(uvs, kept * 6, model, a, b, c, tA, tB, tC);
			}

			minX = Math.min(minX, Math.min(ax, Math.min(bx, cx)));
			minY = Math.min(minY, Math.min(ay, Math.min(by, cy)));
			minZ = Math.min(minZ, Math.min(az, Math.min(bz, cz)));
			maxX = Math.max(maxX, Math.max(ax, Math.max(bx, cx)));
			maxY = Math.max(maxY, Math.max(ay, Math.max(by, cy)));
			maxZ = Math.max(maxZ, Math.max(az, Math.max(bz, cz)));
			kept++;
		}
		if (kept == 0) {
			return null;
		}
				return new ModelMeshExport(triCount, kept, textured, kept * 3, positions, colors, normals, texIds, uvs, minX, minY, minZ, maxX, maxY, maxZ);
	}

	/**
	 * 9Lite Android: same type-0 model UV math as {@link GlModel}: project each
	 * triangle corner onto the texture anchor triangle plane (P, M, N) and store
	 * the coordinates along P->M (u) and P->N (v).
	 */
	private static void putAnchorUvs(float[] uvs, int out, SoftwareModel model, int a, int b, int c,
			int tA, int tB, int tC) {
		float px = model.vertexX[tA], py = model.vertexY[tA], pz = model.vertexZ[tA];
		float eAx = model.vertexX[tB] - px, eAy = model.vertexY[tB] - py, eAz = model.vertexZ[tB] - pz;
		float eBx = model.vertexX[tC] - px, eBy = model.vertexY[tC] - py, eBz = model.vertexZ[tC] - pz;
		float cx = eAy * eBz - eAz * eBy;
		float cy = eAz * eBx - eAx * eBz;
		float cz = eAx * eBy - eAy * eBx;
		float r1x = eBy * cz - eBz * cy;
		float r1y = eBz * cx - eBx * cz;
		float r1z = eBx * cy - eBy * cx;
		float det1 = r1x * eAx + r1y * eAy + r1z * eAz;
		float r2x = eAy * cz - eAz * cy;
		float r2y = eAz * cx - eAx * cz;
		float r2z = eAx * cy - eAy * cx;
		float det2 = r2x * eBx + r2y * eBy + r2z * eBz;
		if (Math.abs(det1) < 1e-6f || Math.abs(det2) < 1e-6f) {
			return;
		}
		float inv1 = 1f / det1;
		float inv2 = 1f / det2;
		int[] corners = {a, b, c};
		for (int k = 0; k < 3; k++) {
			int v = corners[k];
			float dx = model.vertexX[v] - px, dy = model.vertexY[v] - py, dz = model.vertexZ[v] - pz;
			uvs[out + k * 2] = (r1x * dx + r1y * dy + r1z * dz) * inv1;
			uvs[out + k * 2 + 1] = (r2x * dx + r2y * dy + r2z * dz) * inv2;
		}
	}

	private static void putColor(float[] out, int offset, int rgb) {
		out[offset] = ((rgb >> 16) & 0xFF) / 255f;
		out[offset + 1] = ((rgb >> 8) & 0xFF) / 255f;
		out[offset + 2] = (rgb & 0xFF) / 255f;
	}
}
