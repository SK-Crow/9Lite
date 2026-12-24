/*
 * ninegl: EGL pbuffer context + GL4ES initialisation for the 9Lite Android HD renderer.
 *
 * The client renders with desktop OpenGL 2.1 calls into GL4ES, which translates
 * them to GLES 2.0 on a private EGL pbuffer. The frame is read back with
 * glReadPixels (through GL4ES) and handed to Java as flipped ARGB pixels.
 */
#include <jni.h>
#include <android/log.h>
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#define GL_GLEXT_PROTOTYPES 1
#include <GL/gl.h>
#include <GL/glext.h>

extern void initialize_gl4es(void);
extern void set_getmainfbsize(void (*new_getMainFBSize)(int *width, int *height));

#define TAG "ninegl"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static EGLDisplay g_display = EGL_NO_DISPLAY;
static EGLContext g_context = EGL_NO_CONTEXT;
static EGLSurface g_surface = EGL_NO_SURFACE;
static EGLConfig g_config = NULL;
static int g_width = 0;
static int g_height = 0;
static int g_gl4es_inited = 0;

static void getMainFBSize(int *width, int *height) {
    *width = g_width;
    *height = g_height;
}

static int chooseConfig(void) {
    const EGLint attribs24[] = {
        EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT,
        EGL_RED_SIZE, 8,
        EGL_GREEN_SIZE, 8,
        EGL_BLUE_SIZE, 8,
        EGL_ALPHA_SIZE, 8,
        EGL_DEPTH_SIZE, 24,
        EGL_STENCIL_SIZE, 8,
        EGL_NONE
    };
    const EGLint attribs16[] = {
        EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT,
        EGL_RED_SIZE, 8,
        EGL_GREEN_SIZE, 8,
        EGL_BLUE_SIZE, 8,
        EGL_ALPHA_SIZE, 8,
        EGL_DEPTH_SIZE, 16,
        EGL_NONE
    };
    const EGLint attribsMin[] = {
        EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT,
        EGL_NONE
    };
    EGLint num = 0;
    if (eglChooseConfig(g_display, attribs24, &g_config, 1, &num) && num > 0) {
        return 0;
    }
    if (eglChooseConfig(g_display, attribs16, &g_config, 1, &num) && num > 0) {
        return 0;
    }
    if (eglChooseConfig(g_display, attribsMin, &g_config, 1, &num) && num > 0) {
        return 0;
    }
    return -1;
}

static int createSurface(int width, int height) {
    const EGLint attribs[] = {
        EGL_WIDTH, width,
        EGL_HEIGHT, height,
        EGL_NONE
    };
    g_surface = eglCreatePbufferSurface(g_display, g_config, attribs);
    if (g_surface == EGL_NO_SURFACE) {
        LOGE("eglCreatePbufferSurface failed: 0x%x", eglGetError());
        return -1;
    }
    return 0;
}

