// Lançador de processos nativo do SubDroid.
// Executa (fork + execve) o Box64/Wine com ambiente controlado e redireciona stdout/stderr
// para um arquivo de log. Todo o preparo (conversão de strings) ocorre ANTES do fork, para que
// o filho use apenas chamadas async-signal-safe.
#include <jni.h>
#include <unistd.h>
#include <sys/wait.h>
#include <signal.h>
#include <fcntl.h>
#include <cerrno>
#include <string>
#include <vector>

static std::vector<std::string> toVec(JNIEnv *env, jobjectArray arr) {
    std::vector<std::string> out;
    if (!arr) return out;
    jsize n = env->GetArrayLength(arr);
    for (jsize i = 0; i < n; i++) {
        auto s = (jstring) env->GetObjectArrayElement(arr, i);
        const char *c = env->GetStringUTFChars(s, nullptr);
        out.emplace_back(c);
        env->ReleaseStringUTFChars(s, c);
        env->DeleteLocalRef(s);
    }
    return out;
}

static std::string toStr(JNIEnv *env, jstring s) {
    if (!s) return "";
    const char *c = env->GetStringUTFChars(s, nullptr);
    std::string r(c);
    env->ReleaseStringUTFChars(s, c);
    return r;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_subdroid_nativebridge_NativeBridge_nativeSpawn(JNIEnv *env, jclass, jobjectArray jargv,
                                                        jobjectArray jenvp, jstring jwork,
                                                        jstring jlog) {
    std::vector<std::string> argv = toVec(env, jargv);
    std::vector<std::string> envp = toVec(env, jenvp);
    std::string work = toStr(env, jwork);
    std::string log = toStr(env, jlog);
    if (argv.empty()) return -EINVAL;

    std::vector<char *> av, ev;
    for (auto &s: argv) av.push_back(const_cast<char *>(s.c_str()));
    av.push_back(nullptr);
    for (auto &s: envp) ev.push_back(const_cast<char *>(s.c_str()));
    ev.push_back(nullptr);

    pid_t pid = fork();
    if (pid < 0) return -errno;
    if (pid == 0) {
        setsid();
        if (!work.empty()) { if (chdir(work.c_str()) != 0) { /* segue no diretório atual */ } }
        int fd = open(log.c_str(), O_WRONLY | O_CREAT | O_TRUNC, 0644);
        if (fd >= 0) { dup2(fd, 1); dup2(fd, 2); close(fd); }
        int nul = open("/dev/null", O_RDONLY);
        if (nul >= 0) { dup2(nul, 0); close(nul); }
        execve(av[0], av.data(), ev.data());
        _exit(127);
    }
    return pid;
}

// -1 = ainda executando; >=0 = código de saída (128+sinal se morto por sinal); -2 = erro.
extern "C" JNIEXPORT jint JNICALL
Java_com_subdroid_nativebridge_NativeBridge_nativePoll(JNIEnv *, jclass, jint pid) {
    int status = 0;
    pid_t r = waitpid(pid, &status, WNOHANG);
    if (r == 0) return -1;
    if (r < 0) return -2;
    if (WIFEXITED(status)) return WEXITSTATUS(status);
    if (WIFSIGNALED(status)) return 128 + WTERMSIG(status);
    return -2;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_subdroid_nativebridge_NativeBridge_nativeKill(JNIEnv *, jclass, jint pid, jint sig) {
    // O filho chamou setsid(): pid == id do grupo; mata o grupo inteiro (Wine cria vários processos).
    return kill(-pid, sig);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_subdroid_nativebridge_NativeBridge_nativeAbi(JNIEnv *env, jclass) {
#if defined(__aarch64__)
    return env->NewStringUTF("arm64-v8a");
#elif defined(__x86_64__)
    return env->NewStringUTF("x86_64");
#else
    return env->NewStringUTF("outra");
#endif
}
