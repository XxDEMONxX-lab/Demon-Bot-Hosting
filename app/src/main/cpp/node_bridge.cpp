#include <jni.h>
#include <node.h>
#include <cstdlib>
#include <string>
#include <unistd.h>
#include <vector>

extern "C" JNIEXPORT jint JNICALL
Java_com_demonbothosting_mobile_NodeBridge_startNodeWithArguments(
    JNIEnv* env,
    jclass,
    jobjectArray arguments
) {
    if (arguments == nullptr) return 2;

    const jsize count = env->GetArrayLength(arguments);
    // args: node, entry, port, auth, projectRoot, modules, tmpDir, homeDir, compileCache
    if (count < 9) return 2;

    std::vector<std::string> values;
    values.reserve(static_cast<size_t>(count));
    for (jsize i = 0; i < count; ++i) {
        auto value = static_cast<jstring>(env->GetObjectArrayElement(arguments, i));
        if (value == nullptr) return 2;

        const char* chars = env->GetStringUTFChars(value, nullptr);
        if (chars == nullptr) {
            env->DeleteLocalRef(value);
            return 3;
        }

        values.emplace_back(chars);
        env->ReleaseStringUTFChars(value, chars);
        env->DeleteLocalRef(value);
    }

    // Node 26's mobile patches use NODE_MOBILE to allow app-process environment
    // variables through SafeGetenv. Android has no /tmp and no useful HOME.
    if (setenv("NODE_MOBILE", "1", 1) != 0 ||
        setenv("TMPDIR", values[6].c_str(), 1) != 0 ||
        setenv("HOME", values[7].c_str(), 1) != 0 ||
        setenv("NODE_COMPILE_CACHE", values[8].c_str(), 1) != 0 ||
        setenv("NODE_COMPILE_CACHE_PORTABLE", "1", 1) != 0) {
        return 4;
    }

    // Embedded Node inherits the Android process working directory (/).
    // Run it from the app's private project root instead.
    if (chdir(values[4].c_str()) != 0) return 5;

    std::vector<char*> argv;
    argv.reserve(values.size() + 1);
    for (auto& value : values) argv.push_back(value.data());
    argv.push_back(nullptr);

    return static_cast<jint>(node::Start(static_cast<int>(count), argv.data()));
}