JNIEXPORT jint JNICALL Java_rt4_AndroidGLNative_init(JNIEnv *env, jclass cls, jint width, jint height, jint samples) {
    (void) env;
    (void) cls;
    (void) samples;
    if (width < 1) width = 1;
    if (height < 1) height = 1;

    if (g_display == EGL_NO_DISPLAY) {
        setenv("LIBGL_ES", "2", 0);
        setenv("LIBGL_NOBANNER", "1", 0);
        g_display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
        if (g_display == EGL_NO_DISPLAY) {
            LOGE("eglGetDisplay failed");
            return -1;
        }
        EGLint major = 0, minor = 0;
        if (!eglInitialize(g_display, &major, &minor)) {
            LOGE("eglInitialize failed: 0x%x", eglGetError());
            g_display = EGL_NO_DISPLAY;
            return -2;
        }
        LOGI("EGL %d.%d", major, minor);
        if (chooseConfig() != 0) {
            LOGE("no suitable EGL config");
            return -3;
        }
        const EGLint ctxAttribs[] = { EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE };
        g_context = eglCreateContext(g_display, g_config, EGL_NO_CONTEXT, ctxAttribs);
        if (g_context == EGL_NO_CONTEXT) {
            LOGE("eglCreateContext failed: 0x%x", eglGetError());
            return -4;
        }
    }

    if (g_surface == EGL_NO_SURFACE || width != g_width || height != g_height) {
        if (g_surface != EGL_NO_SURFACE) {
            eglMakeCurrent(g_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
            eglDestroySurface(g_display, g_surface);
            g_surface = EGL_NO_SURFACE;
        }
        if (createSurface(width, height) != 0) {
            return -5;
        }
        g_width = width;
        g_height = height;
    }

    if (!eglMakeCurrent(g_display, g_surface, g_surface, g_context)) {
        LOGE("eglMakeCurrent failed: 0x%x", eglGetError());
        return -6;
    }

    if (!g_gl4es_inited) {
        set_getmainfbsize(getMainFBSize);
        initialize_gl4es();
        g_gl4es_inited = 1;
        // GL4ES probes the GPU with its own EGL context/surface and leaves
        // EGL_NO_CONTEXT current; bind our pbuffer context again.
        eglMakeCurrent(g_display, g_surface, g_surface, g_context);
        LOGI("GL4ES initialized (%dx%d)", width, height);
    }
    return 0;
}

JNIEXPORT void JNICALL Java_rt4_AndroidGLNative_resize(JNIEnv *env, jclass cls, jint width, jint height) {
    (void) env;
    (void) cls;
    if (g_surface == EGL_NO_SURFACE) {
        return;
    }
    if (width < 1) width = 1;
    if (height < 1) height = 1;
    if (width == g_width && height == g_height) {
        return;
    }
    eglMakeCurrent(g_display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    eglDestroySurface(g_display, g_surface);
    g_surface = EGL_NO_SURFACE;
    if (createSurface(width, height) != 0) {
        return;
    }
    g_width = width;
    g_height = height;
    eglMakeCurrent(g_display, g_surface, g_surface, g_context);
}

JNIEXPORT void JNICALL Java_rt4_AndroidGLNative_release(JNIEnv *env, jclass cls) {
    (void) env;
    (void) cls;
}

JNIEXPORT jlong JNICALL Java_rt4_AndroidGLNative_bufferAddress(JNIEnv *env, jclass cls, jobject buffer) {
    (void) cls;
    if (buffer == NULL) {
        return 0;
    }
    return (jlong) (intptr_t) (*env)->GetDirectBufferAddress(env, buffer);
}

JNIEXPORT jstring JNICALL Java_rt4_AndroidGLNative_extensions(JNIEnv *env, jclass cls) {
    (void) cls;
    const GLubyte *ext = glGetString(GL_EXTENSIONS);
    if (ext == NULL) {
        return NULL;
    }
    return (*env)->NewStringUTF(env, (const char *) ext);
}

JNIEXPORT jint JNICALL Java_rt4_AndroidGLNative_readPixelsARGB(JNIEnv *env, jclass cls, jint width, jint height, jintArray out) {
    (void) cls;
    if (g_surface == EGL_NO_SURFACE || width < 1 || height < 1) {
        return -1;
    }
    int count = (int) width * (int) height;
    if ((*env)->GetArrayLength(env, out) < count) {
        return -2;
    }
    if (eglGetCurrentContext() != g_context) {
        eglMakeCurrent(g_display, g_surface, g_surface, g_context);
    }
    unsigned char *buf = (unsigned char *) malloc((size_t) count * 4);
    if (buf == NULL) {
        return -3;
    }
    glPixelStorei(GL_PACK_ALIGNMENT, 1);
    glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, buf);

    jint *dst = (jint *) (*env)->GetPrimitiveArrayCritical(env, out, NULL);
    if (dst == NULL) {
        free(buf);
        return -4;
    }
    for (int y = 0; y < height; y++) {
        const unsigned char *src = buf + (size_t) (height - 1 - y) * (size_t) width * 4;
        jint *row = dst + (size_t) y * (size_t) width;
        for (int x = 0; x < width; x++) {
            row[x] = (jint) (0xFF000000u | ((unsigned int) src[0] << 16)
                    | ((unsigned int) src[1] << 8) | (unsigned int) src[2]);
            src += 4;
        }
    }
    (*env)->ReleasePrimitiveArrayCritical(env, out, dst, 0);
    free(buf);
    return 0;
}
