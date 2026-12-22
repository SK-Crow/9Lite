package com.lite2009.android;

import android.app.Activity;
import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import android.os.Bundle;
import android.util.Log;
import android.view.WindowManager;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * 2009Lite HD spike (docs/ANDROID_HD_PLAN.md, step 1): a small OpenGL ES 3.0
 * scene that proves a GLES context, GLSL ES shaders, a texture, lights and fog
 * work on this device. It does not use the game cache and does not touch the SD
 * renderer; HD is still not part of the game build.
 *
 * Launch with: adb shell am start -n com.lite2009.android/.GlesProbeActivity
 * and read the "GlesProbe" lines in logcat.
 */
public final class GlesProbeActivity extends Activity {
	private static final String TAG = "GlesProbe";
	private GLSurfaceView surface;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		surface = new GLSurfaceView(this);
		surface.setEGLContextClientVersion(3);
		surface.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
		surface.setRenderer(new ProbeRenderer());
		surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
		setContentView(surface);
	}

	@Override
	protected void onResume() {
		super.onResume();
		surface.onResume();
	}

	@Override
	protected void onPause() {
		super.onPause();
		surface.onPause();
	}

	private static final class ProbeRenderer implements GLSurfaceView.Renderer {
		// 6 faces x 4 corners: x, y, z, nx, ny, nz, u, v
		private static final float H = 0.8f;
		private static final float[] VERTICES = {
				// +Z
				-H, -H, H, 0, 0, 1, 0, 1,
				H, -H, H, 0, 0, 1, 1, 1,
				H, H, H, 0, 0, 1, 1, 0,
				-H, H, H, 0, 0, 1, 0, 0,
				// -Z
				H, -H, -H, 0, 0, -1, 0, 1,
				-H, -H, -H, 0, 0, -1, 1, 1,
				-H, H, -H, 0, 0, -1, 1, 0,
				H, H, -H, 0, 0, -1, 0, 0,
				// +X
				H, -H, H, 1, 0, 0, 0, 1,
				H, -H, -H, 1, 0, 0, 1, 1,
				H, H, -H, 1, 0, 0, 1, 0,
				H, H, H, 1, 0, 0, 0, 0,
				// -X
				-H, -H, -H, -1, 0, 0, 0, 1,
				-H, -H, H, -1, 0, 0, 1, 1,
				-H, H, H, -1, 0, 0, 1, 0,
				-H, H, -H, -1, 0, 0, 0, 0,
				// +Y
				-H, H, H, 0, 1, 0, 0, 1,
				H, H, H, 0, 1, 0, 1, 1,
				H, H, -H, 0, 1, 0, 1, 0,
				-H, H, -H, 0, 1, 0, 0, 0,
				// -Y
				-H, -H, -H, 0, -1, 0, 0, 1,
				H, -H, -H, 0, -1, 0, 1, 1,
				H, -H, H, 0, -1, 0, 1, 0,
				-H, -H, H, 0, -1, 0, 0, 0,
		};
		private static final short[] INDICES = {
				0, 1, 2, 0, 2, 3, 4, 5, 6, 4, 6, 7, 8, 9, 10, 8, 10, 11,
				12, 13, 14, 12, 14, 15, 16, 17, 18, 16, 18, 19, 20, 21, 22, 20, 22, 23,
		};
		private static final String VERTEX_SHADER =
				"#version 300 es\n"
						+ "uniform mat4 uMvp;\n"
						+ "uniform mat4 uModel;\n"
						+ "layout(location = 0) in vec3 aPos;\n"
						+ "layout(location = 1) in vec3 aNormal;\n"
						+ "layout(location = 2) in vec2 aUv;\n"
						+ "out vec3 vNormal;\n"
						+ "out vec2 vUv;\n"
						+ "out vec3 vWorld;\n"
						+ "void main() {\n"
						+ "  vec4 world = uModel * vec4(aPos, 1.0);\n"
						+ "  vWorld = world.xyz;\n"
						+ "  vNormal = mat3(uModel) * aNormal;\n"
						+ "  vUv = aUv;\n"
						+ "  gl_Position = uMvp * world;\n"
						+ "}\n";
		private static final String FRAGMENT_SHADER =
				"#version 300 es\n"
						+ "precision mediump float;\n"
						+ "uniform sampler2D uTex;\n"
						+ "uniform vec3 uLightDir;\n"
						+ "in vec3 vNormal;\n"
						+ "in vec2 vUv;\n"
						+ "in vec3 vWorld;\n"
						+ "out vec4 fragColor;\n"
						+ "void main() {\n"
						+ "  vec3 n = normalize(vNormal);\n"
						+ "  float diffuse = max(dot(n, normalize(uLightDir)), 0.0);\n"
						+ "  vec3 texel = texture(uTex, vUv).rgb;\n"
						+ "  vec3 lit = texel * (0.35 + 0.85 * diffuse);\n"
						+ "  float fog = clamp((length(vWorld.xz) - 2.0) / 3.0, 0.0, 1.0);\n"
						+ "  fragColor = vec4(mix(lit, vec3(0.20, 0.25, 0.35), fog), 1.0);\n"
						+ "}\n";

		private int program;
		private int texture;
		private int vbo;
		private int ibo;
		private int uMvp;
		private int uModel;
		private int uLightDir;
		private int uTex;
		private float angle;
		private boolean loggedFirstFrame;
		private boolean loggedSize;

		@Override
		public void onSurfaceCreated(GL10 unused, EGLConfig config) {
			Log.i(TAG, "GL_VERSION=" + GLES20.glGetString(GLES20.GL_VERSION));
			Log.i(TAG, "GL_RENDERER=" + GLES20.glGetString(GLES20.GL_RENDERER));
			Log.i(TAG, "GL_VENDOR=" + GLES20.glGetString(GLES20.GL_VENDOR));
			Log.i(TAG, "GLSL_VERSION=" + GLES30.glGetString(GLES30.GL_SHADING_LANGUAGE_VERSION));
			String extensions = GLES20.glGetString(GLES20.GL_EXTENSIONS);
			boolean anisotropic = extensions != null && extensions.contains("GL_EXT_texture_filter_anisotropic");
			int[] maxTexture = new int[1];
			GLES30.glGetIntegerv(GLES30.GL_MAX_TEXTURE_SIZE, maxTexture, 0);
			int[] maxSamples = new int[1];
			GLES30.glGetIntegerv(GLES30.GL_MAX_SAMPLES, maxSamples, 0);
			Log.i(TAG, "MAX_TEXTURE_SIZE=" + maxTexture[0] + " MAX_SAMPLES=" + maxSamples[0]
					+ " ANISOTROPY_EXT=" + anisotropic);
			Log.i(TAG, "GLES_ERROR_AFTER_INFO=" + GLES30.glGetError());

			program = link(VERTEX_SHADER, FRAGMENT_SHADER);
			uMvp = GLES30.glGetUniformLocation(program, "uMvp");
			uModel = GLES30.glGetUniformLocation(program, "uModel");
			uLightDir = GLES30.glGetUniformLocation(program, "uLightDir");
			uTex = GLES30.glGetUniformLocation(program, "uTex");
			Log.i(TAG, "program=" + program + " uniforms=" + uMvp + "," + uModel + "," + uLightDir + "," + uTex);

			texture = createTexture();
			Log.i(TAG, "texture=" + texture);

			FloatBuffer vertexBuffer = ByteBuffer.allocateDirect(VERTICES.length * 4)
					.order(ByteOrder.nativeOrder()).asFloatBuffer();
			vertexBuffer.put(VERTICES).position(0);
			ShortBuffer indexBuffer = ByteBuffer.allocateDirect(INDICES.length * 2)
					.order(ByteOrder.nativeOrder()).asShortBuffer();
			indexBuffer.put(INDICES).position(0);
			int[] buffers = new int[2];
			GLES30.glGenBuffers(2, buffers, 0);
			vbo = buffers[0];
			ibo = buffers[1];
			GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo);
			GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, VERTICES.length * 4, vertexBuffer, GLES30.GL_STATIC_DRAW);
			GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo);
			GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, INDICES.length * 2, indexBuffer, GLES30.GL_STATIC_DRAW);
			int stride = 8 * 4;
			GLES30.glEnableVertexAttribArray(0);
			GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0);
			GLES30.glEnableVertexAttribArray(1);
			GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4);
			GLES30.glEnableVertexAttribArray(2);
			GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4);
			Log.i(TAG, "GLES_ERROR_AFTER_SETUP=" + GLES30.glGetError());
		}

		@Override
		public void onSurfaceChanged(GL10 unused, int width, int height) {
			surfaceWidth = width;
			surfaceHeight = height;
			GLES30.glViewport(0, 0, width, height);
			if (!loggedSize) {
				loggedSize = true;
				Log.i(TAG, "surface=" + width + "x" + height);
			}
		}

		@Override
		public void onDrawFrame(GL10 unused) {
			angle = (angle + 0.6f) % 360f;
			GLES30.glViewport(0, 0, getWidth(), getHeight());
			GLES30.glClearColor(0.10f, 0.16f, 0.26f, 1f);
			GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT | GLES30.GL_DEPTH_BUFFER_BIT);
			GLES30.glEnable(GLES30.GL_DEPTH_TEST);

			float aspect = getHeight() <= 0 ? 1f : (float) getWidth() / getHeight();
			float[] model = new float[16];
			float[] view = new float[16];
			float[] proj = new float[16];
			float[] mvp = new float[16];
			float[] mvpModel = new float[16];
			Matrix.setIdentityM(model, 0);
			Matrix.rotateM(model, 0, angle, 0.45f, 1f, 0.2f);
			Matrix.setLookAtM(view, 0, 0f, 0.4f, 4.2f, 0f, 0f, 0f, 0f, 1f, 0f);
			Matrix.perspectiveM(proj, 0, 45f, aspect, 0.1f, 50f);
			Matrix.multiplyMM(mvp, 0, proj, 0, view, 0);
			Matrix.multiplyMM(mvpModel, 0, mvp, 0, model, 0);

			GLES30.glUseProgram(program);
			GLES30.glUniformMatrix4fv(uMvp, 1, false, mvpModel, 0);
			GLES30.glUniformMatrix4fv(uModel, 1, false, model, 0);
			GLES30.glUniform3f(uLightDir, 0.5f, 1.0f, 0.8f);
			GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
			GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture);
			GLES30.glUniform1i(uTex, 0);
			GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo);
			GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, ibo);
			int stride = 8 * 4;
			GLES30.glEnableVertexAttribArray(0);
			GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0);
			GLES30.glEnableVertexAttribArray(1);
			GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4);
			GLES30.glEnableVertexAttribArray(2);
			GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4);
			GLES30.glDrawElements(GLES30.GL_TRIANGLES, INDICES.length, GLES30.GL_UNSIGNED_SHORT, 0);

			if (!loggedFirstFrame) {
				loggedFirstFrame = true;
				Log.i(TAG, "FIRST_FRAME_GL_ERROR=" + GLES30.glGetError());
			}
		}

		private int getWidth() {
			return surfaceWidth;
		}

		private int getHeight() {
			return surfaceHeight;
		}

		private int surfaceWidth;
		private int surfaceHeight;

		private static int link(String vertexSource, String fragmentSource) {
			int vs = GLES30.glCreateShader(GLES30.GL_VERTEX_SHADER);
			GLES30.glShaderSource(vs, vertexSource);
			GLES30.glCompileShader(vs);
			int[] ok = new int[1];
			GLES30.glGetShaderiv(vs, GLES30.GL_COMPILE_STATUS, ok, 0);
			Log.i(TAG, "vertex shader compile=" + ok[0] + " " + GLES30.glGetShaderInfoLog(vs));
			int fs = GLES30.glCreateShader(GLES30.GL_FRAGMENT_SHADER);
			GLES30.glShaderSource(fs, fragmentSource);
			GLES30.glCompileShader(fs);
			GLES30.glGetShaderiv(fs, GLES30.GL_COMPILE_STATUS, ok, 0);
			Log.i(TAG, "fragment shader compile=" + ok[0] + " " + GLES30.glGetShaderInfoLog(fs));
			int program = GLES30.glCreateProgram();
			GLES30.glAttachShader(program, vs);
			GLES30.glAttachShader(program, fs);
			GLES30.glLinkProgram(program);
			GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, ok, 0);
			Log.i(TAG, "program link=" + ok[0] + " " + GLES30.glGetProgramInfoLog(program));
			GLES30.glDeleteShader(vs);
			GLES30.glDeleteShader(fs);
			return program;
		}

		private static int createTexture() {
			final int size = 64;
			ByteBuffer pixels = ByteBuffer.allocateDirect(size * size * 4);
			for (int y = 0; y < size; y++) {
				int row = y / 16;
				for (int x = 0; x < size; x++) {
					int bx = (x + (row % 2) * 8) % 16;
					int by = y % 16;
					boolean mortar = bx < 2 || by < 2;
					int v = mortar ? 70 : 120 + ((x * 7 + y * 13) % 30);
					pixels.put((byte) (v + 20));
					pixels.put((byte) (v + 10));
					pixels.put((byte) v);
					pixels.put((byte) 255);
				}
			}
			pixels.position(0);
			int[] tex = new int[1];
			GLES30.glGenTextures(1, tex, 0);
			GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex[0]);
			GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, size, size, 0,
					GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, pixels);
			GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT);
			GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT);
			return tex[0];
		}
	}
}
