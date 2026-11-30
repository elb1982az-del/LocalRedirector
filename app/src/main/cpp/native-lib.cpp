#include <jni.h>
#include <string>
#include <android/log.h>
#include <cstdio>
#include <cstdlib>

#define LOG_TAG "LocalRedirector-JNI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

extern "C" {

static jboolean execRoot(JNIEnv* env, const char* cmd) {
    std::string full = std::string("su -c \"") + cmd + "\"";
    LOGI("Executing: %s", full.c_str());
    FILE* p = popen(full.c_str(), "r");
    if (!p) return JNI_FALSE;
    char buf[1024];
    std::string out;
    while (fgets(buf, sizeof(buf), p)) out += buf;
    int s = pclose(p);
    if (s != 0) {
        LOGE("Failed (%d): %s\nOut: %s", s, full.c_str(), out.c_str());
        return JNI_FALSE;
    }
    LOGI("Output: %s", out.c_str());
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_localredirector_IptablesManager_enableIpForwarding(JNIEnv* e, jobject) {
    return execRoot(e, "echo 1 > /proc/sys/net/ipv4/ip_forward");
}

JNIEXPORT jboolean JNICALL
Java_com_localredirector_IptablesManager_disableIpForwarding(JNIEnv* e, jobject) {
    return execRoot(e, "echo 0 > /proc/sys/net/ipv4/ip_forward");
}

JNIEXPORT jboolean JNICALL
Java_com_localredirector_IptablesManager_setupRedirect(JNIEnv* e, jobject, jint port) {
    char c[512];
    snprintf(c, sizeof(c), "iptables -t nat -A OUTPUT -p tcp -j REDIRECT --to-port %d", port);
    if (!execRoot(e, c)) return JNI_FALSE;
    snprintf(c, sizeof(c), "ip6tables -t nat -A OUTPUT -p tcp -j REDIRECT --to-port %d 2>/dev/null || true", port);
    execRoot(e, c);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_localredirector_IptablesManager_teardownRedirect(JNIEnv* e, jobject, jint port) {
    char c[512];
    snprintf(c, sizeof(c), "iptables -t nat -D OUTPUT -p tcp -j REDIRECT --to-port %d 2>/dev/null || true", port);
    execRoot(e, c);
    snprintf(c, sizeof(c), "ip6tables -t nat -D OUTPUT -p tcp -j REDIRECT --to-port %d 2>/dev/null || true", port);
    execRoot(e, c);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_localredirector_IptablesManager_isRootAvailable(JNIEnv* e, jobject) {
    return execRoot(e, "id");
}

JNIEXPORT jstring JNICALL
Java_com_localredirector_IptablesManager_getRules(JNIEnv* e, jobject) {
    FILE* p = popen("su -c \"iptables -t nat -L OUTPUT -n -v\"", "r");
    if (!p) return e->NewStringUTF("Failed");
    char buf[1024];
    std::string out;
    while (fgets(buf, sizeof(buf), p)) out += buf;
    pclose(p);
    return e->NewStringUTF(out.c_str());
}

}