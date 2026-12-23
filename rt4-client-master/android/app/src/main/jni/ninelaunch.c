/*
 * Native launcher for the embedded OpenJDK 17 JVM (9Lite Android client).
 *
 * Calls OpenJDK's JLI_Launch from libjli.so on a dedicated pthread, so the Android UI
 * thread is free to draw frames and collect input. JLI_Launch parses the normal java
 * arguments (passed from Java) and starts the VM.
 */
#include <jni.h>
#include <android/log.h>
#include <dirent.h>
#include <dlfcn.h>
#include <errno.h>
#include <fcntl.h>
#include <pthread.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>

#define TAG "9LiteLaunch"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

typedef jint JLI_Launch_func(int argc, char **argv, int jargc, const char **jargv,
    int appclassc, const char **appclassv,
    const char *fullversion, const char *dotversion,
    const char *pname, const char *lname,
    jboolean javaargs, jboolean cpwildcard, jboolean javaw, jint ergo);

static char **g_argv;
static int g_argc;
static char *g_jli_path;

static char *jstring_to_c(JNIEnv *env, jstring s) {
    const char *utf = (*env)->GetStringUTFChars(env, s, NULL);
    char *copy = strdup(utf);
    (*env)->ReleaseStringUTFChars(env, s, utf);
    return copy;
}

static void *launch_thread(void *arg) {
    void *lib = dlopen(g_jli_path, RTLD_NOW | RTLD_GLOBAL);
    if (lib == NULL) {
        LOGE("dlopen(%s) failed: %s", g_jli_path, dlerror());
        return NULL;
    }
    JLI_Launch_func *launch = (JLI_Launch_func *) dlsym(lib, "JLI_Launch");
    if (launch == NULL) {
        LOGE("dlsym(JLI_Launch) failed: %s", dlerror());
        return NULL;
    }

    /* Give the JVM a clean signal slate; it installs its own handlers at startup. */
    struct sigaction sa;
    memset(&sa, 0, sizeof(sa));
    for (int sig = SIGHUP; sig < NSIG; sig++) {
        if (sig == SIGKILL || sig == SIGSTOP) {
            continue;
        }
        sa.sa_handler = (sig == SIGSEGV) ? SIG_IGN : SIG_DFL;
        sigaction(sig, &sa, NULL);
    }

    LOGI("JLI_Launch argc=%d", g_argc);
    jint res = launch(g_argc, g_argv, 0, NULL, 0, NULL,
        "17.0.19", "17", g_argv[0], "openjdk",
        JNI_FALSE, JNI_TRUE, JNI_FALSE, 0);
    LOGI("JLI_Launch returned %d", (int) res);
    return NULL;
}

JNIEXPORT jint JNICALL Java_net_ninelite_android_NativeBridge_launch(
        JNIEnv *env, jclass cls, jstring jliPath, jobjectArray args) {
    if (g_argv != NULL) {
        return -1;
    }
    g_jli_path = jstring_to_c(env, jliPath);
    g_argc = (*env)->GetArrayLength(env, args);
    g_argv = (char **) calloc((size_t) g_argc + 1, sizeof(char *));
    for (int i = 0; i < g_argc; i++) {
        jstring s = (jstring) (*env)->GetObjectArrayElement(env, args, i);
        g_argv[i] = jstring_to_c(env, s);
        (*env)->DeleteLocalRef(env, s);
    }
    g_argv[g_argc] = NULL;

    pthread_t th;
    pthread_attr_t attr;
    pthread_attr_init(&attr);
    pthread_attr_setdetachstate(&attr, PTHREAD_CREATE_DETACHED);
    int rc = pthread_create(&th, &attr, launch_thread, NULL);
    pthread_attr_destroy(&attr);
    if (rc != 0) {
        LOGE("pthread_create failed: %d", rc);
        return -1;
    }
    return 0;
}

/*
 * Android's linker namespaces hide filesDir libraries from System.loadLibrary(), which
 * only searches the APK native library dir. Preload every JRE native library by absolute
 * path so later loadLibrary calls (libinstrument, libjava, libnet, ...) find it loaded.
 */
JNIEXPORT jint JNICALL Java_net_ninelite_android_NativeBridge_preload(
        JNIEnv *env, jclass cls, jstring dirPath) {
    char *dir = jstring_to_c(env, dirPath);
    int loaded = 0;
    int failures = 0;
    for (int pass = 0; pass < 5; pass++) {
        DIR *d = opendir(dir);
        if (d == NULL) {
            LOGE("preload opendir(%s) failed: %s", dir, strerror(errno));
            break;
        }
        struct dirent *ent;
        while ((ent = readdir(d)) != NULL) {
            const char *name = ent->d_name;
            size_t n = strlen(name);
            if (n < 4 || strcmp(name + n - 3, ".so") != 0) {
                continue;
            }
            if (strcmp(name, "libjsig.so") == 0) {
                continue;
            }
            char path[4096];
            snprintf(path, sizeof(path), "%s/%s", dir, name);
            if (dlopen(path, RTLD_LAZY | RTLD_GLOBAL) != NULL) {
                if (pass == 0) {
                    loaded++;
                    LOGI("preloaded: %s", name);
                }
            } else if (pass == 4 && failures++ < 20) {
                LOGI("preload failed: %s: %s", name, dlerror());
            }
        }
        closedir(d);
    }
    LOGI("preloaded %d libraries from %s", loaded, dir);
    free(dir);
    return loaded;
}

JNIEXPORT jint JNICALL Java_net_ninelite_android_NativeBridge_chdir(
        JNIEnv *env, jclass cls, jstring path) {
    char *p = jstring_to_c(env, path);
    int rc = chdir(p);
    free(p);
    return rc;
}

JNIEXPORT jint JNICALL Java_net_ninelite_android_NativeBridge_redirectStdio(
        JNIEnv *env, jclass cls, jstring path) {
    char *p = jstring_to_c(env, path);
    int fd = open(p, O_WRONLY | O_CREAT | O_APPEND, 0644);
    free(p);
    if (fd < 0) {
        return -1;
    }
    dup2(fd, STDOUT_FILENO);
    dup2(fd, STDERR_FILENO);
    if (fd > STDERR_FILENO) {
        close(fd);
    }
    return 0;
}

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
    return JNI_VERSION_1_6;
}
